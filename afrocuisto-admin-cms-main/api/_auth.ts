export interface VerifiedAdmin {
  id: string;
  email: string;
}

export type AdminAuthResult =
  | { ok: true; admin: VerifiedAdmin; supabaseUrl: string; serviceRoleKey: string }
  | { ok: false; response: Response };

const DEFAULT_ALLOWED_EMAILS = ['andre.koutomi98@gmail.com', 'kokotcuisine@gmail.com'];

function getAllowedAdminEmails(): string[] {
  const raw = process.env.ADMIN_ALLOWED_EMAILS;
  if (!raw || !raw.trim()) return DEFAULT_ALLOWED_EMAILS;
  return raw
    .split(',')
    .map((e) => e.trim().toLowerCase())
    .filter(Boolean);
}

export function getSupabaseServerConfig(): { supabaseUrl: string; serviceRoleKey: string } | null {
  const supabaseUrl = (process.env.SUPABASE_URL || process.env.VITE_SUPABASE_URL || '').trim().replace(/\/$/, '');
  const serviceRoleKey = (process.env.SUPABASE_SERVICE_ROLE_KEY || '').trim();
  if (!supabaseUrl || !serviceRoleKey) return null;
  return { supabaseUrl, serviceRoleKey };
}

/** Niveau de la session : « aal2 » après un code Google Authenticator, « aal1 » avec le seul mot de passe. */
function sessionLevel(accessToken: string): string | undefined {
  try {
    return JSON.parse(Buffer.from(accessToken.split('.')[1], 'base64url').toString('utf8')).aal;
  } catch {
    return undefined;
  }
}

export async function requireAdmin(request: Request): Promise<AdminAuthResult> {
  const config = getSupabaseServerConfig();
  if (!config) {
    console.error('[api/_auth] Missing SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY');
    return {
      ok: false,
      response: Response.json(
        { error: 'Configuration serveur Supabase incomplète.' },
        { status: 500 }
      ),
    };
  }

  const rawHeader =
    request.headers.get('x-admin-auth') ||
    request.headers.get('authorization') ||
    '';
  const match = rawHeader.match(/^Bearer\s+(.+)$/i);
  const accessToken = match?.[1]?.trim();

  if (!accessToken) {
    return {
      ok: false,
      response: Response.json(
        { error: 'Authentification administrateur requise.' },
        { status: 401 }
      ),
    };
  }

  try {
    const userRes = await fetch(`${config.supabaseUrl}/auth/v1/user`, {
      method: 'GET',
      headers: {
        apikey: config.serviceRoleKey,
        Authorization: `Bearer ${accessToken}`,
      },
    });

    if (!userRes.ok) {
      return {
        ok: false,
        response: Response.json(
          { error: 'Session administrateur invalide ou expirée.' },
          { status: 401 }
        ),
      };
    }

    const user = (await userRes.json()) as { id?: string; email?: string };
    const email = (user?.email || '').trim().toLowerCase();
    const allowedEmails = getAllowedAdminEmails();

    if (!user?.id || !email || !allowedEmails.includes(email)) {
      return {
        ok: false,
        response: Response.json(
          { error: 'Accès refusé : compte non autorisé.' },
          { status: 403 }
        ),
      };
    }

    // Le jeton est lu seulement ici, une fois sa signature validée par Supabase ci-dessus.
    if (sessionLevel(accessToken) !== 'aal2') {
      return {
        ok: false,
        response: Response.json(
          { error: 'Code Google Authenticator requis.', code: 'mfa_required' },
          { status: 403 }
        ),
      };
    }

    return {
      ok: true,
      admin: { id: user.id, email },
      supabaseUrl: config.supabaseUrl,
      serviceRoleKey: config.serviceRoleKey,
    };
  } catch (err) {
    console.error('[api/_auth] Failed to verify admin token:', err);
    return {
      ok: false,
      response: Response.json(
        { error: 'Erreur lors de la vérification de la session.' },
        { status: 500 }
      ),
    };
  }
}
