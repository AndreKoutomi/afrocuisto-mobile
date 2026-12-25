import crypto from 'node:crypto';
import { requireAdmin, serviceFetch, type ServerConfig } from './_auth.js';
import { PLAY_URL, REPLY_TO, announcementHtml, announcementText, type Announcement } from './_waitlist-mail.js';

/**
 * Annonce de la sortie sur Google Play aux inscrits du site (administrateurs et propriétaires).
 *   GET                          : personnes à prévenir, mails possibles aujourd’hui, état de la page Google Play
 *   POST { action: 'preview' }   : le mail tel qu’il sera reçu
 *   POST { action: 'test' }      : envoi à sa propre adresse
 *   POST { action: 'send' }      : envoi aux inscrits pas encore prévenus, dans la limite du jour
 */

const FROM = 'Kokot <annonces@kokotcuisines.com>';
/** Resend gratuit : 100 mails par jour, codes de connexion de l’app compris. On leur garde de la place. */
const DAILY_MAX = 80;

class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

interface Person { id: string; email: string }

async function rows<T>(config: ServerConfig, query: string, init?: RequestInit): Promise<{ data: T[]; total: number }> {
  const res = await serviceFetch(config, `rest/v1/waitlist?${query}`, init);
  const text = await res.text();
  if (!res.ok) {
    console.error('[api/waitlist]', init?.method || 'GET', res.status, text.slice(0, 300));
    throw new ApiError(502, 'Supabase a refusé l’opération.');
  }
  return { data: text ? JSON.parse(text) : [], total: Number(res.headers.get('content-range')?.split('/')[1]) || 0 };
}

const count = async (config: ServerConfig, filter: string) =>
  (await rows(config, `select=id&limit=1&${filter}`, { headers: { Prefer: 'count=exact' } })).total;

/** Mails d’annonce encore possibles aujourd’hui. Le quota de Resend repart à minuit UTC. */
const remainingToday = async (config: ServerConfig) =>
  Math.max(0, DAILY_MAX - await count(config, `notified_at=gte.${new Date().toISOString().slice(0, 10)}T00:00:00Z`));

/** Google Play répond 404 tant que l’app n’y est pas publiée. */
async function isPublished(): Promise<boolean> {
  try {
    const res = await fetch(PLAY_URL, { signal: AbortSignal.timeout(8000) });
    await res.body?.cancel();
    return res.ok;
  } catch {
    return false;
  }
}

function readAnnouncement(body: Record<string, unknown>): Announcement {
  const read = (key: keyof Announcement, max: number, label: string) => {
    const value = typeof body[key] === 'string' ? body[key].trim() : '';
    if (!value) throw new ApiError(400, `${label} est vide.`);
    if (value.length > max) throw new ApiError(400, `${label} dépasse ${max} caractères.`);
    return value;
  };
  return {
    subject: read('subject', 120, 'L’objet').replace(/\s+/g, ' '),
    title: read('title', 80, 'Le titre'),
    message: read('message', 3000, 'Le message'),
  };
}

type SendResult =
  | { state: 'sent'; invalid: number[] }
  | { state: 'refused'; reason: string }
  /** Pas de réponse claire : les mails sont peut-être partis. */
  | { state: 'unknown' };

