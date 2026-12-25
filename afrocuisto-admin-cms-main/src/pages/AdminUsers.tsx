import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { createPortal } from 'react-dom';
import { AdminSelect } from '../components/AdminSelect';
import { FormError } from '../components/TwoFactor';
import { useModalFocus } from '../components/useModalFocus';
import { Copy, Edit2, Lock, RefreshCw, Search, UserCheck, UserPlus, X } from '../components/SolarIcons';
import {
    ROLES, errorText, fetchAdminEvents, fetchAdmins, roleLabel, runAdminAction, useMe,
    type AdminAccount, type AdminAction, type AdminEvent, type AdminRole,
} from '../lib/adminAccounts';
import { confirmAction, notify, type DialogOptions } from '../lib/dialogs';
import './admin-users.css';

const EVENT_LABELS: Record<string, string> = {
    create: 'Accès donné',
    role: 'Rôle changé',
    suspend: 'Accès suspendu',
    reactivate: 'Accès rétabli',
    reset_mfa: 'Double authentification réinitialisée',
    sign_out: 'Sessions fermées',
    remove: 'Accès retiré',
    waitlist_mail: 'Annonce Google Play envoyée',
};

const formatDate = (value: string) =>
    new Date(value).toLocaleString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });

const invitationFor = (account: { name: string; email: string }) =>
    `Bonjour ${account.name},

Vous avez maintenant accès à l’admin de Kokot.

1. Ouvrez ${window.location.origin}/login
2. Touchez « Première connexion ou mot de passe oublié »
3. Entrez votre adresse ${account.email}, puis le code reçu par e-mail
4. Installez Google Authenticator et scannez le QR code affiché
5. Choisissez votre mot de passe`;

async function copyInvitation(account: { name: string; email: string }) {
    try {
        await navigator.clipboard.writeText(invitationFor(account));
        notify('Instructions copiées. Envoyez-les à la personne.');
    } catch {
        notify('Copie impossible dans ce navigateur.', 'error');
    }
}

const suspendQuestion = (account: AdminAccount): DialogOptions => ({
    title: 'Suspendre cet accès ?',
    message: `${account.email} ne pourra plus utiliser l’admin, jusqu’à ce que vous rétablissiez son accès.`,
    confirmLabel: 'Suspendre',
    danger: true,
});

function StatusBadge({ account }: { account: AdminAccount }) {
    if (!account.isActive) return <span className="badge badge-primary">Suspendu</span>;
    if (!account.lastSeenAt) return <span className="badge">Jamais connecté</span>;
    return <span className="badge badge-success">Actif</span>;
}

interface AccountDialogProps {
    /** Absent pour un nouveau compte. */
    account?: AdminAccount;
    onClose: () => void;
    onChanged: () => void;
}

