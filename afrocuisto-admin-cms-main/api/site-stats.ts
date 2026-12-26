import { requireAdmin, serviceFetch } from './_auth.js';

/** Statistiques du site (administrateurs et propriétaires). GET ?days=7|30|90&tz=Africa/Porto-Novo */
const PERIODS = [7, 30, 90];

export async function GET(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;

  const params = new URL(request.url).searchParams;
  const days = Number(params.get('days'));
  if (!PERIODS.includes(days)) return Response.json({ error: 'Période inconnue.' }, { status: 400 });
  let tz = params.get('tz') || 'UTC';
  try { new Intl.DateTimeFormat('fr', { timeZone: tz }); } catch { tz = 'UTC'; }

  try {
    const res = await serviceFetch(auth, 'rest/v1/rpc/site_stats', { method: 'POST', body: JSON.stringify({ p_days: days, p_tz: tz }) });
    if (!res.ok) {
      console.error('[api/site-stats]', res.status, (await res.text()).slice(0, 300));
      return Response.json({ error: 'Les statistiques ne sont pas disponibles pour le moment.' }, { status: 502 });
    }
    return Response.json(await res.json(), { headers: { 'Cache-Control': 'no-store' } });
  } catch (err) {
    console.error('[api/site-stats]', err);
    return Response.json({ error: 'Erreur serveur.' }, { status: 500 });
  }
}
