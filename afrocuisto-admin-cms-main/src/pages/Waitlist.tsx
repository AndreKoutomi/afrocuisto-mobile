import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { createPortal } from 'react-dom';
import { FormError } from '../components/TwoFactor';
import { useModalFocus } from '../components/useModalFocus';
import { Mail, RefreshCw, Search, Send, Trash2, X } from '../components/SolarIcons';
import { errorText } from '../lib/adminAccounts';
import { confirmAction, notify } from '../lib/dialogs';
import {
    fetchStatus, fetchSubscribers, previewAnnouncement, removeSubscriber, sendAnnouncement, sendTest,
    type Announcement, type AnnouncementStatus, type SendReport, type Subscriber,
} from '../lib/waitlist';
import './admin-users.css';
import './waitlist.css';

const DEFAULT_MAIL: Announcement = {
    subject: 'Kokot est sur Google Play',
    title: 'Kokot est arrivée sur Google Play',
    message: `Bonjour,

Vous nous aviez laissé votre adresse pour être prévenu de la sortie : c’est fait, Kokot s’installe maintenant depuis Google Play.

Vous y trouverez des recettes africaines avec leur histoire, leurs ingrédients et leurs étapes, à cuisiner chez vous.

Merci d’avoir attendu, et bonne cuisine !`,
};

