import React, { useEffect, useState } from 'react';
import { supabase } from '../lib/supabase';
import { Loader2, Eye, EyeOff } from '../components/SolarIcons';
import { CodeForm, EnrollDevice, FormError } from '../components/TwoFactor';
import { PasswordForm } from '../components/PasswordForm';
import { listDevices, mfaErrorMessage } from '../lib/mfa';
import logoMarkWhite from '../assets/logo_mark_white.svg';
import loginBg from '../assets/login_bg.jpg';

/** Seconde étape : le mot de passe est bon, il manque le code. App ouvre l’admin dès que la session est confirmée. */
function SecondFactor() {
    const [factorIds, setFactorIds] = useState<string[] | null>(null);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        listDevices()
            .then(devices => setFactorIds(devices.map(device => device.id)))
            .catch(err => setError(mfaErrorMessage(err)));
    }, []);

    const firstTime = factorIds?.length === 0;

    return (
        <>
            <h1>{firstTime ? 'Activer la double authentification' : 'Vérification'}</h1>
            <p className="login-sub">
                {firstTime
                    ? 'Elle est obligatoire pour l’admin. Installez Google Authenticator sur votre téléphone, puis continuez.'
                    : 'Saisissez le code affiché dans Google Authenticator pour Kokot Studio.'}
            </p>

            {error && <FormError message={error} />}
            {!factorIds && !error && <div className="loader" aria-label="Chargement" style={{ margin: '32px auto' }} />}
            {firstTime && <EnrollDevice defaultName="Téléphone principal" onDone={() => {}} />}
            {factorIds && !firstTime && <CodeForm factorIds={factorIds} submitLabel="Vérifier" onVerified={() => {}} />}

            <button type="button" className="two-factor-switch" onClick={() => supabase.auth.signOut({ scope: 'local' })}>
                Utiliser un autre compte
            </button>
        </>
    );
}

const MESSAGES: Record<string, string> = {
    invalid_credentials: 'Adresse ou mot de passe incorrect.',
    otp_expired: 'Code incorrect ou expiré.',
    over_email_send_rate_limit: 'Un code vient d’être envoyé. Patientez une minute avant d’en demander un autre.',
    over_request_rate_limit: 'Trop d’essais. Patientez quelques minutes.',
};
const authMessage = (error: { code?: string; message: string }) => MESSAGES[error.code ?? ''] ?? error.message;

/** Première connexion ou mot de passe oublié : un code reçu par e-mail remplace le mot de passe. */
function EmailCode({ onRecovered, onBack }: { onRecovered: () => void; onBack: () => void }) {
    const [email, setEmail] = useState('');
    const [code, setCode] = useState('');
    const [sent, setSent] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const submit = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError(null);
        const address = email.trim().toLowerCase();
        const { error: failed } = sent
            ? await supabase.auth.verifyOtp({ email: address, token: code, type: 'recovery' })
            : await supabase.auth.resetPasswordForEmail(address);
        setLoading(false);
        if (failed) setError(authMessage(failed));
        else if (sent) onRecovered();
        else setSent(true);
    };

    return (
        <>
            <h1>{sent ? 'Vérifiez vos e-mails' : 'Recevoir un code'}</h1>
            <p className="login-sub">
                {sent
                    ? `Si un compte existe pour ${email.trim()}, un code à 6 chiffres vient d’y être envoyé.`
                    : 'Pour votre première connexion ou si vous avez oublié votre mot de passe.'}
            </p>

            {error && <FormError message={error} />}

            <form onSubmit={submit} className="login-form">
                {sent ? (
                    <label className="login-field" key="code">
                        <span className="form-label">Code reçu par e-mail</span>
                        <input
                            className="form-control two-factor-code"
                            inputMode="numeric"
                            autoComplete="one-time-code"
                            required
                            autoFocus
                            value={code}
                            onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                        />
                    </label>
                ) : (
                    <label className="login-field" key="email">
                        <span className="form-label">Adresse e-mail</span>
                        <input
                            type="email"
                            className="form-control"
                            autoComplete="username"
                            required
                            autoFocus
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                        />
                    </label>
                )}
                <button type="submit" disabled={loading || (sent && code.length !== 6)} className="btn btn-primary login-submit">
                    {loading ? <Loader2 className="spinning" size={18} /> : sent ? 'Continuer' : 'Envoyer le code'}
                </button>
            </form>

            <button type="button" className="two-factor-switch" onClick={onBack}>Revenir à la connexion</button>
        </>
    );
}

