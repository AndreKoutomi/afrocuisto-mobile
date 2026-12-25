import { useState, type FormEvent } from 'react';
import { FormError } from '../components/TwoFactor';
import { TwoFactorSettings } from '../components/TwoFactorSettings';
import { PasswordForm } from '../components/PasswordForm';
import { errorText, roleLabel, runAdminAction, useMe } from '../lib/adminAccounts';
import { notify } from '../lib/dialogs';

export function AccountPage() {
    const { me, reload } = useMe();
    const [name, setName] = useState(me.name);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const saveName = async (e: FormEvent) => {
        e.preventDefault();
        setSaving(true);
        setError(null);
        try {
            await runAdminAction({ action: 'rename_me', name });
            await reload();
            notify('Nom enregistré.');
        } catch (err) {
            setError(errorText(err));
        } finally {
            setSaving(false);
        }
    };

    return (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
            <section className="card two-factor-card">
                <h2>Profil</h2>
                <p>{me.email} · {roleLabel(me.role)}</p>
                <form onSubmit={saveName} className="login-form two-factor-add">
                    {error && <FormError message={error} />}
                    <label className="login-field">
                        <span className="form-label">Nom</span>
                        <input className="form-control" required maxLength={60} value={name} onChange={(e) => setName(e.target.value)} />
                    </label>
                    <button type="submit" disabled={saving || !name.trim() || name.trim() === me.name} className="btn btn-primary login-submit">
                        Enregistrer
                    </button>
                </form>
            </section>

            <TwoFactorSettings />

            <section className="card two-factor-card">
                <h2>Mot de passe</h2>
                <p>Il sert aussi pour l’app Kokot, si vous l’utilisez avec cette adresse.</p>
                <div className="two-factor-add">
                    <PasswordForm submitLabel="Changer le mot de passe" onDone={() => notify('Mot de passe changé.')} />
                </div>
            </section>
        </div>
    );
}
