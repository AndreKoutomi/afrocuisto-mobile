import { useEffect, useState } from 'react';
import { notify } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import {
    RefreshCw, Utensils, Calendar, ChevronRight,
    User, Mail, MapPin, Clock, ArrowLeft,
    CheckCircle2, XCircle, Search
} from '../components/SolarIcons';

interface DishSuggestion {
    id: string;
    user_id?: string | null;
    dish_name: string;
    name?: string;
    ingredients?: string;
    description: string;
    region?: string;
    category?: string;
    cooking_time?: string;
    submitter_name?: string;
    submitter_email?: string;
    image?: string;
    status: 'pending' | 'approved' | 'rejected';
    created_at: string;
}

function parseSuggestionDescription(description: string) {
    if (!description) return { mainDescription: '', extras: [] };
    const [mainDescription, extraBlock] = description.split('\n\n---\nInformations complémentaires\n');
    const extras = (extraBlock || '')
        .split('\n')
        .map(line => line.trim())
        .filter(Boolean);

    return {
        mainDescription: mainDescription?.trim() || '',
        extras,
    };
}

export function Contributions() {
    const [suggestions, setSuggestions] = useState<DishSuggestion[]>([]);
    const [loading, setLoading] = useState(true);
    const [selectedId, setSelectedId] = useState<string | null>(null);
    const [search, setSearch] = useState('');
    const [filterStatus, setFilterStatus] = useState<'all' | 'pending' | 'approved' | 'rejected'>('pending');
    const [processingAction, setProcessingAction] = useState<string | null>(null);

    useEffect(() => {
        fetchSuggestions();
    }, []);

    async function fetchSuggestions() {
        setLoading(true);
        try {
            const { data, error } = await supabaseAdmin
                .from('dish_suggestions')
                .select('*')
                .order('created_at', { ascending: false });
            if (error && error.code !== '42P01') throw error;
            setSuggestions((data || []).map((d: any) => ({ ...d, name: d.dish_name || d.name || 'Plat sans nom' })));
        } catch (err) {
            console.error('Erreur lors de la récupération des suggestions:', err);
        } finally {
            setLoading(false);
        }
    }

    async function handleAction(id: string, action: 'approved' | 'rejected' | 'pending') {
        setProcessingAction(id);
        try {
            const { error } = await supabaseAdmin
                .from('dish_suggestions')
                .update({ status: action })
                .eq('id', id);

            if (error) throw error;

            // Notification visuelle
            const messages = {
                approved: 'Suggestion approuvée.',
                rejected: 'Suggestion rejetée.',
                pending: 'Suggestion remise en attente.'
            };
            notify(messages[action]);

            // Rafraîchir localement
            setSuggestions(prev => prev.map(s => s.id === id ? { ...s, status: action } : s));
        } catch (err: any) {
            notify('Mise à jour impossible : ' + err.message, 'error');
        } finally {
            setProcessingAction(null);
        }
    }

    const filtered = suggestions.filter(s => {
        const label = (s.dish_name || s.name || '').toLowerCase();
        const matchesSearch = label.includes(search.toLowerCase()) ||
            (s.submitter_name || '').toLowerCase().includes(search.toLowerCase());
        const matchesStatus = filterStatus === 'all' || s.status === filterStatus;
        return matchesSearch && matchesStatus;
    });

    const selectedSuggestion = suggestions.find(s => s.id === selectedId);

    if (loading) return (
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', minHeight: '60vh', gap: 16 }}>
            <div style={{ width: 48, height: 48, borderRadius: '50%', border: '3px solid var(--fill)', borderTopColor: 'var(--primary)', animation: 'spin 0.8s linear infinite' }} />
            <p style={{ color: 'var(--text-faint)', fontWeight: 600, fontSize: 14 }}>Chargement des contributions...</p>
        </div>
    );

    // Vue Détaillée
    if (selectedSuggestion) {
        const parsed = parseSuggestionDescription(selectedSuggestion.description || '');
        return (
            <div style={{ paddingBottom: 60 }}>
                <button
                    onClick={() => setSelectedId(null)}
                    style={{
                        display: 'flex', alignItems: 'center', gap: 8,
                        background: 'none', border: 'none', cursor: 'pointer',
                        color: 'var(--text-muted)', fontSize: 14, fontWeight: 600,
                        marginBottom: 24, padding: 0
                    }}
                >
                    <ArrowLeft size={18} /> Retour à la liste
                </button>

                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', border: '1px solid var(--border)', overflow: 'hidden', boxShadow: 'var(--shadow-soft)' }}>
                    {/* Header Détail */}
                    <div className="flex-responsive" style={{ padding: '40px', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '20px' }}>
                        <div>
                            <span style={{ fontSize: 11, fontWeight: 600, color: 'var(--primary)' }}>Suggestion Reçue</span>
                            <h2 style={{ fontSize: 32, fontWeight: 600, margin: '8px 0 0', color: 'var(--text-main)' }}>{selectedSuggestion.name}</h2>
                            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginTop: 12, color: 'var(--text-faint)', fontSize: 13, fontWeight: 600, flexWrap: 'wrap' }}>
                                <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}><Calendar size={14} /> Reçu le {new Date(selectedSuggestion.created_at).toLocaleDateString('fr-FR')}</span>
                                {selectedSuggestion.region && <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}><MapPin size={14} /> {selectedSuggestion.region}</span>}
                            </div>
                        </div>
                        <div className="flex-responsive" style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
                            <button
                                disabled={!!processingAction || selectedSuggestion.status === 'pending'}
                                onClick={() => handleAction(selectedSuggestion.id, 'pending')}
                                style={{
                                    padding: '12px 24px', borderRadius: 16,
                                    background: selectedSuggestion.status === 'pending' ? 'var(--surface-hover)' : 'var(--fill)',
                                    color: selectedSuggestion.status === 'pending' ? 'var(--text-secondary)' : 'var(--text-muted)',
                                    border: 'none', fontWeight: 600, fontSize: 13,
                                    cursor: selectedSuggestion.status === 'pending' ? 'default' : 'pointer',
                                    display: 'flex', alignItems: 'center', gap: 8
                                }}
                            >
                                {processingAction === selectedSuggestion.id ? '...' : <Clock size={16} />}
                                {selectedSuggestion.status === 'pending' ? 'En attente' : 'Mettre en attente'}
                            </button>
                            <button
                                disabled={!!processingAction || selectedSuggestion.status === 'approved'}
                                onClick={() => handleAction(selectedSuggestion.id, 'approved')}
                                style={{
                                    padding: '12px 24px', borderRadius: 16,
                                    background: selectedSuggestion.status === 'approved' ? 'var(--success-soft)' : 'var(--info-soft)',
                                    color: selectedSuggestion.status === 'approved' ? 'var(--success)' : 'var(--info)',
                                    border: 'none', fontWeight: 600, fontSize: 13,
                                    cursor: selectedSuggestion.status === 'approved' ? 'default' : 'pointer',
                                    display: 'flex', alignItems: 'center', gap: 8
                                }}
                            >
                                {processingAction === selectedSuggestion.id ? '...' : <CheckCircle2 size={16} />}
                                {selectedSuggestion.status === 'approved' ? 'Approuvé' : 'Approuver'}
                            </button>
                            <button
                                disabled={!!processingAction || selectedSuggestion.status === 'rejected'}
                                onClick={() => handleAction(selectedSuggestion.id, 'rejected')}
                                style={{
                                    padding: '12px 24px', borderRadius: 16,
                                    background: selectedSuggestion.status === 'rejected' ? 'var(--primary-soft)' : 'var(--danger-soft)',
                                    color: selectedSuggestion.status === 'rejected' ? '#be123c' : '#991b1b',
                                    border: 'none', fontWeight: 600, fontSize: 13,
                                    cursor: selectedSuggestion.status === 'rejected' ? 'default' : 'pointer',
                                    display: 'flex', alignItems: 'center', gap: 8
                                }}
                            >
                                {processingAction === selectedSuggestion.id ? '...' : <XCircle size={16} />}
                                {selectedSuggestion.status === 'rejected' ? 'Rejeté' : 'Rejeter'}
                            </button>
                        </div>
                    </div>

                    <div className="grid-form-layout" style={{ padding: '24px 40px 40px', display: 'grid', gridTemplateColumns: '1fr 360px', gap: 40 }}>
                        {/* Colonne Gauche : Contenu */}
                        <div style={{ display: 'flex', flexDirection: 'column', gap: 32 }}>
                            {selectedSuggestion.image && (
                                <section>
                                    <h4 style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-faint)', marginBottom: 12 }}>Photo suggérée</h4>
                                    <div style={{ position: 'relative', borderRadius: 'var(--radius-lg)', overflow: 'hidden', border: '1px solid var(--border)', boxShadow: '0 20px 50px rgba(0,0,0,0.1)' }}>
                                        <img 
                                            src={selectedSuggestion.image} 
                                            alt="Suggestion" 
                                            style={{ width: '100%', maxHeight: 400, objectFit: 'cover', display: 'block' }} 
                                        />
                                    </div>
                                </section>
                            )}
                            
                            <section>
                                <h4 style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-faint)', marginBottom: 12 }}>Description du plat</h4>
                                <p style={{ fontSize: 16, lineHeight: 1.8, color: 'var(--text-secondary)', margin: 0 }}>{parsed.mainDescription || 'Aucune description fournie.'}</p>
                            </section>

                            <section>
                                <h4 style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-faint)', marginBottom: 16 }}>Ingrédients proposés</h4>
                                <div style={{ background: 'var(--surface-hover)', padding: 24, borderRadius: 'var(--radius-lg)', border: '1px solid var(--fill)' }}>
                                    <p style={{ fontSize: 15, lineHeight: 1.6, color: 'var(--text-main)', margin: 0, whiteSpace: 'pre-wrap' }}>{selectedSuggestion.ingredients}</p>
                                </div>
                            </section>
                        </div>

                        {/* Colonne Droite : Infos Submitter */}
                        <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
                            <div style={{ background: '#fdfdff', padding: 24, borderRadius: 'var(--radius-lg)', border: '1.5px solid #ececf3' }}>
                                <h4 style={{ fontSize: 11, fontWeight: 600, color: 'var(--info)', marginBottom: 20 }}>Auteur de la suggestion</h4>
                                <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                                        <div style={{ width: 40, height: 40, borderRadius: 12, background: '#6366f115', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--info)' }}>
                                            <User size={20} />
                                        </div>
                                        <div>
                                            <p style={{ margin: 0, fontSize: 12, fontWeight: 600, color: 'var(--text-faint)' }}>Nom complet</p>
                                            <p style={{ margin: 0, fontSize: 14, fontWeight: 600, color: 'var(--text-main)' }}>{selectedSuggestion.submitter_name || 'Anonyme'}</p>
                                        </div>
                                    </div>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                                        <div style={{ width: 40, height: 40, borderRadius: 12, background: '#6366f115', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--info)' }}>
                                            <Mail size={20} />
                                        </div>
                                        <div>
                                            <p style={{ margin: 0, fontSize: 12, fontWeight: 600, color: 'var(--text-faint)' }}>Email</p>
                                            <p style={{ margin: 0, fontSize: 14, fontWeight: 600, color: 'var(--text-main)' }}>{selectedSuggestion.submitter_email || 'Non renseigné'}</p>
                                        </div>
                                    </div>
                                </div>
                            </div>

                            <div style={{ background: 'var(--surface-hover)', padding: 24, borderRadius: 'var(--radius-lg)', border: '1px solid var(--fill)' }}>
                                <h4 style={{ fontSize: 11, fontWeight: 600, color: 'var(--text-secondary)', marginBottom: 20 }}>Détails techniques</h4>
                                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                                    {selectedSuggestion.category && <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13 }}><span style={{ color: 'var(--text-muted)' }}>Catégorie</span><span style={{ fontWeight: 600, color: 'var(--text-main)' }}>{selectedSuggestion.category}</span></div>}
                                    {selectedSuggestion.cooking_time && <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13 }}><span style={{ color: 'var(--text-muted)' }}>Temps de prép</span><span style={{ fontWeight: 600, color: 'var(--text-main)' }}>{selectedSuggestion.cooking_time}</span></div>}
                                    {selectedSuggestion.region && <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13 }}><span style={{ color: 'var(--text-muted)' }}>Région d'origine</span><span style={{ fontWeight: 600, color: 'var(--text-main)' }}>{selectedSuggestion.region}</span></div>}
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div style={{ width: '100%', boxSizing: 'border-box' }}>
            {/* Toolbar avec Recherche, Filtres et Actualisation */}
            <div className="flex-responsive" style={{ display: 'flex', gap: '10px', alignItems: 'center', marginBottom: '20px', flexWrap: 'wrap' }}>
                <div style={{ flex: 1, minWidth: '220px', position: 'relative', display: 'flex', alignItems: 'center' }}>
                    <Search size={15} color="var(--text-muted)" style={{ position: 'absolute', left: '14px' }} />
                    <input
                        value={search}
                        onChange={e => setSearch(e.target.value)}
                        placeholder="Rechercher par nom ou auteur..."
                        style={{
                            width: '100%', height: '42px', borderRadius: '999px',
                            border: '1px solid var(--border)', background: 'var(--surface)',
                            color: 'var(--text-main)',
                            paddingLeft: '40px', paddingRight: '16px',
                            fontSize: '13px', fontWeight: 500, outline: 'none',
                        }}
                    />
                </div>
                <div style={{ display: 'flex', gap: '6px', overflowX: 'auto', alignItems: 'center', flexWrap: 'wrap' }}>
                    {(['all', 'pending', 'approved', 'rejected'] as const).map((status) => {
                        const isActive = filterStatus === status;
                        return (
                            <button
                                key={status}
                                onClick={() => setFilterStatus(status)}
                                style={{
                                    padding: '0 15px', height: '38px', borderRadius: '999px',
                                    border: isActive ? '1px solid transparent' : '1px solid var(--border)',
                                    background: isActive ? 'var(--text-main)' : 'var(--surface)',
                                    color: isActive ? 'var(--surface)' : 'var(--text-secondary)',
                                    fontWeight: 600, fontSize: '12.5px', cursor: 'pointer',
                                    transition: 'all 0.2s', whiteSpace: 'nowrap'
                                }}
                            >
                                {status === 'all' ? 'Toutes' :
                                    status === 'pending' ? 'En attente' :
                                        status === 'approved' ? 'Approuvées' : 'Rejetées'}
                            </button>
                        );
                    })}
                    <button
                        onClick={fetchSuggestions}
                        className="dash-icon-circle"
                        style={{ width: 38, height: 38 }}
                        title="Actualiser"
                        aria-label="Actualiser"
                    >
                        <RefreshCw size={15} />
                    </button>
                </div>
            </div>

            {suggestions.length === 0 ? (
                <div className="card" style={{ borderRadius: 'var(--radius-lg)', padding: '64px 24px', borderStyle: 'dashed', textAlign: 'center' }}>
                    <div style={{ width: 58, height: 58, borderRadius: 18, background: 'var(--surface-muted)', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--primary)', margin: '0 auto 16px' }}>
                        <Utensils size={28} />
                    </div>
                    <h3 style={{ fontSize: 17, fontWeight: 600, color: 'var(--text-main)', margin: 0 }}>Aucune contribution</h3>
                    <p style={{ color: 'var(--text-muted)', maxWidth: 360, margin: '8px auto 0', fontSize: 13 }}>
                        Les plats suggérés par vos utilisateurs apparaîtront ici pour validation.
                    </p>
                </div>
            ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                    {filtered.map((suggestion) => (
                        <div
                            key={suggestion.id}
                            className="list-item-responsive card"
                            style={{
                                borderRadius: 20,
                                padding: '16px 22px', display: 'flex', alignItems: 'center', gap: 20,
                                transition: 'all 0.2s ease', cursor: 'pointer',
                            }}
                            onClick={() => setSelectedId(suggestion.id)}
                        >
                            <div style={{ width: 48, height: 48, borderRadius: 16, background: '#6b010310', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--primary)', flexShrink: 0, overflow: 'hidden' }}>
                                {suggestion.image ? (
                                    <img src={suggestion.image} alt="" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                                ) : (
                                    <Utensils size={24} />
                                )}
                            </div>

                            <div style={{ flex: 1, minWidth: 0 }}>
                                <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 2 }}>
                                    <h4 style={{ margin: 0, fontSize: 16, fontWeight: 600, color: 'var(--text-main)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{suggestion.name}</h4>
                                    {suggestion.region && <span style={{ padding: '2px 8px', borderRadius: 6, background: 'var(--surface-hover)', fontSize: 12, fontWeight: 600, color: 'var(--text-muted)' }}>{suggestion.region}</span>}
                                    <span style={{
                                        padding: '2px 8px', borderRadius: 6,
                                        background: suggestion.status === 'approved' ? 'var(--success-soft)' : suggestion.status === 'rejected' ? 'var(--primary-soft)' : 'var(--surface-hover)',
                                        fontSize: '12px', fontWeight: 600,
                                        color: suggestion.status === 'approved' ? '#166534' : suggestion.status === 'rejected' ? '#991b1b' : 'var(--text-muted)'
                                    }}>
                                        {suggestion.status === 'approved' ? 'Approuvée' : suggestion.status === 'rejected' ? 'Rejetée' : 'En attente'}
                                    </span>
                                </div>
                                <div style={{ display: 'flex', alignItems: 'center', gap: 16, fontSize: 12, color: 'var(--text-faint)' }}>
                                    <span style={{ display: 'flex', alignItems: 'center', gap: 4, fontWeight: 600 }}><User size={13} /> {suggestion.submitter_name || 'Anonyme'}</span>
                                    <span style={{ display: 'flex', alignItems: 'center', gap: 4 }}><Calendar size={13} /> {new Date(suggestion.created_at).toLocaleDateString('fr-FR')}</span>
                                </div>
                            </div>

                            <button
                                onClick={(e) => { e.stopPropagation(); setSelectedId(suggestion.id); }}
                                className="mobile-full-width"
                                style={{
                                    padding: '10px 20px', borderRadius: 12, border: '1px solid var(--border)',
                                    background: 'var(--surface)', color: 'var(--text-main)', fontSize: 13, fontWeight: 600,
                                    cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 8,
                                    transition: 'all 0.2s', justifyContent: 'center'
                                }}
                            >
                                Voir la suggestion <ChevronRight size={16} />
                            </button>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}