interface LoginProps {
    step: 'credentials' | 'code' | 'password';
    /** Raison d’un accès refusé par le serveur. */
    refusal: string | null;
    onRecovered: () => void;
    onPasswordSet: () => void;
}

export function Login({ step, refusal, onRecovered, onPasswordSet }: LoginProps) {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [byEmail, setByEmail] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(refusal);

    // App vérifie ensuite auprès du serveur que ce compte a accès à l’admin.
    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError(null);
        const { error: failed } = await supabase.auth.signInWithPassword({
            email: email.trim().toLowerCase(),
            password,
        });
        setLoading(false);
        if (failed) setError(authMessage(failed));
    };

    return (
        <div className="login">
            <aside className="login-visual">
                <img src={loginBg} alt="" aria-hidden="true" className="login-visual-img" />
                <div className="login-visual-scrim" aria-hidden="true" />
                <div className="login-brand">
                    <img src={logoMarkWhite} alt="" width={30} height={28} />
                    <span>Kokot <span className="login-brand-sub">Studio</span></span>
                </div>
                <div className="login-statement">
                    <h2>La cuisine de Kokot, en coulisses.</h2>
                    <p>Recettes, écran d’accueil, communauté et mises à jour de l’app, au même endroit.</p>
                </div>
            </aside>

            <main className="login-panel">
                <div className="login-form-wrap">
                    {step === 'code' ? <SecondFactor /> : step === 'password' ? (
                        <>
                            <h1>Choisir un mot de passe</h1>
                            <p className="login-sub">Il servira à vos prochaines connexions, avec votre code Google Authenticator.</p>
                            <PasswordForm submitLabel="Enregistrer et continuer" onDone={onPasswordSet} />
                        </>
                    ) : byEmail ? (
                        <EmailCode onRecovered={onRecovered} onBack={() => setByEmail(false)} />
                    ) : (
                        <>
                            <h1>Connexion</h1>
                            <p className="login-sub">Réservée aux administrateurs de Kokot.</p>

                            {error && <FormError message={error} />}

                            <form onSubmit={handleLogin} className="login-form">
                                <label className="login-field">
                                    <span className="form-label">Adresse e-mail</span>
                                    <input
                                        type="email"
                                        className="form-control"
                                        autoComplete="username"
                                        required
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                    />
                                </label>

                                <label className="login-field">
                                    <span className="form-label">Mot de passe</span>
                                    <span className="login-password">
                                        <input
                                            type={showPassword ? 'text' : 'password'}
                                            className="form-control"
                                            autoComplete="current-password"
                                            required
                                            value={password}
                                            onChange={(e) => setPassword(e.target.value)}
                                        />
                                        <button
                                            type="button"
                                            className="row-action"
                                            onClick={() => setShowPassword(s => !s)}
                                            aria-label={showPassword ? 'Masquer le mot de passe' : 'Afficher le mot de passe'}
                                        >
                                            {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                        </button>
                                    </span>
                                </label>

                                <button type="submit" disabled={loading} className="btn btn-primary login-submit">
                                    {loading ? <Loader2 className="spinning" size={18} /> : 'Se connecter'}
                                </button>
                            </form>

                            <button type="button" className="two-factor-switch" onClick={() => setByEmail(true)}>
                                Première connexion ou mot de passe oublié
                            </button>
                        </>
                    )}

                    <p className="login-foot">Session protégée par Supabase.</p>
                </div>
            </main>
        </div>
    );
}
