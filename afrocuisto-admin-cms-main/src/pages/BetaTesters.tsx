import { useEffect, useState, useRef } from 'react';
import { confirmAction, notify } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import {
    Mail, Search, RefreshCw, Sparkles, Calendar, Smartphone, Trash2, MoreVertical, Copy, Check
} from '../components/SolarIcons';

interface BetaTester {
    id: string;
    email: string;
    platform: string | null;
    created_at: string;
}

export function BetaTesters() {
    const [testers, setTesters] = useState<BetaTester[]>([]);
    const [loading, setLoading] = useState(true);
    const [search, setSearch] = useState('');
    const [error, setError] = useState<string | null>(null);
    const [activeMenu, setActiveMenu] = useState<string | null>(null);
    const [copiedId, setCopiedId] = useState<string | null>(null);
    const menuRef = useRef<HTMLDivElement>(null);

    useEffect(() => {
        fetchTesters();
        const handleClickOutside = (event: MouseEvent) => {
            if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
                setActiveMenu(null);
            }
        };
        document.addEventListener('mousedown', handleClickOutside);
        return () => document.removeEventListener('mousedown', handleClickOutside);
    }, []);

    async function fetchTesters() {
        setLoading(true);
        setError(null);
        try {
            const { data, error: fetchError } = await supabaseAdmin
                .from('waitlist')
                .select('*')
                .order('created_at', { ascending: false });

            if (fetchError) throw fetchError;
            setTesters(data || []);
        } catch (err: any) {
            console.error('Erreur chargement bêta testeurs:', err);
            setError(err.message || 'Erreur lors du chargement des bêta testeurs.');
        } finally {
            setLoading(false);
        }
    }

    const deleteTester = async (id: string) => {
        if (!await confirmAction({ title: 'Supprimer cet inscrit ?', message: 'Son adresse sera retirée de la liste d’attente.', confirmLabel: 'Supprimer', danger: true })) return;
        try {
            const { error: delError } = await supabaseAdmin.from('waitlist').delete().eq('id', id);
            if (delError) throw delError;
            fetchTesters();
            setActiveMenu(null);
        } catch (err: any) {
            notify('Suppression impossible : ' + err.message, 'error');
        }
    };

    const generateDownloadLink = (tester: BetaTester) => {
        // Lien direct vers le build dans la branche production sur GitHub (version 1.0.0)
        const githubBuildUrl = "https://github.com/AndreKoutomi/AfroCuisto/raw/production/AfroCuisto%201.0.0.apk";
        const message = `Félicitations 🥘 ! Voici votre accès privilégié pour tester l'application Kokot : ${githubBuildUrl}`;
        
        navigator.clipboard.writeText(message).then(() => {
            setCopiedId(tester.id);
            setTimeout(() => setCopiedId(null), 2000);
            setActiveMenu(null);
        });
    };

    const filtered = testers.filter(t => {
        const q = search.toLowerCase();
        return !q || t.email.toLowerCase().includes(q);
    });

    return (
        <div style={{ width: '100%', boxSizing: 'border-box', position: 'relative' }}>
            <div className="page-head">
                <p className="page-lede">Les personnes inscrites depuis le site Kokot pour être prévenues de la sortie sur Google Play.</p>
                <span style={{ fontSize: 14, color: 'var(--text-muted)' }}>
                    <strong style={{ fontSize: 22, fontWeight: 600, color: 'var(--text-main)', marginRight: 6 }}>{testers.length}</strong>inscrits
                </span>
            </div>

            {/* ── Toolbar ── */}
            <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '24px' }}>
                <div style={{ flex: 1, position: 'relative', display: 'flex', alignItems: 'center' }}>
                    <Search size={16} color="var(--text-faint)" style={{ position: 'absolute', left: '14px' }} />
                    <input
                        value={search}
                        onChange={e => setSearch(e.target.value)}
                        placeholder="Rechercher par email..."
                        style={{
                            width: '100%', height: '46px', borderRadius: '14px',
                            border: '1.5px solid var(--border)', background: 'var(--surface)',
                            paddingLeft: '42px', paddingRight: '16px',
                            fontSize: '14px', fontWeight: 500, color: 'var(--text-secondary)',
                            outline: 'none', boxSizing: 'border-box',
                        }}
                    />
                </div>
                <button
                    onClick={fetchTesters}
                    style={{
                        width: '46px', height: '46px', borderRadius: '14px',
                        border: '1.5px solid var(--border)', background: 'var(--surface)',
                        display: 'flex', alignItems: 'center', justifyContent: 'center',
                        cursor: 'pointer', color: 'var(--text-muted)', flexShrink: 0,
                    }}
                >
                    <RefreshCw size={17} />
                </button>
            </div>

            {/* ── Content ── */}
            {loading ? (
                <div style={{ padding: '80px', textAlign: 'center', color: 'var(--text-faint)' }}>
                    <RefreshCw size={32} className="spinning" style={{ margin: '0 auto 16px' }} />
                    <p>Chargement des inscrits...</p>
                </div>
            ) : filtered.length === 0 ? (
                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: '60px', textAlign: 'center', border: '1px dashed var(--border)' }}>
                    <Sparkles size={48} color="var(--border-strong)" style={{ margin: '0 auto 20px' }} />
                    <h3 style={{ fontSize: '18px', fontWeight: 600 }}>Aucune inscription</h3>
                    <p style={{ color: 'var(--text-faint)' }}>Attendez que les premiers utilisateurs s'inscrivent sur le site.</p>
                </div>
            ) : (
                <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', border: '1px solid var(--border)', overflow: 'visible' }}>
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 120px 180px 80px', gap: '12px', padding: '14px 24px', background: 'var(--surface-hover)', borderBottom: '1px solid var(--border)' }}>
                        {["Email", "Téléphone", "Date d'inscription", "Action"].map(h => (
                            <span key={h} style={{ fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>{h}</span>
                        ))}
                    </div>

                    {filtered.map((tester, idx) => (
                        <div
                            key={tester.id}
                            style={{
                                display: 'grid',
                                gridTemplateColumns: '1fr 120px 180px 80px',
                                gap: '12px',
                                padding: '18px 24px',
                                alignItems: 'center',
                                borderBottom: idx === filtered.length - 1 ? 'none' : '1px solid var(--surface-hover)',
                                position: 'relative'
                            }}
                        >
                            <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                                <div style={{ width: 32, height: 32, borderRadius: '8px', background: 'var(--primary-soft)', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--primary)' }}>
                                    <Mail size={16} />
                                </div>
                                <span style={{ fontSize: '14px', fontWeight: 600 }}>{tester.email}</span>
                            </div>
                            <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                <Smartphone size={14} color="var(--text-faint)" />
                                <span style={{ fontSize: '13px', fontWeight: 600 }}>{tester.platform === 'ios' ? 'iPhone' : 'Android'}</span>
                            </div>
                            <div style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--text-muted)' }}>
                                <Calendar size={14} />
                                <span style={{ fontSize: '13px' }}>{new Date(tester.created_at).toLocaleDateString('fr-FR', { dateStyle: 'medium' })}</span>
                            </div>
                            <div style={{ position: 'relative' }}>
                                <button
                                    onClick={() => setActiveMenu(activeMenu === tester.id ? null : tester.id)}
                                    style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-muted)', padding: '8px' }}
                                >
                                    <MoreVertical size={18} />
                                </button>

                                {activeMenu === tester.id && (
                                    <div 
                                        ref={menuRef}
                                        style={{
                                            position: 'absolute', right: 0, top: '40px', background: 'var(--surface)',
                                            borderRadius: '12px', boxShadow: '0 4px 20px rgba(0,0,0,0.15)',
                                            border: '1px solid var(--border)', zIndex: 100, width: '220px', padding: '8px'
                                        }}
                                    >
                                        <button 
                                            onClick={() => generateDownloadLink(tester)}
                                            style={{
                                                width: '100%', padding: '10px', display: 'flex', alignItems: 'center', gap: '10px',
                                                border: 'none', background: 'none', cursor: 'pointer', borderRadius: '8px',
                                                fontSize: '13px', fontWeight: 600, color: 'var(--text-secondary)', textAlign: 'left',
                                            }}
                                            onMouseEnter={e => e.currentTarget.style.background = 'var(--surface-hover)'}
                                            onMouseLeave={e => e.currentTarget.style.background = 'none'}
                                        >
                                            {copiedId === tester.id ? <Check size={14} color="var(--success)" /> : <Copy size={14} />}
                                            {copiedId === tester.id ? 'Lien copié !' : 'Générer lien app'}
                                        </button>
                                        <div style={{ height: '1px', background: 'var(--border)', margin: '4px 0' }} />
                                        <button 
                                            onClick={() => deleteTester(tester.id)}
                                            style={{
                                                width: '100%', padding: '10px', display: 'flex', alignItems: 'center', gap: '10px',
                                                border: 'none', background: 'none', cursor: 'pointer', borderRadius: '8px',
                                                fontSize: '13px', fontWeight: 600, color: 'var(--danger)', textAlign: 'left',
                                            }}
                                            onMouseEnter={e => e.currentTarget.style.background = 'var(--danger-soft)'}
                                            onMouseLeave={e => e.currentTarget.style.background = 'none'}
                                        >
                                            <Trash2 size={14} /> Supprimer
                                        </button>
                                    </div>
                                )}
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}
