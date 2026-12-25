import { isAdminRole, requireAdmin, serviceFetch, type AdminRole, type ServerConfig } from './_auth.js';

/**
 * Comptes de l’admin.
 *   GET  ?view=me     : mon compte et mon rôle, y compris avant la saisie du code
 *   GET  ?view=events : journal (propriétaires)
 *   GET               : liste des comptes (administrateurs et propriétaires)
 *   POST { action }   : gestion (propriétaires), sauf « rename_me »
 */

interface AdminRow {
  user_id: string;
  email: string;
  name: string;
  role: AdminRole;
  is_active: boolean;
  created_at: string;
  last_seen_at: string | null;
}

class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

const SEEN_EVERY_MS = 5 * 60 * 1000;
const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const ROLE_NAMES: Record<AdminRole, string> = { owner: 'Propriétaire', admin: 'Administrateur', editor: 'Éditeur' };

async function call<T>(config: ServerConfig, path: string, init?: RequestInit): Promise<T> {
  const res = await serviceFetch(config, path, init);
  const text = await res.text();
  if (!res.ok) {
    console.error('[api/admins]', init?.method || 'GET', path.split('?')[0], res.status, text.slice(0, 300));
    throw new ApiError(502, 'Supabase a refusé l’opération.');
  }
  return (text ? JSON.parse(text) : null) as T;
}

const updateRow = (config: ServerConfig, id: string, patch: Partial<AdminRow>) =>
  call(config, `rest/v1/admins?user_id=eq.${id}`, { method: 'PATCH', body: JSON.stringify(patch) });

const revokeSessions = (config: ServerConfig, id: string) =>
  call(config, 'rest/v1/rpc/admin_revoke_sessions', { method: 'POST', body: JSON.stringify({ p_user_id: id }) });

const listRows = (config: ServerConfig) =>
  call<AdminRow[]>(config, 'rest/v1/admins?select=*&order=created_at.asc');

interface AuthUser { id: string; factors?: Array<{ id: string; status: string }> }

const getUser = (config: ServerConfig, id: string) => call<AuthUser>(config, `auth/v1/admin/users/${id}`);

function cleanName(value: unknown): string {
  const name = typeof value === 'string' ? value.trim().slice(0, 60) : '';
  if (!name) throw new ApiError(400, 'Le nom est obligatoire.');
  return name;
}

function cleanRole(value: unknown): AdminRole {
  if (!isAdminRole(value)) throw new ApiError(400, 'Rôle inconnu.');
  return value;
}

const failure = (err: unknown) => {
  if (err instanceof ApiError) return Response.json({ error: err.message }, { status: err.status });
  console.error('[api/admins]', err);
  return Response.json({ error: 'Erreur serveur.' }, { status: 500 });
};

const json = (data: unknown) => Response.json(data, { headers: { 'Cache-Control': 'no-store' } });

export async function GET(request: Request): Promise<Response> {
  const view = new URL(request.url).searchParams.get('view');
  const auth = await requireAdmin(
    request,
    view === 'me' ? { minRole: 'editor', allowUnverified: true } : { minRole: view === 'events' ? 'owner' : 'admin' }
  );
  if (!auth.ok) return auth.response;
  const { admin } = auth;

  try {
    if (view === 'me') {
      const { id, email, name, role, verified, lastSeenAt } = admin;
      if (!verified) return json({ id, email, name, role, verified, adminIds: [] });
      if (!lastSeenAt || Date.now() - Date.parse(lastSeenAt) > SEEN_EVERY_MS) {
        await updateRow(auth, id, { last_seen_at: new Date().toISOString() });
      }
      // Sert à séparer ces comptes des utilisateurs de l’app.
      const adminIds = role === 'editor' ? [] : (await listRows(auth)).map((row) => row.user_id);
      return json({ id, email, name, role, verified, adminIds });
    }

    if (view === 'events') {
      return json(await call(auth, 'rest/v1/admin_events?select=*&order=created_at.desc,id.desc&limit=100'));
    }

    const rows = await listRows(auth);
    return json(await Promise.all(rows.map(async (row) => {
      const user = await getUser(auth, row.user_id);
      return {
        id: row.user_id,
        email: row.email,
        name: row.name,
        role: row.role,
        isActive: row.is_active,
        createdAt: row.created_at,
        lastSeenAt: row.last_seen_at,
        devices: (user.factors || []).filter((factor) => factor.status === 'verified').length,
      };
    })));
  } catch (err) {
    return failure(err);
  }
}

