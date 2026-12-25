import { createContext, useContext } from 'react';
import { supabase } from './supabase';

export type AdminRole = 'owner' | 'admin' | 'editor';

export const ROLES: Array<{ value: AdminRole; label: string; description: string }> = [
    { value: 'owner', label: 'Propriétaire', description: 'Tout, y compris la gestion des comptes admin.' },
    { value: 'admin', label: 'Administrateur', description: 'Tout, sauf la gestion des comptes admin.' },
    { value: 'editor', label: 'Éditeur', description: 'Recettes, sections d’accueil, pages de l’app et suggestions.' },
];
export const roleLabel = (role: AdminRole) => ROLES.find(r => r.value === role)?.label ?? role;

/** Pages ouvertes aux éditeurs. Le serveur applique les mêmes limites (api/_proxy-rules.ts). */
const EDITOR_PAGES = ['/recipes', '/sections', '/app-pages', '/contributions', '/account'];
export const canOpen = (role: AdminRole, path: string) =>
    role !== 'editor' || EDITOR_PAGES.some(page => path === page || path.startsWith(`${page}/`));
export const homePage = (role: AdminRole) => (role === 'editor' ? '/recipes' : '/dashboard');

/** Le compte connecté. */
export interface Me {
    id: string;
    email: string;
    name: string;
    role: AdminRole;
    /** Session confirmée par un code. */
    verified: boolean;
    /** Comptes de l’admin, à ne pas compter parmi les utilisateurs de l’app. Vide pour un éditeur. */
    adminIds: string[];
}

export interface AdminAccount {
    id: string;
    email: string;
    name: string;
    role: AdminRole;
    isActive: boolean;
    createdAt: string;
    lastSeenAt: string | null;
    /** Appareils Google Authenticator enregistrés. */
    devices: number;
}

export interface AdminEvent {
    id: number;
    actor_email: string;
    target_email: string;
    action: string;
    detail: string;
    created_at: string;
}

export const MeContext = createContext<{ me: Me; reload: () => Promise<void> } | null>(null);

export function useMe() {
    const value = useContext(MeContext);
    if (!value) throw new Error('useMe doit être utilisé dans une page connectée.');
    return value;
}

/** Filtre PostgREST qui écarte les comptes de l’admin : `.not('id', 'in', exceptAdmins(me))`. */
export const exceptAdmins = (me: Me) => `(${me.adminIds.join(',')})`;

export class AdminApiError extends Error {
    status: number;
    constructor(status: number, message: string) {
        super(message);
        this.status = status;
    }
}

async function request<T>(query: string, body?: object): Promise<T> {
    const { data: { session } } = await supabase.auth.getSession();
    const res = await fetch(`/api/admins${query}`, {
        method: body ? 'POST' : 'GET',
        headers: {
            'x-admin-auth': `Bearer ${session?.access_token ?? ''}`,
            ...(body && { 'Content-Type': 'application/json' }),
        },
        body: body && JSON.stringify(body),
    });
    const data = await res.json().catch(() => null);
    if (!res.ok || !data) throw new AdminApiError(res.status, data?.error || `Erreur du serveur (${res.status}).`);
    return data as T;
}

export const fetchMe = () => request<Me>('?view=me');
export const fetchAdmins = () => request<AdminAccount[]>('');
export const fetchAdminEvents = () => request<AdminEvent[]>('?view=events');

export type AdminAction =
    | { action: 'rename_me'; name: string }
    | { action: 'create'; email: string; name: string; role: AdminRole }
    | { action: 'update'; id: string; name: string; role: AdminRole }
    | { action: 'suspend' | 'reactivate' | 'reset_mfa' | 'sign_out' | 'remove'; id: string };

export const runAdminAction = (action: AdminAction) => request<{ ok: true }>('', action);

export const errorText = (error: unknown) =>
    error instanceof Error && error.message ? error.message : 'Une erreur est survenue. Réessayez.';
