/**
 * ============================================================================
 * EXPLICATION DU FICHIER POUR LES DÉBUTANTS
 * ============================================================================
 * Rôle principal : Le gestionnaire des comptes utilisateurs. Affiche les personnes inscrites sur l'application.
 * 
 * Conseils de lecture :
 * - Cherchez les mots-clés "function" ou "const" pour voir les actions définies.
 * - Le mot "return" suivi de balises HTML (ex: <div>) indique un élément visuel (Composant React).
 * - "import" en haut signifie qu'on utilise des outils d'autres fichiers pour s'aider.
 * ============================================================================
 */

import { useEffect, useState } from 'react';
import { confirmAction, notify } from '../lib/dialogs';
import { supabase, supabaseAdmin } from '../lib/supabase';
import { useMe } from '../lib/adminAccounts';
import { AdminSelect } from '../components/AdminSelect';
import { DeletedAccounts, type DeletedAccount } from '../components/DeletedAccounts';
import {
    Edit2, ShieldAlert, ShieldCheck, UserPlus, MoreHorizontal,
    History, CreditCard, Activity, Trash2, X, Users,
    Search, Mail, Check, Copy, Heart, RefreshCw
} from '../components/SolarIcons';

interface UserProfile {
    id: string;
    name?: string;
    email?: string;
    language?: string;
    dark_mode?: boolean;
    joined_date?: string;
    updated_at?: string;
    favorites?: string[];
    shopping_list?: any[];
    avatar?: string;
    is_banned?: boolean;
    last_sign_in?: string;
}