async function sendMails(apiKey: string, to: string[], mail: Announcement, idempotencyKey: string): Promise<SendResult> {
  const html = announcementHtml(mail);
  const text = announcementText(mail);
  const request = {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${apiKey}`,
      'Content-Type': 'application/json',
      'Idempotency-Key': idempotencyKey,
      // Une adresse refusée n’empêche pas les autres de partir.
      'x-batch-validation': 'permissive',
    },
    // Un mail par personne : personne ne voit l’adresse des autres.
    body: JSON.stringify(to.map((email) => ({
      from: FROM,
      to: [email],
      reply_to: REPLY_TO,
      subject: mail.subject,
      html,
      text,
      headers: { 'List-Unsubscribe': `<mailto:${REPLY_TO}?subject=D%C3%A9sinscription>` },
    }))),
  };

  // La même clé d’envoi : Resend ne renvoie pas les mails si le premier essai avait abouti.
  for (let attempt = 0; attempt < 3; attempt++) {
    if (attempt) await new Promise((resolve) => setTimeout(resolve, 1500));
    try {
      const res = await fetch('https://api.resend.com/emails/batch', { ...request, signal: AbortSignal.timeout(20_000) });
      const answer = (await res.json().catch(() => null)) as {
        name?: string; message?: string; errors?: Array<{ index: number; message: string }>;
      } | null;
      if (res.ok) return { state: 'sent', invalid: (answer?.errors || []).map((error) => error.index) };
      console.error('[api/waitlist] Resend', res.status, answer?.name);
      if (res.status >= 500 || answer?.name === 'concurrent_idempotent_requests') continue;
      if (/quota/.test(answer?.name || '')) return { state: 'refused', reason: 'Le quota de Resend est atteint. Réessayez demain.' };
      if (res.status === 401 || res.status === 403) return { state: 'refused', reason: 'Resend refuse la clé ou l’expéditeur. Vérifiez RESEND_API_KEY dans Vercel.' };
      return { state: 'refused', reason: `Resend a refusé l’envoi (${answer?.message || res.status}).` };
    } catch (err) {
      console.error('[api/waitlist] Resend', err);
    }
  }
  return { state: 'unknown' };
}

const json = (data: unknown) => Response.json(data, { headers: { 'Cache-Control': 'no-store' } });

const failure = (err: unknown) => {
  if (err instanceof ApiError) return Response.json({ error: err.message }, { status: err.status });
  console.error('[api/waitlist]', err);
  return Response.json({ error: 'Erreur serveur.' }, { status: 500 });
};

export async function GET(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;
  try {
    const [pending, remaining, published] = await Promise.all([
      count(auth, 'notified_at=is.null'), remainingToday(auth), isPublished(),
    ]);
    return json({ pending, remaining, published, configured: Boolean(process.env.RESEND_API_KEY?.trim()), testTo: auth.admin.email });
  } catch (err) {
    return failure(err);
  }
}

export async function POST(request: Request): Promise<Response> {
  const auth = await requireAdmin(request);
  if (!auth.ok) return auth.response;

  try {
    const body = ((await request.json().catch(() => null)) ?? {}) as Record<string, unknown>;
    const mail = readAnnouncement(body);
    if (body.action === 'preview') return json({ html: announcementHtml(mail) });

    const apiKey = process.env.RESEND_API_KEY?.trim();
    if (!apiKey) throw new ApiError(503, 'Il manque RESEND_API_KEY dans la configuration du serveur.');

    if (body.action === 'test') {
      const result = await sendMails(apiKey, [auth.admin.email], { ...mail, subject: `[Test] ${mail.subject}` }, crypto.randomUUID());
      if (result.state === 'refused') throw new ApiError(502, result.reason);
      if (result.state === 'unknown') throw new ApiError(502, 'Resend ne répond pas. Réessayez dans un instant.');
      return json({ ok: true });
    }
    if (body.action !== 'send') throw new ApiError(400, 'Action inconnue.');

    if (!await isPublished()) throw new ApiError(409, 'Kokot n’est pas encore visible sur Google Play : le bouton du mail mènerait à une page introuvable.');
    const limit = await remainingToday(auth);
    if (!limit) throw new ApiError(429, `Les ${DAILY_MAX} annonces du jour sont parties. La suite pourra partir demain.`);

    const { data: next } = await rows<Person>(auth, `select=id&notified_at=is.null&order=created_at.asc&limit=${limit}`);
    if (!next.length) throw new ApiError(409, 'Tout le monde a déjà été prévenu.');

    // Réservées avant l’envoi : deux clics ou deux admins en même temps n’écrivent pas deux fois à la même personne.
    const claim = new Date().toISOString();
    const { data: people } = await rows<Person>(
      auth,
      `id=in.(${next.map((person) => person.id).join(',')})&notified_at=is.null&select=id,email`,
      { method: 'PATCH', body: JSON.stringify({ notified_at: claim }), headers: { Prefer: 'return=representation' } }
    );
    if (!people.length) throw new ApiError(409, 'Un autre envoi est en cours.');
    const release = (list: Person[]) => list.length
      ? rows(auth, `id=in.(${list.map((person) => person.id).join(',')})`, { method: 'PATCH', body: JSON.stringify({ notified_at: null }) })
      : null;

    const result = await sendMails(apiKey, people.map((person) => person.email), mail, crypto.randomUUID());
    if (result.state === 'refused') {
      await release(people);
      throw new ApiError(502, `${result.reason} Aucun mail n’est parti.`);
    }

    const invalid = result.state === 'sent' ? result.invalid.map((index) => people[index]).filter(Boolean) : [];
    await release(invalid);
    const sent = people.length - invalid.length;
    // Les mails sont partis : un journal indisponible ne doit pas faire croire à un échec.
    await serviceFetch(auth, 'rest/v1/admin_events', {
      method: 'POST',
      body: JSON.stringify({
        actor_email: auth.admin.email,
        target_email: 'Inscrits Play Store',
        action: 'waitlist_mail',
        detail: `${sent} e-mail${sent > 1 ? 's' : ''} : ${mail.subject}${result.state === 'unknown' ? ' (réponse de Resend non reçue)' : ''}`,
      }),
    }).catch((err) => console.error('[api/waitlist] journal', err));

    return json({
      sent,
      uncertain: result.state === 'unknown',
      invalid: invalid.map((person) => person.email),
      pending: await count(auth, 'notified_at=is.null'),
    });
  } catch (err) {
    return failure(err);
  }
}
