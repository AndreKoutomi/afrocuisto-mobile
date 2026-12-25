import { serviceFetch, type AdminRole, type ServerConfig } from './_auth.js';

/**
 * Ce que l’admin peut atteindre à travers /api/supabase.
 * Les tables absentes d’ici (admins, admin_events, ai_secrets…) ne passent jamais par ce chemin.
 */
const EDITOR_TABLES = ['recipes', 'home_sections', 'dish_suggestions'];
const ADMIN_TABLES = [
  ...EDITOR_TABLES,
  'profiles', 'community_posts', 'post_comments', 'post_reports', 'reviews',
  'bug_reports', 'app_notifications', 'app_releases', 'waitlist', 'deleted_accounts',
];
const USER_PATH = /^auth\/v1\/admin\/users(?:\/([0-9a-f-]{36}))?$/i;

/** Renvoie la raison du refus, ou null si la demande est permise. */
export async function refusalFor(
  config: ServerConfig,
  role: AdminRole,
  method: string,
  path: string,
  params: URLSearchParams,
  body: ArrayBuffer | undefined
): Promise<string | null> {
  const denied = 'Votre rôle ne permet pas cette action.';
  const reading = method === 'GET' || method === 'HEAD';
  const editor = role === 'editor';

  const table = path.match(/^rest\/v1\/([a-z_]+)$/)?.[1];
  if (table) {
    // Une recette publiée par un éditeur crée sa notification, sans lui ouvrir les autres.
    if (editor && table === 'app_notifications' && method === 'POST') return null;
    if (!(editor ? EDITOR_TABLES : ADMIN_TABLES).includes(table)) return denied;
    // La trace d’un compte supprimé se lit, elle ne se corrige pas.
    if (table === 'deleted_accounts' && !reading) return denied;
    // « select=*,profiles(*) » lirait une autre table au passage.
    if (editor && params.getAll('select').some((value) => value.includes('('))) return denied;
    return null;
  }

  if (path.startsWith('storage/v1/')) {
    return !editor || path.startsWith('storage/v1/object/recipe-images/') ? null : denied;
  }

  const userPath = path.match(USER_PATH);
  if (!userPath || editor) return denied;
  if (reading) return null;

  // Un rôle Supabase glissé dans le compte donnerait un accès direct à la base.
  if (body?.byteLength) {
    try {
      if ('role' in JSON.parse(new TextDecoder().decode(body))) return denied;
    } catch {
      return 'Demande illisible.';
    }
  }
  if (userPath[1]) {
    const res = await serviceFetch(config, `rest/v1/admins?user_id=eq.${userPath[1]}&select=user_id`);
    if (!res.ok) return 'Vérification du compte impossible.';
    if (((await res.json()) as unknown[]).length) {
      return 'Ce compte se gère dans « Utilisateurs admin ».';
    }
  }
  return null;
}
