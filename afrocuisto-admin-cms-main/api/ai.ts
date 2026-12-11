import { requireAdmin } from './_auth.js';

const DEFAULT_MODEL = 'gemini-3.8-flash';
const GEMINI_FALLBACK_MODELS = [
  'gemini-3.5-flash-lite',
  'gemini-3.8-flash',
  'gemini-3.6-flash',
  'gemini-3.1-flash-lite',
  'gemini-flash-latest',
];

interface GenerateBody {
  prompt?: string;
  systemPrompt?: string;
  model?: string;
  customApiKey?: string;
}

function resolveModel(requested?: string): string {
  const candidate = (requested || process.env.AI_MODEL || DEFAULT_MODEL).trim();
  const isSupported =
    candidate.startsWith('gemini') ||
    candidate.startsWith('gpt') ||
    candidate.startsWith('o1') ||
    candidate.startsWith('claude');
  return isSupported ? candidate : DEFAULT_MODEL;
}

function getProviderKey(
  provider: 'gemini' | 'openai' | 'anthropic',
  customApiKey?: string
): string {
  const override = (customApiKey || '').trim();
  if (provider === 'gemini') {
    return override || (process.env.GEMINI_API_KEY || '').trim();
  }
  if (provider === 'anthropic') {
    return override || (process.env.ANTHROPIC_API_KEY || '').trim();
  }
  return override || (process.env.OPENAI_API_KEY || '').trim();
}

export async function POST(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;

  let payload: GenerateBody;
  try {
    payload = (await request.json()) as GenerateBody;
  } catch {
    return Response.json({ error: 'Corps JSON invalide.' }, { status: 400 });
  }

  const prompt = typeof payload.prompt === 'string' ? payload.prompt : '';
  const systemPrompt = typeof payload.systemPrompt === 'string' ? payload.systemPrompt : '';

  if (!prompt && !systemPrompt) {
    return Response.json({ error: 'Prompt manquant.' }, { status: 400 });
  }

  const model = resolveModel(payload.model);
  const isOpenAI = model.startsWith('gpt') || model.startsWith('o1');
  const isAnthropic = model.startsWith('claude');
  const isGemini = model.startsWith('gemini');
  const customBaseUrl = (process.env.AI_BASE_URL || '').trim();

  const provider = isAnthropic ? 'anthropic' : isGemini ? 'gemini' : 'openai';
  const key = getProviderKey(provider, payload.customApiKey);

  if (!key) {
    return Response.json(
      {
        error: `Clé API ${provider.toUpperCase()} manquante côté serveur. Configurez GEMINI_API_KEY dans Vercel ou une clé personnalisée dans Paramètres IA.`,
      },
      { status: 500 }
    );
  }

  try {
    if (isAnthropic) {
      const baseUrl = customBaseUrl.replace(/\/$/, '') || 'https://api.anthropic.com/v1';
      const response = await fetch(`${baseUrl}/messages`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-api-key': key,
          'anthropic-version': '2023-06-01',
        },
        body: JSON.stringify({
          model,
          max_tokens: 4096,
          system: systemPrompt,
          messages: [{ role: 'user', content: prompt || 'Génère les données demandées.' }],
          temperature: 0.7,
        }),
      });

      const text = await response.text();
      if (!response.ok) {
        console.error('[api/ai] Anthropic error:', response.status, text.slice(0, 300));
        return Response.json(
          { error: `Erreur Anthropic (${response.status}): ${text.slice(0, 300)}` },
          { status: response.status >= 500 ? 502 : response.status }
        );
      }
      const json = JSON.parse(text);
      return Response.json({ text: json.content?.[0]?.text || '', model });
    }

    if (isOpenAI || (customBaseUrl && !isGemini)) {
      let baseUrl = customBaseUrl.replace(/\/$/, '') || 'https://api.openai.com/v1';
      if (!baseUrl.includes('/v1') && !baseUrl.includes('/chat') && !baseUrl.includes('/completions')) {
        baseUrl += '/v1';
      }
      const response = await fetch(`${baseUrl}/chat/completions`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${key}`,
        },
        body: JSON.stringify({
          model,
          messages: [
            { role: 'system', content: systemPrompt },
            { role: 'user', content: prompt || 'Génère les données demandées.' },
          ],
          temperature: 0.7,
        }),
      });

      const text = await response.text();
      if (!response.ok) {
        console.error('[api/ai] OpenAI error:', response.status, text.slice(0, 300));
        return Response.json(
          { error: `Erreur API (${response.status}): ${text.slice(0, 300)}` },
          { status: response.status >= 500 ? 502 : response.status }
        );
      }
      const json = JSON.parse(text);
      const generated = json?.choices?.[0]?.message?.content ?? text;
      return Response.json({ text: generated, model });
    }

    // Google Gemini
    const baseUrl = customBaseUrl.replace(/\/$/, '') || 'https://generativelanguage.googleapis.com';
    const modelsToTry = [...new Set([model, ...(customBaseUrl ? [] : GEMINI_FALLBACK_MODELS)])];
    const transientStatuses = new Set([500, 502, 503, 504]);
    let lastFailure = '';
    const attemptedModels: string[] = [];

    for (const modelName of modelsToTry) {
      attemptedModels.push(modelName);
      const endpoint = `${baseUrl}/v1beta/models/${encodeURIComponent(modelName)}:generateContent?key=${encodeURIComponent(key)}`;
      const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: [{ parts: [{ text: `${systemPrompt}\n\nUser request: ${prompt}` }] }],
        }),
      });

      const text = await response.text();
      if (response.ok) {
        const json = JSON.parse(text);
        const generatedText = json.candidates?.[0]?.content?.parts
          ?.map((part: { text?: string }) => part.text || '')
          .join('')
          .trim();

        if (!generatedText) {
          return Response.json(
            { error: 'Gemini a renvoyé une réponse vide ou bloquée.' },
            { status: 502 }
          );
        }
        return Response.json({ text: generatedText, model: modelName });
      }

      let message = text;
      try {
        message = JSON.parse(text)?.error?.message || text;
      } catch {
        // keep raw text
      }
      if (message.trim().startsWith('<!doctype') || message.trim().startsWith('<html')) {
        message = 'Le serveur IA a renvoyé une page HTML au lieu du résultat.';
      }
      message = message.slice(0, 400);
      lastFailure = `HTTP ${response.status} — ${message}`;

      if (response.status === 404 || transientStatuses.has(response.status)) {
        continue;
      }

      console.error('[api/ai] Gemini non-transient error:', response.status, message);
      return Response.json(
        { error: `Erreur API Gemini (${response.status}): ${message}` },
        { status: response.status >= 500 ? 502 : response.status }
      );
    }

    console.error('[api/ai] All Gemini models failed:', attemptedModels, lastFailure);
    return Response.json(
      {
        error: `Gemini est temporairement indisponible. Modèles essayés : ${attemptedModels.join(', ')}. Dernière réponse : ${lastFailure || 'aucune réponse du service'}.`,
      },
      { status: 503 }
    );
  } catch (err: unknown) {
    console.error('[api/ai] Unexpected error:', err);
    const msg = err instanceof Error ? err.message : 'Erreur inconnue';
    return Response.json({ error: msg }, { status: 500 });
  }
}
