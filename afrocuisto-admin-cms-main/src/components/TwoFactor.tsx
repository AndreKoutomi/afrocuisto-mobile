import { useState, type FormEvent } from 'react';
import { AlertCircle, Loader2 } from './SolarIcons';
import { mfaErrorMessage, startEnrollment, verifyCode, type Enrollment } from '../lib/mfa';
import './two-factor.css';

export function FormError({ message }: { message: string }) {
    return (
        <div className="login-error" role="alert">
            <AlertCircle size={17} />
            <span>{message}</span>
        </div>
    );
}

interface CodeFormProps {
    factorIds: string[];
    submitLabel: string;
    onVerified: () => void;
}

export function CodeForm({ factorIds, submitLabel, onVerified }: CodeFormProps) {
    const [code, setCode] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const submit = async (e: FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError(null);
        try {
            await verifyCode(factorIds, code);
            onVerified();
        } catch (err) {
            setCode('');
            setError(mfaErrorMessage(err));
        } finally {
            setLoading(false);
        }
    };

    return (
        <form onSubmit={submit} className="login-form">
            {error && <FormError message={error} />}
            <label className="login-field">
                <span className="form-label">Code à 6 chiffres</span>
                <input
                    className="form-control two-factor-code"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    pattern="[0-9]{6}"
                    title="6 chiffres"
                    required
                    autoFocus
                    value={code}
                    onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                />
            </label>
            <button type="submit" disabled={loading || code.length !== 6} className="btn btn-primary login-submit">
                {loading ? <Loader2 className="spinning" size={18} /> : submitLabel}
            </button>
        </form>
    );
}

/** Ajoute un appareil : nom, QR code à scanner, puis premier code pour confirmer. */
export function EnrollDevice({ defaultName, onDone }: { defaultName: string; onDone: () => void }) {
    const [name, setName] = useState(defaultName);
    const [enrollment, setEnrollment] = useState<Enrollment | null>(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const start = async (e: FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError(null);
        try {
            setEnrollment(await startEnrollment(name.trim()));
        } catch (err) {
            setError(mfaErrorMessage(err));
        } finally {
            setLoading(false);
        }
    };

    if (!enrollment) {
        return (
            <form onSubmit={start} className="login-form">
                {error && <FormError message={error} />}
                <label className="login-field">
                    <span className="form-label">Nom de l’appareil</span>
                    <input
                        className="form-control"
                        required
                        maxLength={40}
                        value={name}
                        onChange={(e) => setName(e.target.value)}
                    />
                </label>
                <button type="submit" disabled={loading || !name.trim()} className="btn btn-primary login-submit">
                    {loading ? <Loader2 className="spinning" size={18} /> : 'Afficher le QR code'}
                </button>
            </form>
        );
    }

    return (
        <div className="two-factor-enroll">
            <p>Dans Google Authenticator, touchez + puis « Scanner un code QR ».</p>
            <img src={enrollment.qrCode} alt="QR code à scanner avec Google Authenticator" width={184} height={184} />
            <details>
                <summary>Impossible de scanner ?</summary>
                <p>Choisissez « Saisir une clé de configuration » et entrez cette clé. Ne la partagez avec personne.</p>
                <code>{enrollment.secret}</code>
            </details>
            <CodeForm factorIds={[enrollment.factorId]} submitLabel="Activer" onVerified={onDone} />
        </div>
    );
}
