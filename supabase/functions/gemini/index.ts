// Supabase Edge Function : gemini
// Seul point d'accès de l'app à Gemini. La clé reste ici, l'app n'envoie que la session de l'utilisateur.
//   POST /gemini/interactions : chat et voix, réponse relayée telle quelle (flux compris)
//   POST /gemini/live-token   : jeton à usage unique pour ouvrir une conversation en direct

const GOOGLE = "https://generativelanguage.googleapis.com";
const API_REVISION = "2026-05-20";
const LIVE_MODEL = "models/gemini-3.8-live";
const MAX_BODY_BYTES = 64 * 1024;

// Modèles utilisés par l'app, avec la version de l'API qui les sert
const MODELS: Record<string, string> = {
  "gemini-4-hydrogen": "v1",
  "gemini-3.5-flash-lite": "v1",
  "gemini-3.8-flash-lite-tts": "v1beta",
};
const FIELDS = [
  "model", "input", "system_instruction", "previous_interaction_id",
  "stream", "generation_config", "response_format",
];

const SUPABASE_URL = Deno.env.get("SUPABASE_URL")!;
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

const fail = (status: number, error: string) => Response.json({ error }, { status });

async function isSignedIn(request: Request): Promise<boolean> {
  const token = request.headers.get("authorization")?.match(/^Bearer\s+(.+)$/i)?.[1];
  if (!token) return false;
  const response = await fetch(`${SUPABASE_URL}/auth/v1/user`, {
    headers: { apikey: SERVICE_KEY, Authorization: `Bearer ${token}` },
  });
  if (!response.ok) {
    await response.body?.cancel();
    return false;
  }
  return Boolean((await response.json())?.id);
}

let cached = { key: "", until: 0 };

async function geminiKey(): Promise<string> {
  if (cached.key && Date.now() < cached.until) return cached.key;
  const response = await fetch(`${SUPABASE_URL}/rest/v1/ai_secrets?id=eq.gemini&select=api_key`, {
    headers: { apikey: SERVICE_KEY, Authorization: `Bearer ${SERVICE_KEY}` },
  });
  if (!response.ok) throw new Error(`ai_secrets HTTP ${response.status}`);
  const key = String((await response.json())?.[0]?.api_key ?? "").trim();
  cached = { key, until: Date.now() + 60_000 };
  return key;
}

async function interactions(request: Request, key: string): Promise<Response> {
  const raw = await request.text();
  if (new TextEncoder().encode(raw).length > MAX_BODY_BYTES) return fail(413, "Message trop long.");

  let body: Record<string, unknown>;
  try {
    body = JSON.parse(raw);
  } catch {
    return fail(400, "Corps JSON invalide.");
  }
  const model = typeof body?.model === "string" ? body.model : "";
  if (!Object.hasOwn(MODELS, model)) return fail(400, "Modèle non autorisé.");

  const upstream = await fetch(`${GOOGLE}/${MODELS[model]}/interactions`, {
    method: "POST",
    signal: request.signal,
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": key,
      "Api-Revision": API_REVISION,
    },
    body: JSON.stringify(Object.fromEntries(FIELDS.filter((f) => f in body).map((f) => [f, body[f]]))),
  });
  return new Response(upstream.body, {
    status: upstream.status,
    headers: {
      "Content-Type": upstream.headers.get("content-type") ?? "application/json",
      "Cache-Control": "no-store",
    },
  });
}

async function liveToken(key: string): Promise<Response> {
  const inMinutes = (n: number) => new Date(Date.now() + n * 60_000).toISOString();
  const upstream = await fetch(`${GOOGLE}/v1beta/auth_tokens`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "x-goog-api-key": key },
    body: JSON.stringify({
      uses: 1,
      newSessionExpireTime: inMinutes(1),
      expireTime: inMinutes(60),
      // Seul le modèle est imposé : la voix et les consignes viennent de l'app
      bidiGenerateContentSetup: { model: LIVE_MODEL },
      fieldMask: "model",
    }),
  });
  const data = await upstream.json().catch(() => null);
  if (!upstream.ok || !data?.name) {
    console.error("[gemini] live-token", upstream.status, data?.error?.message);
    return fail(502, "Conversation en direct indisponible.");
  }
  return Response.json({ token: data.name }, { headers: { "Cache-Control": "no-store" } });
}

Deno.serve(async (request) => {
  if (request.method !== "POST") return fail(405, "Méthode non autorisée.");
  try {
    if (!(await isSignedIn(request))) return fail(401, "Connexion requise.");
    const key = await geminiKey();
    if (!key) return fail(500, "Clé Gemini non configurée.");

    switch (new URL(request.url).pathname.split("/").pop()) {
      case "interactions":
        return await interactions(request, key);
      case "live-token":
        return await liveToken(key);
      default:
        return fail(404, "Route inconnue.");
    }
  } catch (error) {
    console.error("[gemini]", error instanceof Error ? error.message : error);
    return fail(502, "Service IA indisponible.");
  }
});
