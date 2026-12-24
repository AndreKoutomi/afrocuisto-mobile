/**
 * ============================================================================
 * GESTION DE LA COMMUNAUTÉ - KOKOT ADMIN
 * ============================================================================
 */

import { useEffect, useState, useCallback } from 'react';
import { confirmAction, notify } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import {
    MessageSquare, Heart, Eye, Trash2, ShieldAlert,
    Search, RefreshCw, User, TrendingUp, Image, Calendar
} from '../components/SolarIcons';

interface CommunityPost {
    id: string;
    author_id: string | null;
    author_name: string;
    author_avatar?: string | null;
    author_role?: string | null;
    author_country?: string | null;
    content: string;
    image_url?: string | null;
    recipe_id?: string | null;
    recipe_name?: string | null;
    region?: string | null;
    type: string;
    likes_count: number;
    comments_count: number;
    shares_count: number;
    created_at: string;
    author_email?: string;
}

interface PostComment {
    id: string;
    post_id: string;
    author_id: string | null;
    author_name: string;
    content: string;
    created_at: string;
}

interface PostReport {
    id: string;
    post_id: string;
    reporter_id: string | null;
    reason: string;
    status: 'pending' | 'reviewed' | 'dismissed';
    created_at: string;
}

export function Community() {
    const [posts, setPosts] = useState<CommunityPost[]>([]);
    const [comments, setComments] = useState<PostComment[]>([]);
    const [reports, setReports] = useState<PostReport[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [search, setSearch] = useState('');
    const [activeTab, setActiveTab] = useState<'posts' | 'comments' | 'moderation'>('posts');
    const [stats, setStats] = useState({ totalPosts: 0, totalLikes: 0, totalComments: 0, totalShares: 0 });

    const fetchData = useCallback(async () => {
        setLoading(true);
        setError(null);
        try {
            if (activeTab === 'posts' || activeTab === 'moderation') {
                const { data: postsData, error: postsErr } = await supabaseAdmin
                    .from('community_posts')
                    .select('*')
                    .order('created_at', { ascending: false });

                if (postsErr) throw postsErr;

                const authorIds = [...new Set((postsData || []).map((p: any) => p.author_id).filter(Boolean))];
                const profilesMap: Record<string, { display_name: string; avatar_url?: string; email?: string }> = {};

                if (authorIds.length > 0) {
                    const { data: profiles } = await supabaseAdmin
                        .from('profiles')
                        .select('id, display_name, avatar_url, email')
                        .in('id', authorIds);
                    if (profiles) {
                        profiles.forEach((p: any) => {
                            profilesMap[p.id] = { display_name: p.display_name, avatar_url: p.avatar_url, email: p.email };
                        });
                    }
                }

                const enrichedPosts: CommunityPost[] = (postsData || []).map((p: any) => ({
                    ...p,
                    author_name: p.author_name || (p.author_id ? profilesMap[p.author_id]?.display_name : undefined) || 'Gourmet Afro',
                    author_avatar: p.author_avatar || (p.author_id ? profilesMap[p.author_id]?.avatar_url : undefined),
                    author_email: p.author_id ? profilesMap[p.author_id]?.email : undefined,
                }));

                setPosts(enrichedPosts);

                const s = enrichedPosts.reduce((acc, p) => ({
                    totalPosts: acc.totalPosts + 1,
                    totalLikes: acc.totalLikes + (p.likes_count || 0),
                    totalComments: acc.totalComments + (p.comments_count || 0),
                    totalShares: acc.totalShares + (p.shares_count || 0),
                }), { totalPosts: 0, totalLikes: 0, totalComments: 0, totalShares: 0 });
                setStats(s);

                if (activeTab === 'moderation') {
                    const { data: reportsData } = await supabaseAdmin
                        .from('post_reports')
                        .select('*')
                        .order('created_at', { ascending: false });
                    setReports(reportsData || []);
                }
            } else if (activeTab === 'comments') {
                const { data: commentsData, error: commentsErr } = await supabaseAdmin
                    .from('post_comments')
                    .select('*')
                    .order('created_at', { ascending: false });

                if (commentsErr) throw commentsErr;

                const enrichedComments: PostComment[] = (commentsData || []).map((c: any) => ({
                    ...c,
                    author_name: c.author_name || 'Gourmet Afro',
                }));
                setComments(enrichedComments);
            }
        } catch (err: any) {
            console.error('Erreur communauté:', err);
            setError(err.message || 'Erreur lors du chargement des données.');
        } finally {
            setLoading(false);
        }
    }, [activeTab]);

    useEffect(() => {
        fetchData();
    }, [fetchData]);

    const deletePost = async (id: string) => {
        if (!await confirmAction({ title: 'Supprimer cette publication ?', message: 'Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) return;
        const { error } = await supabaseAdmin.from('community_posts').delete().eq('id', id);
        if (error) { notify('Suppression impossible : ' + error.message, 'error'); return; }
        setPosts(prev => prev.filter(p => p.id !== id));
        setStats(prev => ({ ...prev, totalPosts: prev.totalPosts - 1 }));
    };

    const deleteComment = async (id: string) => {
        if (!await confirmAction({ title: 'Supprimer ce commentaire ?', message: 'Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) return;
        const { error } = await supabaseAdmin.from('post_comments').delete().eq('id', id);
        if (error) { notify('Suppression impossible : ' + error.message, 'error'); return; }
        setComments(prev => prev.filter(c => c.id !== id));
    };

    const filteredPosts = posts.filter(p =>
        !search ||
        p.content?.toLowerCase().includes(search.toLowerCase()) ||
        p.recipe_name?.toLowerCase().includes(search.toLowerCase()) ||
        p.author_name?.toLowerCase().includes(search.toLowerCase())
    );

    const filteredComments = comments.filter(c =>
        !search || c.content?.toLowerCase().includes(search.toLowerCase()) || c.author_name?.toLowerCase().includes(search.toLowerCase())
    );

    return (
        <div style={{ width: '100%',  }}>
            <div className="stat-row">
                <StatCard label="Publications" value={stats.totalPosts} icon={<MessageSquare size={15} />} />
                <StatCard label="J’aime" value={stats.totalLikes} icon={<Heart size={15} />} />
                <StatCard label="Commentaires" value={stats.totalComments} icon={<TrendingUp size={15} />} />
                <StatCard label="Partages" value={stats.totalShares} icon={<Eye size={15} />} />
            </div>

            <div className="toolbar">
                <div className="segmented" role="tablist">
                    <TabButton active={activeTab === 'posts'} onClick={() => setActiveTab('posts')} label="Publications" />
                    <TabButton active={activeTab === 'comments'} onClick={() => setActiveTab('comments')} label="Commentaires" />
                    <TabButton active={activeTab === 'moderation'} onClick={() => setActiveTab('moderation')} label="Modération" />
                </div>
                <div className="toolbar-end">
                    <label className="search-field">
                        <Search size={15} />
                        <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Rechercher" aria-label="Rechercher" />
                    </label>
                    <button onClick={fetchData} className="row-action" title="Actualiser" aria-label="Actualiser">
                        <RefreshCw size={16} className={loading ? 'spinning' : ''} />
                    </button>
                </div>
            </div>

            {/* ── Message d'erreur ── */}
            {error && (
                <div style={{ background: 'var(--danger-soft)', border: '1px solid #fca5a5', borderRadius: '16px', padding: '16px 20px', marginBottom: '24px', color: 'var(--danger)', fontSize: '14px', fontWeight: 600 }}>
                    ⚠️ {error}
                </div>
            )}

            {/* ── Contenu ── */}
            {loading ? (
                <div style={{ padding: '100px', textAlign: 'center', color: 'var(--text-faint)' }}>
                    <RefreshCw className="animate-spin" size={40} style={{ marginBottom: '16px' }} />
                    <p>Chargement des données...</p>
                </div>
            ) : (
                <div>
                    {/* POSTS */}
                    {(activeTab === 'posts') && (
                        <>
                            {filteredPosts.length === 0 ? (
                                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: '80px 40px', textAlign: 'center', border: '1px solid var(--border)' }}>
                                    <MessageSquare size={48} color="var(--border)" style={{ marginBottom: '16px' }} />
                                    <h3 style={{ fontSize: '18px', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '8px' }}>Aucun post trouvé</h3>
                                    <p style={{ color: 'var(--text-faint)', fontSize: '14px' }}>
                                        {search ? 'Aucun résultat pour votre recherche.' : 'Aucun post publié pour le moment.'}
                                    </p>
                                </div>
                            ) : (
                                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(360px, 1fr))', gap: '20px' }}>
                                    {filteredPosts.map(post => (
                                        <PostCard key={post.id} post={post} onDelete={deletePost} />
                                    ))}
                                </div>
                            )}
                        </>
                    )}

                    {/* COMMENTS */}
                    {activeTab === 'comments' && (
                        <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', border: '1px solid var(--border)', overflow: 'hidden' }}>
                            {filteredComments.length === 0 ? (
                                <div style={{ padding: '80px', textAlign: 'center', color: 'var(--text-faint)' }}>
                                    <MessageSquare size={48} color="var(--border)" style={{ marginBottom: '16px' }} />
                                    <p>Aucun commentaire trouvé.</p>
                                </div>
                            ) : (
                                <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                                    <thead style={{ background: 'var(--surface-hover)' }}>
                                        <tr>
                                            {['Auteur', 'Commentaire', 'Date', 'Actions'].map(h => (
                                                <th key={h} style={{ textAlign: h === 'Actions' ? 'right' : 'left', padding: '14px 20px', fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>{h}</th>
                                            ))}
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {filteredComments.map(comment => (
                                            <tr key={comment.id} style={{ borderTop: '1px solid var(--surface-hover)' }}>
                                                <td style={{ padding: '14px 20px' }}>
                                                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                                        <div style={{ width: 30, height: 30, borderRadius: '50%', background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                                            <User size={14} color="var(--text-faint)" />
                                                        </div>
                                                        <span style={{ fontSize: '13px', fontWeight: 600 }}>{comment.author_name}</span>
                                                    </div>
                                                </td>
                                                <td style={{ padding: '14px 20px', fontSize: '13px', color: 'var(--text-secondary)', maxWidth: '400px' }}>{comment.content}</td>
                                                <td style={{ padding: '14px 20px', fontSize: '12px', color: 'var(--text-faint)', whiteSpace: 'nowrap' }}>{new Date(comment.created_at).toLocaleString('fr-FR')}</td>
                                                <td style={{ padding: '14px 20px', textAlign: 'right' }}>
                                                    <button onClick={() => deleteComment(comment.id)} style={{ padding: '6px', borderRadius: '8px', border: 'none', background: 'var(--danger-soft)', color: 'var(--danger)', cursor: 'pointer' }}>
                                                        <Trash2 size={15} />
                                                    </button>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            )}
                        </div>
                    )}

                    {/* MODERATION */}
                    {activeTab === 'moderation' && (
                        <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: '60px 40px', border: '1px solid var(--border)', textAlign: 'center' }}>
                            <ShieldAlert size={48} color="var(--primary)" style={{ marginBottom: '20px' }} />
                            <h3 style={{ fontSize: '20px', fontWeight: 600, marginBottom: '8px' }}>Modération</h3>
                            <p style={{ color: 'var(--text-faint)', fontSize: '14px', maxWidth: '500px', margin: '0 auto 24px' }}>
                                Cet espace permet de surveiller les posts signalés et de gérer les bannissements temporaires de la communauté.
                            </p>
                            <div style={{ display: 'flex', justifyContent: 'center', gap: '12px', flexWrap: 'wrap' }}>
                                <div style={{ background: 'var(--surface-hover)', padding: '24px', borderRadius: '20px', minWidth: '200px' }}>
                                    <h4 style={{ margin: '0 0 8px', fontSize: '28px', fontWeight: 600, color: 'var(--primary)' }}>{reports.filter(r => r.status === 'pending').length}</h4>
                                    <p style={{ margin: 0, fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>Signalements en attente</p>
                                </div>
                                <div style={{ background: 'var(--surface-hover)', padding: '24px', borderRadius: '20px', minWidth: '200px' }}>
                                    <h4 style={{ margin: '0 0 8px', fontSize: '28px', fontWeight: 600, color: 'var(--info)' }}>{posts.length}</h4>
                                    <p style={{ margin: 0, fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>Posts Total</p>
                                </div>
                            </div>
                        </div>
                    )}
                </div>
            )}
        </div>
    );
}

function PostCard({ post, onDelete }: { post: CommunityPost; onDelete: (id: string) => void }) {
    return (
        <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', border: '1px solid var(--border)', overflow: 'hidden', boxShadow: 'var(--shadow-soft)', display: 'flex', flexDirection: 'column' }}>
            {post.image_url ? (
                <div style={{ aspectRatio: '4 / 3', overflow: 'hidden', position: 'relative', background: 'var(--fill)' }}>
                    <img src={post.image_url} style={{ width: '100%', height: '100%', objectFit: 'cover' }} alt="" />
                </div>
            ) : (
                <div style={{ height: '64px', background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                    <Image size={22} color="var(--text-faint)" />
                </div>
            )}
            <div style={{ padding: '18px', flex: 1, display: 'flex', flexDirection: 'column' }}>
                {/* Auteur */}
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '12px' }}>
                    <div style={{ width: 34, height: 34, borderRadius: '50%', overflow: 'hidden', background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                        {post.author_avatar
                            ? <img src={post.author_avatar} style={{ width: '100%', height: '100%', objectFit: 'cover' }} alt="" />
                            : <User size={16} color="var(--text-faint)" />
                        }
                    </div>
                    <div style={{ flex: 1, minWidth: 0 }}>
                        <p style={{ margin: 0, fontSize: '13px', fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{post.author_name}</p>
                        {post.author_email && <p style={{ margin: 0, fontSize: '12px', color: 'var(--text-faint)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{post.author_email}</p>}
                    </div>
                    <button onClick={() => onDelete(post.id)} className="row-action is-danger" title="Supprimer la publication" aria-label="Supprimer la publication">
                        <Trash2 size={16} />
                    </button>
                </div>
                {/* Contenu */}
                {post.recipe_name && <h4 style={{ margin: '0 0 6px', fontSize: '15px', fontWeight: 600, lineHeight: 1.3 }}>{post.recipe_name}</h4>}
                <p style={{ margin: '0 0 14px', fontSize: '13px', color: 'var(--text-muted)', lineHeight: 1.5, flex: 1, overflow: 'hidden', display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical' as any }}>
                    {post.content || <span style={{ color: 'var(--border-strong)', fontStyle: 'italic' }}>Aucun texte</span>}
                </p>
                {/* Stats */}
                <div style={{ display: 'flex', gap: '14px', borderTop: '1px solid var(--border)', paddingTop: '12px', flexWrap: 'wrap' }}>
                    <span style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '12px', color: 'var(--text-muted)' }}>
                        <Heart size={14} /> {post.likes_count || 0}
                    </span>
                    <span style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '12px', color: 'var(--text-muted)' }}>
                        <MessageSquare size={14} /> {post.comments_count || 0}
                    </span>
                    <span style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '12px', color: 'var(--text-muted)' }}>
                        <Eye size={14} /> {post.shares_count || 0}
                    </span>
                    <span style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '12px', color: 'var(--text-faint)', marginLeft: 'auto' }}>
                        <Calendar size={11} /> {new Date(post.created_at).toLocaleDateString('fr-FR')}
                    </span>
                </div>
            </div>
        </div>
    );
}

function StatCard({ label, value, icon }: { label: string; value: number; icon: React.ReactNode }) {
    return (
        <div className="stat-tile">
            <span className="stat-tile-label">{icon}{label}</span>
            <span className="stat-tile-value">{value.toLocaleString('fr-FR')}</span>
        </div>
    );
}

function TabButton({ active, label, onClick }: { active: boolean; label: string; onClick: () => void }) {
    return (
        <button type="button" role="tab" aria-selected={active} onClick={onClick} className={`segmented-item ${active ? 'is-active' : ''}`}>
            {label}
        </button>
    );
}
