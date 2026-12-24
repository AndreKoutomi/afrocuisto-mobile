/**
 * ============================================================================
 * EXPLICATION DU FICHIER POUR LES DÉBUTANTS
 * ============================================================================
 * Rôle principal : Permet de consulter et lire les commentaires et notes laissées par les utilisateurs sur les différentes recettes.
 * 
 * Conseils de lecture :
 * - Cherchez les mots-clés "function" ou "const" pour voir les actions définies.
 * - Le mot "return" suivi de balises HTML (ex: <div>) indique un élément visuel (Composant React).
 * - "import" en haut signifie qu'on utilise des outils d'autres fichiers pour s'aider.
 * ============================================================================
 */

import { useEffect, useState, useMemo } from 'react';
import { confirmAction, notify } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import { AdminSelect } from '../components/AdminSelect';
import {
    Star, MessageSquare, Trash2, Calendar, Utensils,
    RefreshCw, TrendingUp, Search,
    Award, AlertCircle
} from '../components/SolarIcons';

interface Review {
    id: string;
    recipe_id: string;
    recipe_name: string;
    user_id: string;
    user_name: string;
    rating: number;
    comment: string;
    created_at: string;
}

const RATING_COLORS: Record<number, { bg: string; border: string; text: string; label: string }> = {
    5: { bg: 'var(--success-soft)', border: '#86efac', text: 'var(--success)', label: 'Excellent' },
    4: { bg: 'var(--info-soft)', border: '#7dd3fc', text: 'var(--info)', label: 'Très bien' },
    3: { bg: 'var(--warning-soft)', border: '#fcd34d', text: 'var(--warning)', label: 'Correct' },
    2: { bg: 'var(--warning-soft)', border: '#fdba74', text: 'var(--warning)', label: 'Décevant' },
    1: { bg: 'var(--danger-soft)', border: '#fca5a5', text: 'var(--danger)', label: 'Mauvais' },
};

function getInitials(name: string) {
    return name?.trim()?.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase() || '??';
}

function getAvatarGradient(name: string) {
    // Flat, quiet tones: avatars should not compete with the content.
    const tones = ['#7a6f66', '#5f6b66', '#7c5f55', '#66615b', '#6b0103'];
    return tones[(name?.charCodeAt(0) || 0) % tones.length];
}