function AccountDialog({ account, onClose, onChanged }: AccountDialogProps) {
    const dialogRef = useModalFocus(onClose);
    const [name, setName] = useState(account?.name ?? '');
    const [email, setEmail] = useState(account?.email ?? '');
    const [role, setRole] = useState<AdminRole>(account?.role ?? 'editor');
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [created, setCreated] = useState(false);

    const run = async (action: AdminAction) => {
        setBusy(true);
        setError(null);
        try {
            await runAdminAction(action);
            onChanged();
            return true;
        } catch (err) {
            setError(errorText(err));
            return false;
        } finally {
            setBusy(false);
        }
    };

    const submit = async (e: FormEvent) => {
        e.preventDefault();
        if (!account) {
            if (await run({ action: 'create', email, name, role })) setCreated(true);
        } else if (await run({ action: 'update', id: account.id, name, role })) {
            notify('Compte mis à jour.');
            onClose();
        }
    };

    const manage = async (
        action: 'suspend' | 'reactivate' | 'reset_mfa' | 'sign_out' | 'remove',
        done: string,
        question?: DialogOptions
    ) => {
        if (!account || (question && !await confirmAction(question))) return;
        if (await run({ action, id: account.id })) {
            notify(done);
            onClose();
        }
    };

    return createPortal(
        <div className="modal-overlay" onMouseDown={e => { if (e.target === e.currentTarget) onClose(); }}>
            <div ref={dialogRef} className="modal-content admin-dialog" role="dialog" aria-modal="true" aria-labelledby="admin-dialog-title" tabIndex={-1}>
                <header>
                    <h2 id="admin-dialog-title">{created ? 'Accès donné' : account ? account.name || account.email : 'Nouveau compte admin'}</h2>
                    <button type="button" className="row-action" onClick={onClose} aria-label="Fermer"><X size={18} /></button>
                </header>

                {error && <FormError message={error} />}

                {created ? (
                    <>
                        <p>Aucun e-mail n’est parti. Envoyez ces instructions à {name.trim()} :</p>
                        <pre>{invitationFor({ name: name.trim(), email: email.trim().toLowerCase() })}</pre>
                        <div className="admin-dialog-end">
                            <button type="button" className="btn btn-secondary" onClick={onClose}>Fermer</button>
                            <button type="button" className="btn btn-primary" onClick={() => copyInvitation({ name: name.trim(), email: email.trim().toLowerCase() })}>
                                <Copy size={15} /> Copier
                            </button>
                        </div>
                    </>
                ) : (
                    <form onSubmit={submit}>
                        <label>
                            <span className="form-label">Nom</span>
                            <input className="form-control" required maxLength={60} value={name} onChange={e => setName(e.target.value)} />
                        </label>
                        <label>
                            <span className="form-label">Adresse e-mail</span>
                            <input type="email" className="form-control" required disabled={Boolean(account)} value={email} onChange={e => setEmail(e.target.value)} />
                        </label>
                        <fieldset>
                            <legend className="form-label">Rôle</legend>
                            {ROLES.map(option => (
                                <label key={option.value} className="admin-role">
                                    <input type="radio" name="role" checked={role === option.value} onChange={() => setRole(option.value)} />
                                    <span>{option.label}<small>{option.description}</small></span>
                                </label>
                            ))}
                        </fieldset>
                        <div className="admin-dialog-end">
                            <button type="button" className="btn btn-secondary" onClick={onClose}>Annuler</button>
                            <button type="submit" className="btn btn-primary" disabled={busy}>{account ? 'Enregistrer' : 'Donner l’accès'}</button>
                        </div>
                    </form>
                )}

                {account && (
                    <div className="admin-dialog-actions">
                        <button type="button" className="btn btn-secondary" onClick={() => copyInvitation(account)}>
                            Copier les instructions de connexion
                        </button>
                        <button type="button" className="btn btn-secondary" disabled={busy} onClick={() => manage('sign_out', 'Sessions fermées.', {
                            title: 'Fermer toutes ses sessions ?',
                            message: `${account.email} devra se reconnecter à l’admin et à l’app.`,
                            confirmLabel: 'Fermer les sessions',
                        })}>
                            Fermer toutes ses sessions
                        </button>
                        {account.devices > 0 && (
                            <button type="button" className="btn btn-secondary" disabled={busy} onClick={() => manage('reset_mfa', 'Double authentification réinitialisée.', {
                                title: 'Réinitialiser la double authentification ?',
                                message: 'À faire si la personne a perdu son téléphone. Ses appareils sont retirés et elle en enregistrera un nouveau à la prochaine connexion. Assurez-vous que la demande vient bien d’elle.',
                                confirmLabel: 'Réinitialiser',
                                danger: true,
                            })}>
                                Réinitialiser la double authentification
                            </button>
                        )}
                        {account.isActive ? (
                            <button type="button" className="btn btn-secondary" disabled={busy} onClick={() => manage('suspend', 'Accès suspendu.', suspendQuestion(account))}>
                                Suspendre l’accès
                            </button>
                        ) : (
                            <button type="button" className="btn btn-secondary" disabled={busy} onClick={() => manage('reactivate', 'Accès rétabli.')}>
                                Rétablir l’accès
                            </button>
                        )}
                        <button type="button" className="btn btn-danger" disabled={busy} onClick={() => manage('remove', 'Accès retiré.', {
                            title: 'Retirer cet accès ?',
                            message: `${account.email} n’aura plus accès à l’admin. Son compte de l’app est conservé et réapparaît dans « Utilisateurs de l’app ».`,
                            confirmLabel: 'Retirer l’accès',
                            danger: true,
                        })}>
                            Retirer l’accès à l’admin
                        </button>
                    </div>
                )}
            </div>
        </div>,
        document.body
    );
}