const formatDate = (value: string) => new Date(value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' });
const people = (count: number) => `${count} personne${count > 1 ? 's' : ''}`;

function AnnouncementDialog({ onClose, onSent }: { onClose: () => void; onSent: () => void }) {
    const dialogRef = useModalFocus(onClose);
    const [mail, setMail] = useState(DEFAULT_MAIL);
    const [status, setStatus] = useState<AnnouncementStatus | null>(null);
    const [html, setHtml] = useState('');
    const [busy, setBusy] = useState<'test' | 'send' | null>(null);
    const [error, setError] = useState<string | null>(null);
    const [report, setReport] = useState<SendReport | null>(null);

    useEffect(() => { fetchStatus().then(setStatus).catch(err => setError(errorText(err))); }, []);

    const complete = Boolean(mail.subject.trim() && mail.title.trim() && mail.message.trim());
    useEffect(() => {
        if (!complete) return;
        let current = true;
        const timer = setTimeout(() => {
            previewAnnouncement(mail)
                .then(result => { if (current) setHtml(result.html); })
                .catch(err => { if (current) setError(errorText(err)); });
        }, 400);
        return () => { current = false; clearTimeout(timer); };
    }, [mail, complete]);

    const field = (key: keyof Announcement) => ({
        className: 'form-control',
        required: true,
        value: mail[key],
        onChange: (e: { target: { value: string } }) => setMail({ ...mail, [key]: e.target.value }),
    });

    const batch = status ? Math.min(status.pending, status.remaining) : 0;
    const ready = Boolean(status?.configured && status.published && batch);

    const test = async () => {
        setBusy('test');
        setError(null);
        try {
            await sendTest(mail);
            notify(`Mail de test envoyé à ${status?.testTo}.`);
        } catch (err) {
            setError(errorText(err));
        } finally {
            setBusy(null);
        }
    };

    const send = async (e: FormEvent) => {
        e.preventDefault();
        if (!await confirmAction({
            title: `Envoyer l’annonce à ${people(batch)} ?`,
            message: 'Les mails partent tout de suite. Un mail envoyé ne peut pas être annulé.',
            confirmLabel: 'Envoyer',
        })) return;
        setBusy('send');
        setError(null);
        try {
            setReport(await sendAnnouncement(mail));
        } catch (err) {
            setError(errorText(err));
        } finally {
            setBusy(null);
            onSent();
        }
    };

    return createPortal(
        <div className="modal-overlay" onMouseDown={e => { if (e.target === e.currentTarget && !busy) onClose(); }}>
            <div ref={dialogRef} className={`modal-content admin-dialog${report ? '' : ' waitlist-dialog'}`} role="dialog" aria-modal="true" aria-labelledby="waitlist-dialog-title" tabIndex={-1}>
                <header>
                    <h2 id="waitlist-dialog-title">{!report ? 'Annoncer la sortie sur Google Play' : report.uncertain ? 'Envoi à vérifier' : 'Annonce envoyée'}</h2>
                    <button type="button" className="row-action" onClick={onClose} disabled={busy === 'send'} aria-label="Fermer"><X size={18} /></button>
                </header>

                {error && <FormError message={error} />}

                {report ? (
                    <div className="waitlist-report">
                        <p>{report.uncertain
                            ? `Resend n’a pas confirmé l’envoi à ${people(report.sent)}. Regardez dans Resend, page « Emails », s’il est parti. Par prudence, ces personnes sont marquées comme prévenues pour ne pas leur écrire deux fois.`
                            : `${people(report.sent)} ${report.sent > 1 ? 'vont' : 'va'} recevoir le mail.`}</p>
                        {report.invalid.length > 0 && <p>Adresses refusées par Resend, à retirer de la liste : {report.invalid.join(', ')}</p>}
                        {report.pending > report.invalid.length && (
                            <p>Il reste {people(report.pending - report.invalid.length)} à prévenir : revenez demain pour envoyer la suite.</p>
                        )}
                        <div className="admin-dialog-end">
                            <button type="button" className="btn btn-primary" onClick={onClose}>Fermer</button>
                        </div>
                    </div>
                ) : (
                    <form onSubmit={send}>
                        <div className="waitlist-columns">
                            <div className="waitlist-fields">
                                <label><span className="form-label">Objet</span><input {...field('subject')} maxLength={120} /></label>
                                <label><span className="form-label">Titre</span><input {...field('title')} maxLength={80} /></label>
                                <label><span className="form-label">Message</span><textarea {...field('message')} maxLength={3000} rows={11} /></label>
                                {status && (
                                    <ul className="waitlist-checks">
                                        {!status.configured && <li>La clé Resend n’est pas encore enregistrée sur le serveur : aucun mail ne peut partir.</li>}
                                        {!status.published && <li>Kokot n’est pas encore visible sur Google Play. L’envoi s’ouvrira dès que la page existera.</li>}
                                        {status.pending === 0 && <li>Personne n’attend cette annonce pour le moment.</li>}
                                        {status.pending > 0 && status.remaining === 0 && <li>Les annonces du jour sont parties. La suite pourra partir demain.</li>}
                                        {status.remaining > 0 && status.pending > status.remaining && (
                                            <li>{status.pending} personnes à prévenir, {status.remaining} aujourd’hui. Le reste du quota quotidien est gardé pour les codes de connexion de l’app.</li>
                                        )}
                                    </ul>
                                )}
                            </div>
                            <iframe title="Aperçu du mail" sandbox="" srcDoc={html} />
                        </div>
                        <div className="admin-dialog-end">
                            <button type="button" className="btn btn-secondary" onClick={test} disabled={!status?.configured || !complete || busy !== null}>
                                {busy === 'test' ? 'Envoi du test…' : 'M’envoyer un test'}
                            </button>
                            <button type="submit" className="btn btn-primary" disabled={!ready || !complete || busy !== null}>
                                <Send size={15} /> {busy === 'send' ? 'Envoi…' : batch ? `Envoyer à ${people(batch)}` : 'Envoyer'}
                            </button>
                        </div>
                    </form>
                )}
            </div>
        </div>,
        document.body
    );
}

export function WaitlistPage() {
    const [list, setList] = useState<Subscriber[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [search, setSearch] = useState('');
    const [composing, setComposing] = useState(false);

    const load = useCallback(() => fetchSubscribers()
        .then(rows => { setList(rows); setError(null); })
        .catch(err => setError(errorText(err)))
        .finally(() => setLoading(false)), []);

    useEffect(() => { void load(); }, [load]);

    const remove = async (person: Subscriber) => {
        if (!await confirmAction({ title: 'Supprimer cet inscrit ?', message: `${person.email} sera retiré de la liste et ne recevra pas l’annonce.`, confirmLabel: 'Supprimer', danger: true })) return;
        try {
            await removeSubscriber(person.id);
            await load();
        } catch (err) {
            notify(errorText(err), 'error');
        }
    };

    const query = search.trim().toLowerCase();
    const shown = list.filter(person => person.email.toLowerCase().includes(query));
    const waiting = list.filter(person => !person.notified_at).length;

    return (
        <div className="admin-users">
            <div className="page-head">
                <p className="page-lede">
                    Les personnes qui ont laissé leur adresse sur le site pour être prévenues de la sortie sur Google Play.
                    {!loading && !error && ` ${list.length} inscrit${list.length > 1 ? 's' : ''}, ${waiting} à prévenir.`}
                </p>
                <button type="button" className="btn btn-primary" onClick={() => setComposing(true)}>
                    <Mail size={16} /> Annoncer la sortie
                </button>
            </div>

            <div className="toolbar">
                <label className="search-field" style={{ flex: 1 }}>
                    <Search size={15} />
                    <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Rechercher par e-mail" aria-label="Rechercher un inscrit" />
                </label>
                <div className="toolbar-end">
                    <button type="button" className="row-action" onClick={load} aria-label="Actualiser" title="Actualiser"><RefreshCw size={16} /></button>
                </div>
            </div>

            {error && <FormError message={error} />}

            {loading ? <div className="loader" aria-label="Chargement" style={{ margin: '48px auto' }} /> : (
                <div className="card table-wrapper">
                    <table className="table">
                        <thead><tr><th>Adresse e-mail</th><th>Téléphone</th><th>Inscription</th><th>Annonce</th><th><span className="sr-only">Supprimer</span></th></tr></thead>
                        <tbody>
                            {shown.map(person => (
                                <tr key={person.id}>
                                    <td>{person.email}</td>
                                    <td className="text-muted">{person.platform === 'ios' ? 'iPhone' : 'Android'}</td>
                                    <td className="text-muted">{formatDate(person.created_at)}</td>
                                    <td>{person.notified_at
                                        ? <span className="badge badge-success">Prévenu le {formatDate(person.notified_at)}</span>
                                        : <span className="badge">À prévenir</span>}</td>
                                    <td>
                                        <div className="row-actions">
                                            <button type="button" className="row-action is-danger" onClick={() => remove(person)} aria-label={`Supprimer ${person.email}`} title="Supprimer"><Trash2 size={16} /></button>
                                        </div>
                                    </td>
                                </tr>
                            ))}
                            {shown.length === 0 && !error && (
                                <tr><td colSpan={5} className="text-muted">{list.length ? 'Aucune adresse ne correspond.' : 'Personne ne s’est encore inscrit depuis le site.'}</td></tr>
                            )}
                        </tbody>
                    </table>
                </div>
            )}

            {composing && <AnnouncementDialog onClose={() => setComposing(false)} onSent={load} />}
        </div>
    );
}