export function Feedback() {
    const [reviews, setReviews] = useState<Review[]>([]);
    const [loading, setLoading] = useState(true);
    const [deleting, setDeleting] = useState<string | null>(null);
    const [search, setSearch] = useState('');
    const [filterRating, setFilterRating] = useState<number | 'all'>('all');
    const [sortBy, setSortBy] = useState<'date' | 'rating_desc' | 'rating_asc'>('date');

    useEffect(() => { fetchReviews(); }, []);

    async function fetchReviews() {
        setLoading(true);
        try {
            const { data, error } = await supabaseAdmin
                .from('reviews')
                .select('*')
                .order('created_at', { ascending: false });
            if (error && error.code !== '42P01') throw error;
            setReviews(data || []);
        } catch (err) {
            console.error('Erreur retours:', err);
        } finally {
            setLoading(false);
        }
    }

    async function deleteReview(id: string) {
        if (!await confirmAction({ title: 'Supprimer cet avis ?', message: 'Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) return;
        setDeleting(id);
        try {
            const { error } = await supabaseAdmin.from('reviews').delete().eq('id', id);
            if (error) throw error;
            setReviews(prev => prev.filter(r => r.id !== id));
        } catch {
            notify('L’avis n’a pas pu être supprimé.', 'error');
        } finally {
            setDeleting(null);
        }
    }

    // ── Stats ─────────────────────────────────────────────────────────────────
    const stats = useMemo(() => {
        const total = reviews.length;
        const avg = total > 0
            ? (reviews.reduce((s, r) => s + r.rating, 0) / total)
            : 0;
        const dist = [5, 4, 3, 2, 1].map(n => ({
            rating: n,
            count: reviews.filter(r => r.rating === n).length,
            pct: total > 0 ? Math.round((reviews.filter(r => r.rating === n).length / total) * 100) : 0,
        }));
        const topRecipe = reviews.length > 0
            ? Object.entries(
                reviews.reduce((acc, r) => {
                    acc[r.recipe_name] = (acc[r.recipe_name] || 0) + 1;
                    return acc;
                }, {} as Record<string, number>)
            ).sort((a, b) => b[1] - a[1])[0]
            : null;
        return { total, avg, dist, topRecipe };
    }, [reviews]);

    // ── Filtered + Sorted ─────────────────────────────────────────────────────
    const filtered = useMemo(() => {
        let list = [...reviews];
        if (filterRating !== 'all') list = list.filter(r => r.rating === filterRating);
        if (search.trim()) {
            const q = search.toLowerCase();
            list = list.filter(r =>
                r.user_name?.toLowerCase().includes(q) ||
                r.recipe_name?.toLowerCase().includes(q) ||
                r.comment?.toLowerCase().includes(q)
            );
        }
        if (sortBy === 'rating_desc') list.sort((a, b) => b.rating - a.rating);
        else if (sortBy === 'rating_asc') list.sort((a, b) => a.rating - b.rating);
        // else: already sorted by date from supabase
        return list;
    }, [reviews, filterRating, search, sortBy]);

    // ── Loading ───────────────────────────────────────────────────────────────
    if (loading) return (
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', minHeight: '60vh', gap: 16 }}>
            <div style={{ width: 48, height: 48, borderRadius: '50%', border: '3px solid var(--fill)', borderTopColor: 'var(--primary)', animation: 'spin 0.8s linear infinite' }} />
            <p style={{ color: 'var(--text-faint)', fontWeight: 600, fontSize: 14 }}>Chargement des retours clients...</p>
        </div>
    );

    return (
        <div style={{ width: '100%', boxSizing: 'border-box', paddingBottom: 60 }}>

            {/* ══ HERO STATS ══════════════════════════════════════════════════ */}
            <div className="stat-row">

                <div className="stat-tile">
                    <span className="stat-tile-label"><Star size={15} />Note moyenne</span>
                    <span style={{ display: 'flex', alignItems: 'baseline', gap: 6 }}>
                        <span className="stat-tile-value">{stats.avg > 0 ? stats.avg.toFixed(1).replace('.', ',') : '—'}</span>
                        {stats.avg > 0 && <span style={{ fontSize: 14, color: 'var(--text-muted)' }}>sur 5</span>}
                    </span>
                </div>

                <div className="stat-tile">
                    <span className="stat-tile-label"><MessageSquare size={15} />Avis reçus</span>
                    <span className="stat-tile-value">{stats.total}</span>
                    <span style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                        {stats.total === 0 ? 'Aucun avis' : `${reviews.filter(r => r.comment).length} avec commentaire`}
                    </span>
                </div>

                <div className="stat-tile">
                    <span className="stat-tile-label"><Award size={15} />Plat le plus noté</span>
                    {stats.topRecipe ? (
                        <>
                            <span style={{ fontSize: 19, fontWeight: 600, letterSpacing: '-0.02em', color: 'var(--text-main)', lineHeight: 1.25 }}>{stats.topRecipe[0]}</span>
                            <span style={{ fontSize: 13, color: 'var(--text-muted)' }}>{stats.topRecipe[1]} avis</span>
                        </>
                    ) : (
                        <span className="stat-tile-value">—</span>
                    )}
                </div>

                <div className="stat-tile">
                    <span className="stat-tile-label"><TrendingUp size={15} />Répartition</span>
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 5, marginTop: 2 }}>
                        {stats.dist.map(({ rating, count, pct }) => (
                            <div key={rating} style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                                <span style={{ fontSize: 12, color: 'var(--text-muted)', width: 8, textAlign: 'right', flexShrink: 0 }}>{rating}</span>
                                <div style={{ flex: 1, height: 4, borderRadius: 99, background: 'var(--fill)', overflow: 'hidden' }}>
                                    <div style={{ height: '100%', width: `${pct}%`, borderRadius: 99, background: rating >= 4 ? 'var(--primary)' : 'var(--text-faint)', transition: 'width 0.6s var(--ease)' }} />
                                </div>
                                <span style={{ fontSize: 12, color: 'var(--text-secondary)', width: 20, textAlign: 'right', flexShrink: 0, fontVariantNumeric: 'tabular-nums' }}>{count}</span>
                            </div>
                        ))}
                    </div>
                </div>
            </div>

            <div className="toolbar">
                <label className="search-field" style={{ flex: 1 }}>
                    <Search size={15} />
                    <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Rechercher un utilisateur, un plat ou un commentaire" aria-label="Rechercher un avis" />
                </label>
                <div className="toolbar-end">
                    <div className="segmented" role="tablist" aria-label="Filtrer par note">
                        {(['all', 5, 4, 3, 2, 1] as const).map(r => (
                            <button
                                key={r}
                                type="button"
                                role="tab"
                                aria-selected={filterRating === r}
                                onClick={() => setFilterRating(r)}
                                className={`segmented-item ${filterRating === r ? 'is-active' : ''}`}
                                style={{ padding: '0 11px' }}
                            >
                                {r === 'all' ? 'Toutes' : `${r} ★`}
                            </button>
                        ))}
                    </div>
                    <AdminSelect
                        ariaLabel="Trier les avis"
                        value={sortBy}
                        onChange={value => setSortBy(value as 'date' | 'rating_desc' | 'rating_asc')}
                        options={[
                            { value: 'date', label: 'Plus récents' },
                            { value: 'rating_desc', label: 'Meilleures notes' },
                            { value: 'rating_asc', label: 'Notes basses' },
                        ]}
                        style={{ flex: '0 0 auto' }}
                        triggerStyle={{ height: '36px', minWidth: '170px', borderRadius: '999px' }}
                    />
                    <button onClick={fetchReviews} className="row-action" title="Actualiser" aria-label="Actualiser">
                        <RefreshCw size={16} />
                    </button>
                </div>
            </div>

            {/* ══ REVIEWS ═════════════════════════════════════════════════════ */}
            {filtered.length === 0 ? (
                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: 80, textAlign: 'center', border: '1px dashed var(--border)' }}>
                    <div style={{ width: 72, height: 72, borderRadius: '50%', background: 'var(--surface-hover)', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 20px' }}>
                        {reviews.length === 0
                            ? <MessageSquare size={32} color="var(--border-strong)" />
                            : <AlertCircle size={32} color="var(--border-strong)" />
                        }
                    </div>
                    <h3 style={{ fontSize: 20, fontWeight: 600, color: 'var(--text-main)', margin: '0 0 10px' }}>
                        {reviews.length === 0 ? 'Aucun retour pour le moment' : 'Aucun résultat'}
                    </h3>
                    <p style={{ color: 'var(--text-faint)', fontSize: 14, maxWidth: 380, margin: '0 auto' }}>
                        {reviews.length === 0
                            ? 'Les avis laissés par les utilisateurs depuis l\'application mobile apparaîtront ici.'
                            : `Aucun avis ne correspond à vos filtres actuels.`
                        }
                    </p>
                </div>
            ) : (
                <>
                    <p style={{ fontSize: 13, color: 'var(--text-muted)', marginBottom: 14 }}>
                        {filtered.length} avis affiché{filtered.length > 1 ? 's' : ''}
                        {filterRating !== 'all' && ` · Note : ${filterRating}★`}
                        {search && ` · "${search}"`}
                    </p>
                    <div className="grid-responsive-3" style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 16 }}>
                        {filtered.map(review => {
                            const rc = RATING_COLORS[review.rating] || RATING_COLORS[3];
                            const isDeleting = deleting === review.id;
                            return (
                                <div
                                    key={review.id}
                                    style={{
                                        background: 'var(--surface)', borderRadius: 'var(--radius-lg)',
                                        border: '1px solid var(--border)',
                                        boxShadow: 'var(--shadow-soft)',
                                        display: 'flex', flexDirection: 'column',
                                        overflow: 'hidden',
                                    }}
                                >

                                    <div style={{ padding: '20px 22px 22px', flex: 1, display: 'flex', flexDirection: 'column' }}>

                                        {/* Header: stars + delete */}
                                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 18 }}>
                                            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                                                <div style={{ display: 'flex', gap: 3 }}>
                                                    {[1, 2, 3, 4, 5].map(i => (
                                                        <Star
                                                            key={i} size={16}
                                                            fill={i <= review.rating ? 'var(--text-main)' : 'none'}
                                                            color={i <= review.rating ? 'var(--text-main)' : 'var(--border-strong)'}
                                                            strokeWidth={1.5}
                                                        />
                                                    ))}
                                                </div>
                                                <span style={{ fontSize: 13, color: 'var(--text-muted)' }}>{rc.label}</span>
                                            </div>
                                            <button
                                                onClick={() => deleteReview(review.id)}
                                                disabled={isDeleting}
                                                className="row-action is-danger"
                                                title="Supprimer l’avis"
                                                aria-label="Supprimer l’avis"
                                            >
                                                <Trash2 size={16} />
                                            </button>
                                        </div>

                                        {/* Comment */}
                                        <div style={{ flex: 1, marginBottom: 20 }}>
                                                                                        <p style={{ margin: 0, fontSize: 15, fontWeight: 400, color: review.comment ? 'var(--text-main)' : 'var(--border-strong)', lineHeight: 1.65, fontStyle: review.comment ? 'normal' : 'italic' }}>
                                                {review.comment || 'Aucun commentaire laissé'}
                                            </p>
                                        </div>

                                        {/* Footer */}
                                        <div style={{ borderTop: '1px solid var(--border)', paddingTop: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
                                            {/* Recipe */}
                                            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                                                <div style={{ width: 30, height: 30, borderRadius: 10, background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                                                    <Utensils size={14} color="var(--text-muted)" />
                                                </div>
                                                <div>
                                                    <p style={{ margin: 0, fontSize: 12, fontWeight: 600, color: 'var(--text-faint)' }}>Plat évalué</p>
                                                    <p style={{ margin: 0, fontSize: 13, fontWeight: 600, color: 'var(--text-main)', lineHeight: 1.2 }}>{review.recipe_name}</p>
                                                </div>
                                            </div>

                                            {/* User + Date */}
                                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                                                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                                                    <div style={{
                                                        width: 28, height: 28, borderRadius: '50%', flexShrink: 0,
                                                        background: getAvatarGradient(review.user_name),
                                                        display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                        fontSize: 12, fontWeight: 600, color: '#fff',
                                                    }}>
                                                        {getInitials(review.user_name)}
                                                    </div>
                                                    <span style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-secondary)' }}>{review.user_name}</span>
                                                </div>
                                                <div style={{ display: 'flex', alignItems: 'center', gap: 5, color: 'var(--text-faint)' }}>
                                                    <Calendar size={11} />
                                                    <span style={{ fontSize: 11, fontWeight: 600 }}>
                                                        {new Date(review.created_at).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: '2-digit' })}
                                                    </span>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                </>
            )
            }
        </div >
    );
}
