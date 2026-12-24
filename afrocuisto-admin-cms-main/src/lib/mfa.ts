import type { Session } from '@supabase/supabase-js';
import { supabase } from './supabase';

/**
 * Double authentification (code à 6 chiffres de Google Authenticator).
 * L’accès réel est contrôlé par api/_auth.ts : ici, on choisit seulement l’écran à montrer.
 */

/** Vrai si la session a été confirmée par un code, pas seulement par le mot de passe. */
export function isSessionVerified(session: Session | null): boolean {
    const payload = session?.access_token.split('.')[1];
    if (!payload) return false;
    try {
        return JSON.parse(atob(payload.replace(/-/g, '+').replace(/_/g, '/'))).aal === 'aal2';
    } catch {
        return false;
    }
}

export interface MfaDevice { id: string; name: string; createdAt: string }

async function listTotpFactors() {
    const { data, error } = await supabase.auth.mfa.listFactors();
    if (error) throw error;
    return data.all.filter(factor => factor.factor_type === 'totp');
}

export async function listDevices(): Promise<MfaDevice[]> {
    return (await listTotpFactors())
        .filter(factor => factor.status === 'verified')
        .map(factor => ({ id: factor.id, name: factor.friendly_name || 'Téléphone', createdAt: factor.created_at }));
}

export interface Enrollment { factorId: string; qrCode: string; secret: string }

export async function startEnrollment(name: string): Promise<Enrollment> {
    // Une activation abandonnée laisse un appareil jamais confirmé, qui bloquerait la suivante.
    for (const factor of await listTotpFactors()) {
        if (factor.status !== 'verified') await supabase.auth.mfa.unenroll({ factorId: factor.id });
    }
    const { data, error } = await supabase.auth.mfa.enroll({
        factorType: 'totp',
        friendlyName: name,
        issuer: 'Kokot Studio',
    });
    if (error) throw error;
    return { factorId: data.id, qrCode: data.totp.qr_code, secret: data.totp.secret };
}

/** Vérifie le code auprès de chaque appareil donné et s’arrête au premier qui l’accepte. */
export async function verifyCode(factorIds: string[], code: string): Promise<void> {
    let lastError: unknown = new Error('Aucun appareil enregistré.');
    for (const factorId of factorIds) {
        const { error } = await supabase.auth.mfa.challengeAndVerify({ factorId, code });
        if (!error) return;
        lastError = error;
        if (error.code !== 'mfa_verification_failed') break;
    }
    throw lastError;
}

export async function removeDevice(factorId: string): Promise<void> {
    const { error } = await supabase.auth.mfa.unenroll({ factorId });
    if (error) throw error;
}

const MESSAGES: Record<string, string> = {
    mfa_verification_failed: 'Code incorrect ou expiré. Saisissez le code affiché en ce moment.',
    mfa_challenge_expired: 'Le délai est dépassé. Saisissez le nouveau code.',
    mfa_factor_name_conflict: 'Un appareil porte déjà ce nom. Choisissez-en un autre.',
    mfa_totp_enroll_not_enabled: 'La double authentification est désactivée dans Supabase.',
    mfa_totp_verify_not_enabled: 'La double authentification est désactivée dans Supabase.',
    over_request_rate_limit: 'Trop d’essais. Patientez quelques minutes.',
};

export function mfaErrorMessage(error: unknown): string {
    const { code, message } = (error ?? {}) as { code?: string; message?: string };
    return (code && MESSAGES[code]) || message || 'Une erreur est survenue. Réessayez.';
}
