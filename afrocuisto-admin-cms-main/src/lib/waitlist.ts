import { AdminApiError } from './adminAccounts';
import { supabase, supabaseAdmin } from './supabase';

export interface Subscriber {
    id: string;
    email: string;
    platform: string | null;
    created_at: string;
    /** Date de l’annonce de la sortie. Vide : pas encore prévenue. */
    notified_at: string | null;
}

export interface Announcement { subject: string; title: string; message: string }

export interface AnnouncementStatus {
    pending: number;
    /** Annonces encore possibles aujourd’hui. */
    remaining: number;
    /** L’app est visible sur Google Play. */
    published: boolean;
    /** La clé Resend est enregistrée sur le serveur. */
    configured: boolean;
    /** Adresse qui reçoit le mail de test. */
    testTo: string;
}

export interface SendReport { sent: number; uncertain: boolean; invalid: string[]; pending: number }

const PAGE = 1000;

export async function fetchSubscribers(): Promise<Subscriber[]> {
    const all: Subscriber[] = [];
    for (;;) {
        const { data, error } = await supabaseAdmin
            .from('waitlist')
            .select('id,email,platform,created_at,notified_at')
            .order('created_at', { ascending: false })
            .order('id')
            .range(all.length, all.length + PAGE - 1);
        if (error) throw new Error(error.message);
        all.push(...data);
        if (data.length < PAGE) return all;
    }
}

export async function removeSubscriber(id: string) {
    const { error } = await supabaseAdmin.from('waitlist').delete().eq('id', id);
    if (error) throw new Error(error.message);
}

async function request<T>(body?: object): Promise<T> {
    const { data: { session } } = await supabase.auth.getSession();
    const res = await fetch('/api/waitlist', {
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

export const fetchStatus = () => request<AnnouncementStatus>();
export const previewAnnouncement = (mail: Announcement) => request<{ html: string }>({ action: 'preview', ...mail });
export const sendTest = (mail: Announcement) => request<{ ok: true }>({ action: 'test', ...mail });
export const sendAnnouncement = (mail: Announcement) => request<SendReport>({ action: 'send', ...mail });
