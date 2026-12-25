import { getGeminiKey, saveGeminiKey } from './_ai-key.js';
import { requireAdmin } from './_auth.js';

const DEFAULT_MODEL = 'gemini-3.8-flash';

export async function GET(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;

  return Response.json({
    hasServerKey: Boolean(await getGeminiKey(auth)),
    defaultModel: (process.env.AI_MODEL || DEFAULT_MODEL).trim(),
  });
}

/** Enregistre la clé. Elle ne ressort jamais vers le navigateur. */
export async function PUT(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;

  const body = (await request.json().catch(() => null)) as { apiKey?: unknown } | null;
  const apiKey = typeof body?.apiKey === 'string' ? body.apiKey.trim() : '';
  if (!apiKey) return Response.json({ error: 'Clé API manquante.' }, { status: 400 });

  const saved = await saveGeminiKey(auth, apiKey).catch(() => false);
  return saved
    ? Response.json({ ok: true })
    : Response.json({ error: 'La clé n’a pas pu être enregistrée.' }, { status: 502 });
}

export async function POST(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;

  let customApiKey = '';
  try {
    const body = (await request.json()) as { customApiKey?: string };
    customApiKey = (body?.customApiKey || '').trim();
  } catch {
    // empty body is fine — validate server key
  }

  const effectiveKey = customApiKey || (await getGeminiKey(auth));
  if (!effectiveKey) {
    return Response.json(
      { error: 'Aucune clé API Gemini enregistrée.' },
      { status: 400 }
    );
  }

  try {
    const res = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models?key=${encodeURIComponent(effectiveKey)}`
    );
    const data = (await res.json()) as { error?: { message?: string }; models?: Array<{ name?: string; displayName?: string; supportedGenerationMethods?: string[] }> };

    if (!res.ok) {
      return Response.json(
        { error: data?.error?.message || `Erreur HTTP ${res.status}` },
        { status: res.status >= 500 ? 502 : res.status }
      );
    }

    const rawModels = Array.isArray(data?.models) ? data.models : [];
    const compatible = rawModels
      .filter((m) => {
        const id = String(m?.name || '').replace(/^models\//, '');
        const methods = Array.isArray(m?.supportedGenerationMethods)
          ? m.supportedGenerationMethods
          : [];
        return id.startsWith('gemini') && methods.includes('generateContent');
      })
      .map((m) => {
        const id = String(m.name).replace(/^models\//, '');
        const display = m.displayName ? `${m.displayName} (${id})` : id;
        return { value: id, label: display };
      });

    if (compatible.length === 0) {
      return Response.json(
        { error: 'Clé valide, mais aucun modèle Gemini compatible (generateContent) n’a été trouvé.' },
        { status: 400 }
      );
    }

    return Response.json({ models: compatible });
  } catch (err: unknown) {
    console.error('[api/ai-models] Validation error:', err);
    const msg = err instanceof Error ? err.message : 'Erreur inconnue';
    return Response.json({ error: msg }, { status: 500 });
  }
}