export function AdminUsersPage() {
    const { me, reload } = useMe();
    const isOwner = me.role === 'owner';
    const [accounts, setAccounts] = useState<AdminAccount[]>([]);
    const [events, setEvents] = useState<AdminEvent[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [search, setSearch] = useState('');
    const [roleFilter, setRoleFilter] = useState('all');
    const [dialog, setDialog] = useState<{ account?: AdminAccount } | null>(null);

    const load = useCallback(() => Promise.all([fetchAdmins(), isOwner ? fetchAdminEvents() : []])
        .then(([list, log]) => {
            setAccounts(list);
            setEvents(log);
            setError(null);
        })
        .catch(err => setError(errorText(err)))
        .finally(() => setLoading(false)), [isOwner]);

    useEffect(() => { void load(); }, [load]);

    const toggleAccess = async (account: AdminAccount) => {
        if (account.isActive && !await confirmAction(suspendQuestion(account))) return;
        try {
            await runAdminAction({ action: account.isActive ? 'suspend' : 'reactivate', id: account.id });
            notify(account.isActive ? 'Accès suspendu.' : 'Accès rétabli.');
            await load();
        } catch (err) {
            notify(errorText(err), 'error');
        }
    };

    const query = search.trim().toLowerCase();
    const shown = accounts.filter(account =>
        (roleFilter === 'all' || account.role === roleFilter)
        && (!query || account.name.toLowerCase().includes(query) || account.email.includes(query)));

    return (
        <div className="admin-users">
            <div className="page-head">
                <p className="page-lede">Les personnes qui ont accès à cet admin, leur rôle et leur activité.</p>
                {isOwner && (
                    <button type="button" className="btn btn-primary" onClick={() => setDialog({})}>
                        <UserPlus size={16} /> Nouveau compte admin
                    </button>
                )}
            </div>

            <div className="toolbar">
                <label className="search-field" style={{ flex: 1 }}>
                    <Search size={15} />
                    <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Rechercher par nom ou e-mail" aria-label="Rechercher un compte admin" />
                </label>
                <div className="toolbar-end">
                    <AdminSelect
                        ariaLabel="Filtrer par rôle"
                        value={roleFilter}
                        onChange={setRoleFilter}
                        options={[{ value: 'all', label: 'Tous les rôles' }, ...ROLES.map(({ value, label }) => ({ value, label }))]}
                        triggerStyle={{ height: '36px', minWidth: '160px', borderRadius: '999px' }}
                    />
                    <button type="button" className="row-action" onClick={load} aria-label="Actualiser" title="Actualiser">
                        <RefreshCw size={16} />
                    </button>
                </div>
            </div>

            {error && <FormError message={error} />}

            {loading ? <div className="loader" aria-label="Chargement" style={{ margin: '48px auto' }} /> : (
                <div className="card table-wrapper">
                    <table className="table">
                        <thead>
                            <tr><th>Compte</th><th>Rôle</th><th>État</th><th>Double authentification</th><th>Dernière activité</th>{isOwner && <th><span className="sr-only">Gérer</span></th>}</tr>
                        </thead>
                        <tbody>
                            {shown.map(account => (
                                <tr key={account.id}>
                                    <td>
                                        {account.name || account.email}{account.id === me.id && ' (vous)'}
                                        <small>{account.email}</small>
                                    </td>
                                    <td>{roleLabel(account.role)}</td>
                                    <td><StatusBadge account={account} /></td>
                                    <td className="text-muted">
                                        {account.devices === 0 ? 'Non activée' : `${account.devices} appareil${account.devices > 1 ? 's' : ''}`}
                                    </td>
                                    <td className="text-muted">{account.lastSeenAt ? formatDate(account.lastSeenAt) : 'Aucune'}</td>
                                    {isOwner && (
                                        <td>
                                            {account.id === me.id ? (
                                                <small>Un autre propriétaire peut suspendre votre compte.</small>
                                            ) : (
                                                <div className="row-actions">
                                                    <button type="button" className="btn btn-secondary" onClick={() => toggleAccess(account)} aria-label={`${account.isActive ? 'Suspendre' : 'Rétablir'} ${account.name || account.email}`}>
                                                        {account.isActive ? <><Lock size={15} /> Suspendre</> : <><UserCheck size={15} /> Rétablir</>}
                                                    </button>
                                                    <button type="button" className="row-action" onClick={() => setDialog({ account })} aria-label={`Gérer ${account.name || account.email}`} title="Gérer">
                                                        <Edit2 size={16} />
                                                    </button>
                                                </div>
                                            )}
                                        </td>
                                    )}
                                </tr>
                            ))}
                            {shown.length === 0 && !error && <tr><td colSpan={6} className="text-muted">Aucun compte ne correspond.</td></tr>}
                        </tbody>
                    </table>
                </div>
            )}

            {isOwner && events.length > 0 && (
                <section>
                    <h2>Journal</h2>
                    <div className="card table-wrapper">
                        <table className="table">
                            <thead><tr><th>Date</th><th>Action</th><th>Compte concerné</th><th>Par</th></tr></thead>
                            <tbody>
                                {events.map(event => (
                                    <tr key={event.id}>
                                        <td className="text-muted">{formatDate(event.created_at)}</td>
                                        <td>{EVENT_LABELS[event.action] ?? event.action}{event.detail && <small>{event.detail}</small>}</td>
                                        <td>{event.target_email}</td>
                                        <td className="text-muted">{event.actor_email}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </section>
            )}

            {dialog && (
                <AccountDialog
                    account={dialog.account}
                    onClose={() => setDialog(null)}
                    onChanged={() => { void load(); void reload(); }}
                />
            )}
        </div>
    );
}
