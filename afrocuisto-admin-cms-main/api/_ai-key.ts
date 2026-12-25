import type { AdminAuthResult } from './_auth.js';

type AuthorizedAdmin = Extract<AdminAuthResult, { ok: true }>;

function request(auth: AuthorizedAdmin, query: string, init: RequestInit = {}): Promise<Response> {
  return fetch(`${auth.supabaseUrl}/rest/v1/ai_secrets${query}`, {
    ...init,
    headers: {
      apikey: auth.serviceRoleKey,
      Authorization: `Bearer ${auth.serviceRoleKey}`,
      'Content-Type': 'application/json',
      ...init.headers,
    },
  });
}

/** Clé enregistrée depuis l’admin, sinon celle de Vercel. Ne jamais la renvoyer au navigateur. */
export async function getGeminiKey(auth: AuthorizedAdmin): Promise<string> {
  try {
    const res = await request(auth, '?id=eq.gemini&select=api_key');
    if (res.ok) {
      const rows = (await res.json()) as Array<{ api_key?: string }>;
      const key = (rows[0]?.api_key || '').trim();
      if (key) return key;
    } else {
      console.error('[api/_ai-key] ai_secrets HTTP', res.status);
    }
  } catch (err) {
    console.error('[api/_ai-key] ai_secrets unreachable:', err);
  }
  return (process.env.GEMINI_API_KEY || '').trim();
}

export async function saveGeminiKey(auth: AuthorizedAdmin, key: string): Promise<boolean> {
  const res = await request(auth, '?on_conflict=id', {
    method: 'POST',
    headers: { Prefer: 'resolution=merge-duplicates,return=minimal' },
    body: JSON.stringify({ id: 'gemini', api_key: key, updated_at: new Date().toISOString() }),
  });
  if (!res.ok) console.error('[api/_ai-key] save failed:', res.status);
  return res.ok;
}