export function UsersPage() {
    const { me } = useMe();
    const [users, setUsers] = useState<UserProfile[]>([]);
    const [deleted, setDeleted] = useState<DeletedAccount[]>([]);
    const [deletedError, setDeletedError] = useState<string | null>(null);
    const [view, setView] = useState<'active' | 'deleted'>('active');
    const [loading, setLoading] = useState(true);
    const [search, setSearch] = useState('');
    const [sortBy, setSortBy] = useState<'name' | 'date' | 'favorites'>('date');
    const [copied, setCopied] = useState<string | null>(null);
    const [error, setError] = useState<string | null>(null);

    // Modern Management State
    const [selectedUser, setSelectedUser] = useState<UserProfile | null>(null);
    const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
    const [isEditModalOpen, setIsEditModalOpen] = useState(false);
    const [activeTab, setActiveTab] = useState<'info' | 'history'>('info');

    // Form State for new/edit user
    const [formData, setFormData] = useState({ name: '', email: '', password: '' });
    const [processing, setProcessing] = useState(false);

    useEffect(() => {
        fetchUsers();
    }, []);

    async function fetchUsers() {
        setLoading(true);
        setError(null);
        try {
            const { data: traces, error: tracesError } = await supabaseAdmin
                .from('deleted_accounts')
                .select('*')
                .order('deleted_at', { ascending: false });
            setDeleted(traces || []);
            setDeletedError(tracesError ? 'Les comptes supprimés ne sont pas lisibles. Vérifiez que la migration 17 est appliquée.' : null);

            // 1. Récupérer les profils (données de l'app) via le client Admin pour bypass RLS
            const { data: profiles, error: profilesError } = await supabaseAdmin
                .from('profiles')
                .select('*');

            if (profilesError) {
                console.warn('Erreur profiles:', profilesError.message);
            }

            // 2. Récupérer les comptes Auth via le client SERVICE_ROLE (obligatoire pour auth.admin)
            const { data: authData, error: authError } = await supabaseAdmin.auth.admin.listUsers({ perPage: 1000 });

            if (authError) throw authError;

            const authUsers = authData?.users || [];
            const authMap = new Map((authUsers || []).map((au: any) => [au.id, au]));

            // 3. Fusionner (On part de TOUS les profils DATABASE comme source de vérité)
            const mergedUsers: UserProfile[] = (profiles || []).map((profile: any) => {
                const auth = authMap.get(profile.id);
                return {
                    id: profile.id,
                    email: auth?.email || profile.email,
                    name: profile.display_name || auth?.user_metadata?.display_name || auth?.user_metadata?.full_name || 'Gourmet Afro',
                    language: 'fr',
                    dark_mode: false,
                    joined_date: profile.created_at || auth?.created_at,
                    updated_at: profile.updated_at || auth?.updated_at,
                    favorites: profile.cooked_recipe_ids || [],
                    shopping_list: [],
                    avatar: profile.avatar_url || auth?.user_metadata?.avatar_url,
                    is_banned: Boolean(profile.is_banned) || !!auth?.banned_until || auth?.user_metadata?.banned === true,
                    last_sign_in: auth?.last_sign_in_at
                };
            });

            // 4. Ajouter les comptes Auth qui n'auraient pas encore de profil (cas rare)
            const profilesIds = new Set((profiles || []).map(p => p.id));
            authUsers.forEach((au: any) => {
                if (!profilesIds.has(au.id)) {
                    mergedUsers.push({
                        id: au.id,
                        email: au.email,
                        name: au.user_metadata?.full_name || 'Nouveau compte',
                        joined_date: au.created_at,
                        is_banned: !!au.banned_until || au.user_metadata?.banned === true,
                        last_sign_in: au.last_sign_in_at
                    });
                }
            });

            // Les comptes de l’admin se gèrent dans « Utilisateurs admin ».
            setUsers(mergedUsers.filter(user => !me.adminIds.includes(user.id)));
        } catch (err: any) {
            console.error('Erreur chargement utilisateurs:', err);
            setError(err.message || 'Erreur lors du chargement des utilisateurs.');
        } finally {
            setLoading(false);
        }
    }

    const createUser = async (e: React.FormEvent) => {
        e.preventDefault();
        setProcessing(true);
        try {
            const { data, error: authError } = await supabaseAdmin.auth.admin.createUser({
                email: formData.email,
                password: formData.password,
                email_confirm: true,
                user_metadata: { full_name: formData.name }
            });
            if (authError) throw authError;

            if (data?.user) {
                await supabaseAdmin.from('profiles').upsert([{
                    id: data.user.id,
                    display_name: formData.name,
                    email: formData.email
                }]);
            }

            setIsCreateModalOpen(false);
            setFormData({ name: '', email: '', password: '' });
            fetchUsers();
            notify('Utilisateur créé.');
        } catch (err: any) {
            notify('Création impossible : ' + err.message, 'error');
        } finally {
            setProcessing(false);
        }
    };

    const deleteUser = async (id: string) => {
        if (!await confirmAction({ title: 'Supprimer ce compte ?', message: 'Le compte et ses données sont effacés, c’est définitif. Une trace reste dans « Supprimés », et la personne pourra se réinscrire avec la même adresse.', confirmLabel: 'Supprimer', danger: true })) return;
        setProcessing(true);
        try {
            const { error: delError } = await supabaseAdmin.auth.admin.deleteUser(id);
            if (delError) throw delError;
            // Les photos de profil sont des fichiers publics : elles ne partent pas avec le compte.
            const avatars = supabaseAdmin.storage.from('profile-avatars');
            const { data: photos } = await avatars.list(id);
            if (photos?.length) await avatars.remove(photos.map(photo => `${id}/${photo.name}`));
            fetchUsers();
            setSelectedUser(null);
            notify('Compte supprimé.');
        } catch (err: any) {
            notify('Suppression impossible : ' + err.message, 'error');
        } finally {
            setProcessing(false);
        }
    };

    const toggleBan = async (user: UserProfile) => {
        const newBanStatus = !user.is_banned;
        setProcessing(true);
        try {
            const { error: banError } = await supabaseAdmin.auth.admin.updateUserById(user.id, {
                user_metadata: { banned: newBanStatus },
            });
            if (banError) throw banError;
            await supabaseAdmin.from('profiles').update({ is_banned: newBanStatus }).eq('id', user.id);

            fetchUsers();
            if (selectedUser?.id === user.id) {
                setSelectedUser({ ...user, is_banned: newBanStatus });
            }
            notify(newBanStatus ? 'Utilisateur désactivé.' : 'Utilisateur réactivé.');
        } catch (err: any) {
            notify('Changement impossible : ' + err.message, 'error');
        } finally {
            setProcessing(false);
        }
    };

    const updateProfile = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!selectedUser) return;
        setProcessing(true);
        try {
            const { error: upError } = await supabaseAdmin
                .from('profiles')
                .upsert({
                    id: selectedUser.id,
                    display_name: formData.name,
                    updated_at: new Date().toISOString()
                });
            if (upError) throw upError;

            fetchUsers();
            setIsEditModalOpen(false);
            notify('Profil mis à jour.');
        } catch (err: any) {
            notify('Mise à jour impossible : ' + err.message, 'error');
        } finally {
            setProcessing(false);
        }
    };

    const copyEmail = (email: string) => {
        navigator.clipboard.writeText(email).then(() => {
            setCopied(email);
            setTimeout(() => setCopied(null), 2000);
        });
    };

    const filtered = users
        .filter(u => {
            const q = search.toLowerCase();
            return !q || u.name?.toLowerCase().includes(q) || u.email?.toLowerCase().includes(q);
        })
        .sort((a, b) => {
            if (sortBy === 'name') return (a.name || '').localeCompare(b.name || '');
            if (sortBy === 'favorites') return (b.favorites?.length || 0) - (a.favorites?.length || 0);
            return new Date(b.joined_date || 0).getTime() - new Date(a.joined_date || 0).getTime();
        });

    const stats = {
        total: users.length,
        darkMode: users.filter(u => u.dark_mode).length,
        avgFavorites: users.length > 0
            ? (users.reduce((acc, u) => acc + (u.favorites?.length || 0), 0) / users.length).toFixed(1)
            : 0,
    };

    const getInitials = (name?: string, email?: string) => {
        if (name && name.trim()) return name.trim().slice(0, 2).toUpperCase();
        if (email) return email.slice(0, 2).toUpperCase();
        return '??';
    };

    const getAvatarColor = (id: string): [string, string] => {
        const tones = ['#7a6f66', '#5f6b66', '#7c5f55', '#66615b', '#6b0103'];
        const tone = tones[(id?.charCodeAt(id.length - 1) || 0) % tones.length];
        return [tone, tone];
    };


    const langLabel = (lang?: string) => {
        if (lang === 'en') return '🇬🇧 Anglais';
        if (lang === 'es') return '🇪🇸 Espagnol';
        return '🇫🇷 Français';
    };

    return (
        <div style={{ width: '100%', boxSizing: 'border-box' }}>
            <div className="page-head">
                <p className="page-lede">Les comptes de l’app : accès, activité et préférences.</p>
                <button
                    className="btn btn-primary"
                    onClick={() => {
                        setFormData({ name: '', email: '', password: '' });
                        setIsCreateModalOpen(true);
                    }}
                >
                    <UserPlus size={16} /> Nouvel utilisateur
                </button>
            </div>

            {/* ── Stats ── */}
            <div className="stat-row" style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))' }}>
                {[
                    { label: 'Comptes', value: stats.total, suffix: 'inscrits', icon: <Users size={15} /> },
                    { label: 'Mode sombre', value: stats.darkMode, suffix: 'utilisateurs', icon: <Activity size={15} /> },
                    { label: 'Favoris', value: stats.avgFavorites, suffix: 'en moyenne', icon: <Heart size={15} /> },
                ].map(s => (
                    <div key={s.label} className="stat-tile">
                        <span className="stat-tile-label">{s.icon}{s.label}</span>
                        <span style={{ display: 'flex', alignItems: 'baseline', gap: '6px' }}>
                            <span className="stat-tile-value">{s.value}</span>
                            <span style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{s.suffix}</span>
                        </span>
                    </div>
                ))}
            </div>

            <div className="segmented" role="group" aria-label="Comptes affichés" style={{ marginBottom: '14px' }}>
                {([['active', `Comptes (${users.length})`], ['deleted', `Supprimés (${deleted.length})`]] as const).map(([id, label]) => (
                    <button key={id} type="button" aria-pressed={view === id} className={`segmented-item${view === id ? ' is-active' : ''}`} onClick={() => setView(id)}>
                        {label}
                    </button>
                ))}
            </div>

            <div className="toolbar">
                <label className="search-field" style={{ flex: 1 }}>
                    <Search size={15} />
                    <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Rechercher par nom ou e-mail" aria-label="Rechercher un utilisateur" />
                </label>
                <div className="toolbar-end">
                    {view === 'active' && <AdminSelect
                        ariaLabel="Trier les utilisateurs"
                        value={sortBy}
                        onChange={value => setSortBy(value as any)}
                        options={[
                            { value: 'date', label: 'Plus récents' },
                            { value: 'name', label: 'Par nom' },
                            { value: 'favorites', label: 'Par favoris' },
                        ]}
                        style={{ flex: '0 0 auto' }}
                        triggerStyle={{ height: '36px', minWidth: '160px', borderRadius: '999px' }}
                    />}
                    <button onClick={fetchUsers} className="row-action" title="Actualiser" aria-label="Actualiser">
                        <RefreshCw size={16} className={loading ? 'spinning' : ''} />
                    </button>
                </div>
            </div>

            {/* ── Content ── */}
            {loading ? (
                <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', padding: '80px', gap: '16px', color: 'var(--text-faint)' }}>
                    <div style={{ width: 40, height: 40, borderRadius: '50%', border: '3px solid var(--border)', borderTopColor: 'var(--primary)', animation: 'spin 0.8s linear infinite' }} />
                    <p style={{ fontWeight: 600, margin: 0 }}>Chargement des utilisateurs...</p>
                </div>
            ) : view === 'deleted' ? (
                <DeletedAccounts accounts={deleted} search={search} error={deletedError} activeEmails={new Set(users.map(user => user.email?.toLowerCase() || ''))} />
            ) : error ? (
                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: '60px', textAlign: 'center', border: '1px dashed var(--border)' }}>
                    <div style={{ width: 64, height: 64, borderRadius: '50%', background: 'var(--warning-soft)', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 20px' }}>
                        <Users size={28} color="var(--warning)" />
                    </div>
                    <h3 style={{ fontSize: '18px', fontWeight: 600, color: 'var(--text-main)', margin: '0 0 8px' }}>Aucun utilisateur trouvé</h3>
                    <p style={{ color: 'var(--text-faint)', fontSize: '14px', maxWidth: '400px', margin: '0 auto' }}>{error}</p>
                </div>
            ) : filtered.length === 0 ? (
                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: '60px', textAlign: 'center', border: '1px dashed var(--border)' }}>
                    <div style={{ width: 64, height: 64, borderRadius: '50%', background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 20px' }}>
                        <Search size={28} color="var(--border-strong)" />
                    </div>
                    <h3 style={{ fontSize: '18px', fontWeight: 600, color: 'var(--text-main)', margin: '0 0 8px' }}>Aucun résultat</h3>
                    <p style={{ color: 'var(--text-faint)', fontSize: '14px' }}>Aucun utilisateur ne correspond à "{search}".</p>
                </div>
            ) : (
                <div className="table-mobile-card" style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', border: '1px solid var(--border)', boxShadow: 'var(--shadow-soft)', overflow: 'hidden' }}>
                    <div className="table-header-hidden" style={{ display: 'grid', gridTemplateColumns: '2fr 2fr 1fr 1fr 1fr 80px 50px', gap: '12px', padding: '14px 24px', background: 'var(--surface-hover)', borderBottom: '1px solid var(--border)' }}>
                        {["Utilisateur", "Email", "Langue", "Favoris", "Inscription", "Mode", ""].map(h => (
                            <span key={h} style={{ fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>{h}</span>
                        ))}
                    </div>

                    {filtered.map((user, idx) => {
                        const [colorA, colorB] = getAvatarColor(user.id);
                        const isLast = idx === filtered.length - 1;
                        return (
                            <div
                                key={user.id}
                                className="table-mobile-row"
                                style={{
                                    display: 'grid',
                                    gridTemplateColumns: '2fr 2fr 1fr 1fr 1fr 80px 50px',
                                    gap: '12px',
                                    padding: '18px 24px',
                                    alignItems: 'center',
                                    borderBottom: isLast ? 'none' : '1px solid var(--surface-hover)',
                                    transition: 'background 0.15s',
                                }}
                                onMouseEnter={e => (e.currentTarget.style.background = '#fafeff')}
                                onMouseLeave={e => (e.currentTarget.style.background = 'transparent')}
                            >
                                <div className="table-cell-label" data-label="Utilisateur" style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                    {user.avatar ? (
                                        <img src={user.avatar} alt={user.name} style={{ width: 40, height: 40, borderRadius: '12px', objectFit: 'cover', flexShrink: 0 }} />
                                    ) : (
                                        <div style={{
                                            width: 40, height: 40, borderRadius: '12px', flexShrink: 0,
                                            background: `linear-gradient(135deg, ${colorA}, ${colorB})`,
                                            display: 'flex', alignItems: 'center', justifyContent: 'center',
                                            fontSize: '14px', fontWeight: 600, color: '#fff',
                                        }}>
                                            {getInitials(user.name, user.email)}
                                        </div>
                                    )}
                                    <div style={{ minWidth: 0 }}>
                                        <p style={{ margin: 0, fontSize: '14px', fontWeight: 600, color: 'var(--text-main)', display: 'flex', alignItems: 'center', gap: '6px' }}>
                                            <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{user.name}</span>
                                            {user.is_banned && <ShieldAlert size={12} color="var(--danger)" />}
                                        </p>
                                        <p style={{ margin: 0, fontSize: '12px', color: 'var(--text-faint)', fontWeight: 500 }}>{user.id.slice(0, 8)}...</p>
                                    </div>
                                </div>

                                <div className="table-cell-label" data-label="Email" style={{ display: 'flex', alignItems: 'center', gap: '8px', minWidth: 0 }}>
                                    <Mail size={13} color="var(--text-faint)" />
                                    <span style={{ fontSize: '13px', fontWeight: 500, color: 'var(--text-secondary)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                                        {user.email || '—'}
                                    </span>
                                    {user.email && (
                                        <button
                                            onClick={() => copyEmail(user.email!)}
                                            style={{ background: 'none', border: 'none', cursor: 'pointer', color: copied === user.email ? 'var(--success)' : 'var(--border-strong)', padding: '2px' }}
                                        >
                                            {copied === user.email ? <Check size={13} /> : <Copy size={13} />}
                                        </button>
                                    )}
                                </div>

                                <div className="table-cell-label" data-label="Langue">
                                    <span style={{ fontSize: '12px', fontWeight: 600, color: 'var(--text-muted)' }}>
                                        {langLabel(user.language)}
                                    </span>
                                </div>

                                <div className="table-cell-label" data-label="Favoris" style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
                                    <Heart size={11} color="var(--primary)" fill="var(--primary)" />
                                    <span style={{ fontSize: '12px', fontWeight: 600, color: 'var(--warning)', background: 'var(--warning-soft)', padding: '2px 8px', borderRadius: '10px' }}>
                                        {user.favorites?.length || 0}
                                    </span>
                                </div>

                                <div className="table-cell-label" data-label="Inscription">
                                    <span style={{ fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>
                                        {user.joined_date ? new Date(user.joined_date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' }) : '—'}
                                    </span>
                                </div>

                                <div className="table-cell-label" data-label="Mode" style={{ display: 'flex', justifyContent: 'center' }}>
                                    <span style={{
                                        fontSize: '12px', fontWeight: 600, padding: '4px 10px', borderRadius: '20px',
                                        background: user.dark_mode ? '#1e1b4b' : 'var(--fill)',
                                        color: user.dark_mode ? '#a5b4fc' : 'var(--text-faint)',
                                    }}>
                                        {user.dark_mode ? '🌙' : '☀️'}
                                    </span>
                                </div>

                                <div className="table-cell-label" data-label="Actions" style={{ display: 'flex', justifyContent: 'center' }}>
                                    <button
                                        onClick={() => {
                                            setSelectedUser(user);
                                            setActiveTab('info');
                                        }}
                                        style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-faint)', padding: '6px' }}
                                    >
                                        <MoreHorizontal size={18} />
                                    </button>
                                </div>
                            </div>
                        );
                    })}

                    <div style={{ padding: '12px 24px', background: 'var(--surface-hover)', borderTop: '1px solid var(--border)' }}>
                        <p style={{ margin: 0, fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>
                            {filtered.length} utilisateur{filtered.length !== 1 ? 's' : ''} affiché{filtered.length !== 1 ? 's' : ''}
                            {search && ` · Recherche : "${search}"`}
                        </p>
                    </div>
                </div>
            )}

            {/* Modal: Creation */}
            {isCreateModalOpen && (
                <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.5)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000, padding: '20px' }}>
                    <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', width: '100%', maxWidth: '450px', padding: '40px', position: 'relative' }}>
                        <button onClick={() => setIsCreateModalOpen(false)} style={{ position: 'absolute', top: '24px', right: '24px', background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-faint)' }}><X size={24} /></button>
                        <h3 style={{ fontSize: '24px', fontWeight: 600, marginBottom: '24px' }}>Nouvel Utilisateur</h3>
                        <form onSubmit={createUser}>
                            <div style={{ marginBottom: '20px' }}>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)', marginBottom: '8px' }}>Nom complet</label>
                                <input required style={{ width: '100%', padding: '14px', borderRadius: '14px', border: '1.5px solid var(--border)', outline: 'none' }} value={formData.name} onChange={e => setFormData({ ...formData, name: e.target.value })} placeholder="Ex: Jean Dupont" />
                            </div>
                            <div style={{ marginBottom: '20px' }}>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)', marginBottom: '8px' }}>Email</label>
                                <input type="email" required style={{ width: '100%', padding: '14px', borderRadius: '14px', border: '1.5px solid var(--border)', outline: 'none' }} value={formData.email} onChange={e => setFormData({ ...formData, email: e.target.value })} placeholder="email@exemple.com" />
                            </div>
                            <div style={{ marginBottom: '32px' }}>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)', marginBottom: '8px' }}>Mot de passe initial</label>
                                <input type="password" required minLength={6} style={{ width: '100%', padding: '14px', borderRadius: '14px', border: '1.5px solid var(--border)', outline: 'none' }} value={formData.password} onChange={e => setFormData({ ...formData, password: e.target.value })} placeholder="Min. 6 caractères" />
                            </div>
                            <button type="submit" disabled={processing} style={{ width: '100%', padding: '16px', background: 'var(--primary)', color: '#fff', border: 'none', borderRadius: '14px', fontWeight: 600, cursor: 'pointer', opacity: processing ? 0.7 : 1 }}>
                                {processing ? 'Création...' : 'Créer le compte'}
                            </button>
                        </form>
                    </div>
                </div>
            )}

            {/* Modal: Details & History */}
            {selectedUser && (
                <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.5)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000, padding: '20px' }}>
                    <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', width: '100%', maxWidth: '700px', height: '85vh', display: 'flex', flexDirection: 'column', position: 'relative', overflow: 'hidden' }}>

                        <div style={{ padding: '32px', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }} className="flex-responsive">
                            <div style={{ display: 'flex', gap: '20px', alignItems: 'center' }}>
                                <div style={{ width: 64, height: 64, borderRadius: '20px', background: `linear-gradient(135deg, ${getAvatarColor(selectedUser.id)[0]}, ${getAvatarColor(selectedUser.id)[1]})`, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '24px', fontWeight: 600, color: '#fff' }}>
                                    {getInitials(selectedUser.name, selectedUser.email)}
                                </div>
                                <div>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                        <h3 style={{ margin: 0, fontSize: '22px', fontWeight: 600 }}>{selectedUser.name}</h3>
                                        {selectedUser.is_banned && <span style={{ background: 'var(--danger-soft)', color: 'var(--danger)', fontSize: '12px', padding: '2px 8px', borderRadius: '10px', fontWeight: 600 }}>Désactivé</span>}
                                    </div>
                                    <p style={{ margin: 0, color: 'var(--text-faint)', fontSize: '14px' }}>{selectedUser.email}</p>
                                </div>
                            </div>
                            <button onClick={() => setSelectedUser(null)} style={{ background: 'var(--fill)', border: 'none', borderRadius: '50%', width: 36, height: 36, display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: 'var(--text-muted)' }}><X size={20} /></button>
                        </div>

                        <div style={{ display: 'flex', padding: '0 32px', borderBottom: '1px solid var(--border)', gap: '24px' }}>
                            {[
                                { id: 'info', label: 'Profil et accès', icon: <Users size={16} /> },
                                { id: 'history', label: 'Historique Connect', icon: <History size={16} /> },
                            ].map(t => (
                                <button
                                    key={t.id}
                                    onClick={() => setActiveTab(t.id as any)}
                                    style={{
                                        display: 'flex', alignItems: 'center', gap: '8px',
                                        padding: '16px 4px', border: 'none', background: 'none',
                                        fontSize: '13px', fontWeight: 600, cursor: 'pointer',
                                        color: activeTab === t.id ? 'var(--primary)' : 'var(--text-faint)',
                                        borderBottom: activeTab === t.id ? '2.5px solid var(--primary)' : '2.5px solid transparent',
                                        transition: 'all 0.2s'
                                    }}
                                >
                                    {t.icon} {t.label}
                                </button>
                            ))}
                        </div>

                        <div style={{ flex: 1, overflowY: 'auto', padding: '32px' }}>
                            {activeTab === 'info' && (
                                <div>
                                    <div className="flex-responsive" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '32px', marginBottom: '40px' }}>
                                        <div>
                                            <h4 style={{ fontSize: '12px', color: 'var(--text-faint)', marginBottom: '16px' }}>Informations de compte</h4>
                                            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                                <div style={{ fontSize: '14px' }}><strong>ID Unique:</strong> <code style={{ background: 'var(--surface-hover)', padding: '2px 6px', borderRadius: '6px' }}>{selectedUser.id}</code></div>
                                                <div style={{ fontSize: '14px', display: 'flex', alignItems: 'center', gap: '8px' }}>
                                                    <strong>Statut du compte:</strong>
                                                    {selectedUser.is_banned ?
                                                        <span style={{ background: 'var(--danger-soft)', color: 'var(--danger)', padding: '2px 8px', borderRadius: '6px', fontSize: '12px', fontWeight: 600, display: 'flex', alignItems: 'center', gap: '4px' }}><ShieldAlert size={14} /> Désactivé</span> :
                                                        <span style={{ background: 'var(--success-soft)', color: 'var(--success)', padding: '2px 8px', borderRadius: '6px', fontSize: '12px', fontWeight: 600, display: 'flex', alignItems: 'center', gap: '4px' }}><ShieldCheck size={14} /> Actif</span>
                                                    }
                                                </div>
                                                <div style={{ fontSize: '14px' }}><strong>Inscrit le:</strong> {new Date(selectedUser.joined_date || '').toLocaleDateString('fr-FR', { dateStyle: 'long' })}</div>
                                                <div style={{ fontSize: '14px' }}><strong>Dernière connexion:</strong> {selectedUser.last_sign_in ? new Date(selectedUser.last_sign_in).toLocaleString('fr-FR') : 'Jamais'}</div>
                                                <div style={{ fontSize: '14px' }}><strong>Langue:</strong> {langLabel(selectedUser.language)}</div>
                                            </div>
                                        </div>
                                        <div>
                                            <h4 style={{ fontSize: '12px', color: 'var(--text-faint)', marginBottom: '16px' }}>Activité Application</h4>
                                            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                                <div style={{ fontSize: '14px' }}><strong>Favoris:</strong> {selectedUser.favorites?.length || 0} recettes</div>
                                                <div style={{ fontSize: '14px' }}><strong>Liste courses:</strong> {selectedUser.shopping_list?.length || 0} articles</div>
                                                <div style={{ fontSize: '14px' }}><strong>Mode App:</strong> {selectedUser.dark_mode ? '🌙 Sombre' : '☀️ Clair'}</div>
                                            </div>
                                        </div>
                                    </div>

                                    <h4 style={{ fontSize: '12px', color: 'var(--text-faint)', marginBottom: '16px' }}>Actions</h4>
                                    <div className="grid-2-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
                                        <button
                                            onClick={() => {
                                                setFormData({ ...formData, name: selectedUser.name || '' });
                                                setIsEditModalOpen(true);
                                            }}
                                            style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '10px', padding: '14px', borderRadius: '16px', border: '1.5px solid var(--border)', background: 'var(--surface)', fontSize: '13px', fontWeight: 600, cursor: 'pointer' }}
                                        >
                                            <Edit2 size={16} /> Modifier Nom
                                        </button>
                                        <button
                                            onClick={() => toggleBan(selectedUser)}
                                            style={{
                                                display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '10px',
                                                padding: '14px', borderRadius: '16px', border: '1.5px solid transparent',
                                                background: selectedUser.is_banned ? 'var(--success-soft)' : 'var(--primary-soft)',
                                                color: selectedUser.is_banned ? 'var(--success)' : 'var(--danger)',
                                                fontSize: '13px', fontWeight: 600, cursor: 'pointer'
                                            }}
                                        >
                                            {selectedUser.is_banned ? <ShieldCheck size={16} /> : <ShieldAlert size={16} />}
                                            {selectedUser.is_banned ? 'Réactiver' : 'Désactiver'}
                                        </button>
                                        <button
                                            onClick={() => deleteUser(selectedUser.id)}
                                            style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '10px', padding: '14px', borderRadius: '16px', background: 'var(--surface-hover)', color: 'var(--danger)', border: 'none', fontSize: '12px', fontWeight: 600, cursor: 'pointer', marginTop: '10px', width: '100%', gridColumn: '1 / -1' }}
                                        >
                                            <Trash2 size={16} /> Supprimer définitivement
                                        </button>
                                    </div>
                                </div>
                            )}

                            {activeTab === 'history' && (
                                <div style={{ textAlign: 'center', padding: '40px 0' }}>
                                    <div style={{ width: 48, height: 48, background: 'var(--fill)', borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 16px', color: 'var(--text-faint)' }}>
                                        <Activity size={24} />
                                    </div>
                                    <h4 style={{ margin: 0, fontSize: '16px', fontWeight: 600 }}>Historique de connexion</h4>
                                    <p style={{ color: 'var(--text-faint)', fontSize: '13px', marginTop: '4px' }}>Supabase gère l'historique de manière sécurisée mais limitée sur le client.</p>
                                    <div style={{ marginTop: '24px', background: 'var(--surface-hover)', borderRadius: '16px', padding: '20px', textAlign: 'left' }}>
                                        <div style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0', borderBottom: '1px solid var(--border)' }}>
                                            <span style={{ fontSize: '13px', color: 'var(--text-muted)' }}>Sessions actives</span>
                                            <span style={{ fontSize: '13px', fontWeight: 600, color: 'var(--success)' }}>1 session active</span>
                                        </div>
                                    </div>
                                </div>
                            )}

                        </div>
                    </div>
                </div>
            )}

            {/* Modal: Edit Name */}
            {isEditModalOpen && (
                <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.5)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1100, padding: '20px' }}>
                    <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', width: '100%', maxWidth: '400px', padding: '40px' }}>
                        <h3 style={{ fontSize: '20px', fontWeight: 600, marginBottom: '24px' }}>Modifier Nom</h3>
                        <form onSubmit={updateProfile}>
                            <div style={{ marginBottom: '24px' }}>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)', marginBottom: '8px' }}>Nom Affiché</label>
                                <input required style={{ width: '100%', padding: '14px', borderRadius: '14px', border: '1.5px solid var(--border)', outline: 'none' }} value={formData.name} onChange={e => setFormData({ ...formData, name: e.target.value })} />
                            </div>
                            <div style={{ display: 'flex', gap: '12px' }}>
                                <button type="button" onClick={() => setIsEditModalOpen(false)} style={{ flex: 1, padding: '14px', borderRadius: '14px', border: 'none', background: 'var(--fill)', fontWeight: 600, cursor: 'pointer' }}>Annuler</button>
                                <button type="submit" disabled={processing} style={{ flex: 1, padding: '14px', borderRadius: '14px', border: 'none', background: 'var(--primary)', color: '#fff', fontWeight: 600, cursor: 'pointer' }}>Enregistrer</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}
