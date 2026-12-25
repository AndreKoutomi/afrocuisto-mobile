/** Du moins au plus de droits. « owner » gère aussi les comptes de l’admin. */
const ROLES = ['editor', 'admin', 'owner'] as const;
export type AdminRole = (typeof ROLES)[number];

export const isAdminRole = (value: unknown): value is AdminRole => ROLES.includes(value as AdminRole);

export interface VerifiedAdmin {
  id: string;
  email: string;
  name: string;
  role: AdminRole;
  /** Session confirmée par un code Google Authenticator. */
  verified: boolean;
  lastSeenAt: string | null;
}

export interface ServerConfig {
  supabaseUrl: string;
  serviceRoleKey: string;
}

export type AdminAuthResult =
  | ({ ok: true; admin: VerifiedAdmin } & ServerConfig)
  | { ok: false; response: Response };

export function getSupabaseServerConfig(): ServerConfig | null {
  const supabaseUrl = (process.env.SUPABASE_URL || process.env.VITE_SUPABASE_URL || '').trim().replace(/\/$/, '');
  const serviceRoleKey = (process.env.SUPABASE_SERVICE_ROLE_KEY || '').trim();
  if (!supabaseUrl || !serviceRoleKey) return null;
  return { supabaseUrl, serviceRoleKey };
}

/** Appel à Supabase avec la clé serveur. */
export function serviceFetch(config: ServerConfig, path: string, init: RequestInit = {}): Promise<Response> {
  return fetch(`${config.supabaseUrl}/${path}`, {
    ...init,
    headers: {
      apikey: config.serviceRoleKey,
      Authorization: `Bearer ${config.serviceRoleKey}`,
      'Content-Type': 'application/json',
      ...init.headers,
    },
  });
}

/** Niveau de la session : « aal2 » après un code Google Authenticator, « aal1 » avec le seul mot de passe. */
function sessionLevel(accessToken: string): string | undefined {
  try {
    return JSON.parse(Buffer.from(accessToken.split('.')[1], 'base64url').toString('utf8')).aal;
  } catch {
    return undefined;
  }
}

const refuse = (status: number, error: string, code?: string): AdminAuthResult => ({
  ok: false,
  response: Response.json({ error, code }, { status }),
});

interface AuthOptions {
  /** Rôle minimum. Sans précision : administrateur, donc fermé aux éditeurs. */
  minRole?: AdminRole;
  /** Accepte une session qui attend encore son code. Réservé à l’écran de connexion. */
  allowUnverified?: boolean;
}

export async function requireAdmin(
  request: Request,
  { minRole = 'admin', allowUnverified = false }: AuthOptions = {}
): Promise<AdminAuthResult> {
  const config = getSupabaseServerConfig();
  if (!config) {
    console.error('[api/_auth] Missing SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY');
    return refuse(500, 'Il manque SUPABASE_URL ou SUPABASE_SERVICE_ROLE_KEY dans la configuration du serveur (fichier .env en local, variables Vercel en ligne).');
  }

  const rawHeader =
    request.headers.get('x-admin-auth') ||
    request.headers.get('authorization') ||
    '';
  const accessToken = rawHeader.match(/^Bearer\s+(.+)$/i)?.[1]?.trim();
  if (!accessToken) return refuse(401, 'Authentification administrateur requise.');

  try {
    const userRes = await serviceFetch(config, 'auth/v1/user', {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    if (!userRes.ok) {
      const reason = await userRes.text();
      // Le serveur est en cause, pas la personne : ne pas la déconnecter.
      if (userRes.status >= 500 || /api key/i.test(reason)) {
        console.error('[api/_auth] Supabase:', userRes.status, reason.slice(0, 200));
        return refuse(500, 'Supabase refuse la clé du serveur ou ne répond pas. Vérifiez SUPABASE_SERVICE_ROLE_KEY.');
      }
      return refuse(401, 'Session administrateur invalide ou expirée.');
    }
    const user = (await userRes.json()) as { id?: string };
    if (!user?.id) return refuse(401, 'Session administrateur invalide ou expirée.');

    const rowRes = await serviceFetch(
      config,
      `rest/v1/admins?user_id=eq.${encodeURIComponent(user.id)}&select=email,name,role,is_active,last_seen_at`
    );
    if (!rowRes.ok) throw new Error(`admins HTTP ${rowRes.status}`);
    const row = ((await rowRes.json()) as Array<{
      email: string; name: string; role: string; is_active: boolean; last_seen_at: string | null;
    }>)[0];

    if (!row || !isAdminRole(row.role)) return refuse(403, 'Accès refusé : ce compte n’a pas accès à l’admin.', 'not_admin');
    if (!row.is_active) return refuse(403, 'Votre accès à l’admin est suspendu.', 'suspended');

    // Le jeton est lu seulement ici, une fois sa signature validée par Supabase ci-dessus.
    const verified = sessionLevel(accessToken) === 'aal2';
    if (!verified && !allowUnverified) {
      return refuse(403, 'Code Google Authenticator requis.', 'mfa_required');
    }
    if (ROLES.indexOf(row.role) < ROLES.indexOf(minRole)) {
      return refuse(403, 'Votre rôle ne permet pas cette action.', 'forbidden_role');
    }

    return {
      ok: true,
      admin: { id: user.id, email: row.email, name: row.name, role: row.role, verified, lastSeenAt: row.last_seen_at },
      ...config,
    };
  } catch (err) {
    console.error('[api/_auth] Failed to verify admin token:', err);
    return refuse(500, 'Erreur lors de la vérification de la session.');
  }
}
