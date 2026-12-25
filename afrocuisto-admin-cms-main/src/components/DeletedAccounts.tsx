import './deleted-accounts.css';

export interface DeletedAccount {
    user_id: string;
    email: string;
    display_name: string;
    provider: string;
    was_banned: boolean;
    favorites_count: number;
    cooked_count: number;
    posts_count: number;
    comments_count: number;
    registered_at: string | null;
    last_sign_in_at: string | null;
    deleted_at: string;
    deleted_by: 'user' | 'admin';
}

interface Props {
    accounts: DeletedAccount[];
    search: string;
    error: string | null;
    /** Adresses des comptes ouverts, pour repérer une réinscription. */
    activeEmails: Set<string>;
}

const day = (value: string | null) =>
    value ? new Date(value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' }) : 'Jamais';

const count = (value: number, one: string, many: string) => (value ? `${value} ${value > 1 ? many : one}` : '');

function activity(account: DeletedAccount) {
    return [
        count(account.favorites_count, 'favori', 'favoris'),
        count(account.cooked_count, 'plat cuisiné', 'plats cuisinés'),
        count(account.posts_count, 'publication', 'publications'),
        count(account.comments_count, 'commentaire', 'commentaires'),
    ].filter(Boolean).join(', ') || 'Aucune activité';
}

/** Trace des comptes supprimés : lecture seule. */
export function DeletedAccounts({ accounts, search, error, activeEmails }: Props) {
    if (error) return <p className="deleted-empty" role="alert">{error}</p>;

    const query = search.trim().toLowerCase();
    const shown = accounts.filter(account =>
        !query || account.display_name.toLowerCase().includes(query) || account.email.includes(query));
    if (!shown.length) {
        return <p className="deleted-empty">{query ? `Aucun compte supprimé ne correspond à « ${search} ».` : 'Aucun compte supprimé.'}</p>;
    }

    return (
        <ul className="deleted-list">
            {shown.map(account => (
                <li key={account.user_id} className="deleted-row">
                    <div className="deleted-who">
                        <strong>{account.display_name || 'Sans nom'}</strong>
                        <span>{account.email || 'Sans adresse'}</span>
                    </div>
                    <div className="deleted-facts">
                        <span>Inscrit le {day(account.registered_at)}{account.provider === 'google' && ' avec Google'}</span>
                        <span>{activity(account)}</span>
                    </div>
                    <div className="deleted-facts">
                        <span>Supprimé le {day(account.deleted_at)}</span>
                        <span>{account.deleted_by === 'user' ? 'Par l’utilisateur' : 'Par l’administration'}</span>
                    </div>
                    <div className="deleted-tags">
                        {account.was_banned && <span className="deleted-tag is-danger">Était désactivé</span>}
                        {activeEmails.has(account.email) && account.email && <span className="deleted-tag">Réinscrit</span>}
                    </div>
                </li>
            ))}
        </ul>
    );
}