export async function POST(request: Request): Promise<Response> {
  const auth = await requireAdmin(request, { minRole: 'editor' });
  if (!auth.ok) return auth.response;
  const { admin } = auth;

  const log = (action: string, target: string, detail = '') =>
    call(auth, 'rest/v1/admin_events', {
      method: 'POST',
      body: JSON.stringify({ actor_email: admin.email, target_email: target, action, detail }),
    });

  try {
    const body = ((await request.json().catch(() => null)) ?? {}) as Record<string, unknown>;

    if (body.action === 'rename_me') {
      await updateRow(auth, admin.id, { name: cleanName(body.name) });
      return json({ ok: true });
    }
    if (admin.role !== 'owner') throw new ApiError(403, 'Seul un propriétaire peut gérer les comptes admin.');

    if (body.action === 'create') {
      const email = typeof body.email === 'string' ? body.email.trim().toLowerCase() : '';
      if (!EMAIL.test(email)) throw new ApiError(400, 'Adresse e-mail invalide.');
      const name = cleanName(body.name);
      const role = cleanRole(body.role);

      let id = await call<string | null>(auth, 'rest/v1/rpc/admin_find_user', {
        method: 'POST',
        body: JSON.stringify({ p_email: email }),
      });
      if (id && (await call<unknown[]>(auth, `rest/v1/admins?user_id=eq.${id}&select=user_id`)).length) {
        throw new ApiError(409, 'Ce compte a déjà accès à l’admin.');
      }
      // Sans mot de passe : la personne choisit le sien avec le code reçu par e-mail.
      id ??= (await call<AuthUser>(auth, 'auth/v1/admin/users', {
        method: 'POST',
        body: JSON.stringify({ email, email_confirm: true, user_metadata: { full_name: name } }),
      })).id;
      await call(auth, 'rest/v1/admins', {
        method: 'POST',
        body: JSON.stringify({ user_id: id, email, name, role }),
      });
      await log('create', email, ROLE_NAMES[role]);
      return json({ ok: true });
    }

    // Les autres actions visent un compte existant, jamais le sien : il reste toujours un propriétaire actif.
    const id = typeof body.id === 'string' && UUID.test(body.id) ? body.id : '';
    if (!id) throw new ApiError(400, 'Compte manquant.');
    if (id === admin.id) throw new ApiError(400, 'Vous ne pouvez pas faire cette action sur votre propre compte.');
    const target = (await call<AdminRow[]>(auth, `rest/v1/admins?user_id=eq.${id}&select=*`))[0];
    if (!target) throw new ApiError(404, 'Ce compte n’a plus accès à l’admin.');

    switch (body.action) {
      case 'update': {
        const name = cleanName(body.name);
        const role = cleanRole(body.role);
        await updateRow(auth, id, { name, role });
        if (role !== target.role) await log('role', target.email, `${ROLE_NAMES[target.role]} → ${ROLE_NAMES[role]}`);
        break;
      }
      case 'suspend':
      case 'reactivate':
        await updateRow(auth, id, { is_active: body.action === 'reactivate' });
        await log(body.action, target.email);
        break;
      case 'reset_mfa': {
        for (const factor of (await getUser(auth, id)).factors || []) {
          await call(auth, `auth/v1/admin/users/${id}/factors/${factor.id}`, { method: 'DELETE' });
        }
        await revokeSessions(auth, id);
        await log('reset_mfa', target.email);
        break;
      }
      case 'sign_out':
        await revokeSessions(auth, id);
        await log('sign_out', target.email);
        break;
      case 'remove':
        await call(auth, `rest/v1/admins?user_id=eq.${id}`, { method: 'DELETE' });
        await log('remove', target.email);
        break;
      default:
        throw new ApiError(400, 'Action inconnue.');
    }
    return json({ ok: true });
  } catch (err) {
    return failure(err);
  }
}
