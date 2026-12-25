import { useState, type FormEvent } from 'react';
import { Loader2 } from './SolarIcons';
import { FormError } from './TwoFactor';
import { supabase } from '../lib/supabase';

const MIN_LENGTH = 12;

function passwordErrorMessage(error: { code?: string; message: string }): string {
    if (error.code === 'same_password') return 'Choisissez un mot de passe différent de l’ancien.';
    if (error.code === 'weak_password') return 'Ce mot de passe est trop facile à deviner.';
    if (error.code === 'reauthentication_needed') return 'Déconnectez-vous puis reconnectez-vous avant de changer de mot de passe.';
    return error.message;
}

export function PasswordForm({ submitLabel, onDone }: { submitLabel: string; onDone: () => void }) {
    const [password, setPassword] = useState('');
    const [confirmation, setConfirmation] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const submit = async (e: FormEvent) => {
        e.preventDefault();
        if (password !== confirmation) {
            setError('Les deux mots de passe sont différents.');
            return;
        }
        setLoading(true);
        setError(null);
        const { error: failed } = await supabase.auth.updateUser({ password });
        setLoading(false);
        if (failed) {
            setError(passwordErrorMessage(failed));
            return;
        }
        setPassword('');
        setConfirmation('');
        onDone();
    };

    return (
        <form onSubmit={submit} className="login-form">
            {error && <FormError message={error} />}
            <label className="login-field">
                <span className="form-label">Nouveau mot de passe ({MIN_LENGTH} caractères minimum)</span>
                <input
                    type="password"
                    className="form-control"
                    autoComplete="new-password"
                    required
                    minLength={MIN_LENGTH}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                />
            </label>
            <label className="login-field">
                <span className="form-label">Répétez le mot de passe</span>
                <input
                    type="password"
                    className="form-control"
                    autoComplete="new-password"
                    required
                    value={confirmation}
                    onChange={(e) => setConfirmation(e.target.value)}
                />
            </label>
            <button type="submit" disabled={loading} className="btn btn-primary login-submit">
                {loading ? <Loader2 className="spinning" size={18} /> : submitLabel}
            </button>
        </form>
    );
}
