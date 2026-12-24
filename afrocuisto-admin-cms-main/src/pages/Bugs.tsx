/**
 * ============================================================================
 * EXPLICATION DU FICHIER POUR LES DÉBUTANTS
 * ============================================================================
 * Rôle principal : Permet à l'administrateur de consulter, filtrer et gérer
 * les rapports de bugs envoyés par les utilisateurs depuis l'app mobile.
 *
 * Conseils de lecture :
 * - Cherchez les mots-clés "function" ou "const" pour voir les actions définies.
 * - Le mot "return" suivi de balises HTML (ex: <div>) indique un élément visuel.
 * - "import" en haut signifie qu'on utilise des outils d'autres fichiers.
 * ============================================================================
 */

import { useEffect, useState, useMemo } from 'react';
import { confirmAction, notify } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import { AdminSelect } from '../components/AdminSelect';
import {
    Bug, CheckCircle2, Clock, XCircle,
    RefreshCw, Search, Trash2,
    Smartphone, Calendar, Tag, Layers, Info,
    TrendingUp, ShieldAlert
} from '../components/SolarIcons';

// ── Types ────────────────────────────────────────────────────────────────────

interface BugReport {
    id: string;
    user_id: string | null;
    user_name: string;
    user_email: string;
    title: string;
    description: string;
    steps_to_reproduce: string | null;
    severity: 'Bloquant' | 'Majeur' | 'Mineur' | 'Cosmétique';
    category: string;
    status: 'Nouveau' | 'En cours' | 'Résolu' | 'Fermé';
    device_info: string | null;
    app_version: string | null;
    created_at: string;
    updated_at: string | null;
    screenshot: string | null;
}

// ── Helpers visuels ──────────────────────────────────────────────────────────

const SEVERITY_STYLE: Record<string, { bg: string; border: string; text: string; dot: string }> = {
    Bloquant:   { bg: 'var(--danger-soft)', border: '#fca5a5', text: 'var(--danger)', dot: 'var(--danger)' },
    Majeur:     { bg: 'var(--warning-soft)', border: '#fdba74', text: 'var(--warning)', dot: '#f97316' },
    Mineur:     { bg: 'var(--warning-soft)', border: '#fcd34d', text: 'var(--warning)', dot: '#fbbf24' },
    Cosmétique: { bg: 'var(--info-soft)', border: '#7dd3fc', text: 'var(--info)', dot: '#38bdf8' },
};

const STATUS_STYLE: Record<string, { bg: string; border: string; text: string; icon: React.ReactNode }> = {
    Nouveau:    { bg: 'var(--info-soft)', border: '#7dd3fc', text: 'var(--info)', icon: <Clock size={12} /> },
    'En cours': { bg: 'var(--warning-soft)', border: '#fcd34d', text: 'var(--warning)', icon: <RefreshCw size={12} /> },
    Résolu:     { bg: 'var(--success-soft)', border: '#86efac', text: 'var(--success)', icon: <CheckCircle2 size={12} /> },
    Fermé:      { bg: 'var(--surface-hover)', border: 'var(--border-strong)', text: 'var(--text-muted)', icon: <XCircle size={12} /> },
};

function getInitials(name: string) {
    return name?.trim()?.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase() || '??';
}

function getAvatarGradient(name: string) {
    // Flat, quiet tones: avatars should not compete with the content.
    const tones = ['#7a6f66', '#5f6b66', '#7c5f55', '#66615b', '#6b0103'];
    return tones[(name?.charCodeAt(0) || 0) % tones.length];
}

// ── Composant principal ──────────────────────────────────────────────────────

export function Bugs() {
    const [bugs, setBugs] = useState<BugReport[]>([]);
    const [loading, setLoading] = useState(true);
    const [selected, setSelected] = useState<BugReport | null>(null);
    const [updatingId, setUpdatingId] = useState<string | null>(null);
    const [deletingId, setDeletingId] = useState<string | null>(null);
    const [search, setSearch] = useState('');
    const [filterStatus, setFilterStatus] = useState<string>('all');
    const [filterSeverity, setFilterSeverity] = useState<string>('all');
    const [sortBy, setSortBy] = useState<'date' | 'severity'>('date');

    useEffect(() => { fetchBugs(); }, []);

    async function fetchBugs() {
        setLoading(true);
        try {
            const { data, error } = await supabaseAdmin
                .from('bug_reports')
                .select('*')
                .order('created_at', { ascending: false });
            if (error && error.code !== '42P01') throw error;
            setBugs(data || []);
        } catch (err) {
            console.error('Erreur chargement bugs:', err);
        } finally {
            setLoading(false);
        }
    }

    async function updateStatus(id: string, status: BugReport['status']) {
        setUpdatingId(id);
        try {
            const { error } = await supabaseAdmin
                .from('bug_reports')
                .update({ status, updated_at: new Date().toISOString() })
                .eq('id', id);
            if (error) throw error;
            setBugs(prev => prev.map(b => b.id === id ? { ...b, status, updated_at: new Date().toISOString() } : b));
            if (selected?.id === id) setSelected(prev => prev ? { ...prev, status } : null);
        } catch {
            notify('Le statut n’a pas pu être mis à jour.', 'error');
        } finally {
            setUpdatingId(null);
        }
    }

    async function deleteBug(id: string) {
        if (!await confirmAction({ title: 'Supprimer ce rapport de bug ?', message: 'Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) return;
        setDeletingId(id);
        try {
            const { error } = await supabaseAdmin.from('bug_reports').delete().eq('id', id);
            if (error) throw error;
            setBugs(prev => prev.filter(b => b.id !== id));
            if (selected?.id === id) setSelected(null);
        } catch {
            notify('Le rapport n’a pas pu être supprimé.', 'error');
        } finally {
            setDeletingId(null);
        }
    }

    // ── Stats ─────────────────────────────────────────────────────────────────
    const stats = useMemo(() => ({
        total: bugs.length,
        nouveaux: bugs.filter(b => b.status === 'Nouveau').length,
        enCours: bugs.filter(b => b.status === 'En cours').length,
        resolus: bugs.filter(b => b.status === 'Résolu').length,
        bloquants: bugs.filter(b => b.severity === 'Bloquant').length,
    }), [bugs]);

    // ── Filtrage ──────────────────────────────────────────────────────────────
    const SEVERITY_ORDER: Record<string, number> = { Bloquant: 0, Majeur: 1, Mineur: 2, Cosmétique: 3 };

    const filtered = useMemo(() => {
        let list = [...bugs];
        if (filterStatus !== 'all') list = list.filter(b => b.status === filterStatus);
        if (filterSeverity !== 'all') list = list.filter(b => b.severity === filterSeverity);
        if (search.trim()) {
            const q = search.toLowerCase();
            list = list.filter(b =>
                b.title?.toLowerCase().includes(q) ||
                b.user_name?.toLowerCase().includes(q) ||
                b.description?.toLowerCase().includes(q) ||
                b.category?.toLowerCase().includes(q)
            );
        }
        if (sortBy === 'severity') {
            list.sort((a, b) => (SEVERITY_ORDER[a.severity] ?? 99) - (SEVERITY_ORDER[b.severity] ?? 99));
        }
        return list;
    }, [bugs, filterStatus, filterSeverity, search, sortBy]);

    // ── Loading ───────────────────────────────────────────────────────────────
    if (loading) return (
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', minHeight: '60vh', gap: 16 }}>
            <div style={{ width: 48, height: 48, borderRadius: '50%', border: '3px solid var(--fill)', borderTopColor: 'var(--primary)', animation: 'spin 0.8s linear infinite' }} />
            <p style={{ color: 'var(--text-faint)', fontWeight: 600, fontSize: 14 }}>Chargement des rapports de bugs...</p>
        </div>
    );

    return (
        <div style={{ width: '100%', boxSizing: 'border-box', paddingBottom: 60 }}>

            <div className="stat-row" style={{ gridTemplateColumns: 'repeat(5, minmax(0, 1fr))' }}>
                {[
                    { label: 'Signalements', value: stats.total, icon: <Bug size={15} /> },
                    { label: 'Nouveaux', value: stats.nouveaux, icon: <Clock size={15} /> },
                    { label: 'En cours', value: stats.enCours, icon: <RefreshCw size={15} /> },
                    { label: 'Résolus', value: stats.resolus, icon: <CheckCircle2 size={15} /> },
                    { label: 'Bloquants', value: stats.bloquants, icon: <ShieldAlert size={15} />, alert: stats.bloquants > 0 },
                ].map(t => (
                    <div key={t.label} className="stat-tile">
                        <span className="stat-tile-label" style={t.alert ? { color: 'var(--danger)' } : undefined}>{t.icon}{t.label}</span>
                        <span className="stat-tile-value" style={t.alert ? { color: 'var(--danger)' } : undefined}>{t.value}</span>
                    </div>
                ))}
            </div>

            <div className="toolbar">
                <label className="search-field" style={{ flex: 1 }}>
                    <Search size={15} />
                    <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Rechercher un titre, un utilisateur, une catégorie" aria-label="Rechercher un bug" />
                </label>
                <div className="toolbar-end" style={{ flexWrap: 'wrap' }}>
                <div className="segmented" role="tablist" aria-label="Filtrer par statut">
                    {(['all', 'Nouveau', 'En cours', 'Résolu', 'Fermé'] as const).map(s => (
                        <button
                            key={s}
                            type="button"
                            role="tab"
                            aria-selected={filterStatus === s}
                            onClick={() => setFilterStatus(s)}
                            className={`segmented-item ${filterStatus === s ? 'is-active' : ''}`}
                        >
                            {s === 'all' ? 'Tous' : s}
                        </button>
                    ))}
                </div>

                {/* Sévérité */}
                <AdminSelect
                    ariaLabel="Filtrer par sévérité"
                    value={filterSeverity}
                    onChange={setFilterSeverity}
                    options={[
                        { value: 'all', label: 'Toutes sévérités' },
                        { value: 'Bloquant', label: 'Bloquant' },
                        { value: 'Majeur', label: 'Majeur' },
                        { value: 'Mineur', label: 'Mineur' },
                        { value: 'Cosmétique', label: 'Cosmétique' },
                    ]}
                    style={{ flex: '0 0 auto' }}
                    triggerStyle={{ height: '36px', minWidth: '160px', borderRadius: '999px' }}
                />

                {/* Sort */}
                <AdminSelect
                    ariaLabel="Trier les rapports de bugs"
                    value={sortBy}
                    onChange={value => setSortBy(value as 'date' | 'severity')}
                    options={[
                        { value: 'date', label: 'Plus récents' },
                        { value: 'severity', label: 'Par sévérité' },
                    ]}
                    style={{ flex: '0 0 auto' }}
                    triggerStyle={{ height: '36px', minWidth: '150px', borderRadius: '999px' }}
                />

                <button onClick={fetchBugs} className="row-action" title="Actualiser" aria-label="Actualiser">
                    <RefreshCw size={16} />
                </button>
                </div>
            </div>

            {/* ══ LAYOUT LISTE + PANEL DÉTAIL ══════════════════════════════════ */}
            <div style={{ display: 'grid', gridTemplateColumns: selected ? '1fr 400px' : '1fr', gap: 20, alignItems: 'start' }}>

                {/* ── Liste des bugs ── */}
                <div>
                    {filtered.length === 0 ? (
                        <div style={{ background: 'var(--surface)', borderRadius: 'var(--radius-lg)', padding: 80, textAlign: 'center', border: '1px dashed var(--border)' }}>
                            <div style={{ width: 72, height: 72, borderRadius: '50%', background: 'var(--surface-hover)', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 20px' }}>
                                <Bug size={32} color="var(--border-strong)" />
                            </div>
                            <h3 style={{ fontSize: 20, fontWeight: 600, color: 'var(--text-main)', margin: '0 0 10px' }}>
                                {bugs.length === 0 ? 'Aucun rapport de bug' : 'Aucun résultat'}
                            </h3>
                            <p style={{ color: 'var(--text-faint)', fontSize: 14, maxWidth: 380, margin: '0 auto' }}>
                                {bugs.length === 0
                                    ? 'Les bugs signalés depuis l\'app mobile apparaîtront ici.'
                                    : 'Aucun bug ne correspond à vos filtres.'}
                            </p>
                        </div>
                    ) : (
                        <>
                            <p style={{ fontSize: 12, color: 'var(--text-faint)', fontWeight: 600, marginBottom: 16 }}>
                                {filtered.length} rapport{filtered.length > 1 ? 's' : ''} affiché{filtered.length > 1 ? 's' : ''}
                            </p>
                            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                                {filtered.map(bug => {
                                    const sev = SEVERITY_STYLE[bug.severity] || SEVERITY_STYLE.Mineur;
                                    const sta = STATUS_STYLE[bug.status] || STATUS_STYLE.Nouveau;
                                    const isSelected = selected?.id === bug.id;
                                    return (
                                        <div
                                            key={bug.id}
                                            onClick={() => setSelected(isSelected ? null : bug)}
                                            style={{
                                                background: 'var(--surface)',
                                                borderRadius: 20,
                                                border: `1.5px solid ${isSelected ? 'var(--primary)' : 'var(--border)'}`,
                                                boxShadow: isSelected ? '0 4px 18px rgba(24,22,21,0.1)' : '0 1px 6px rgba(0,0,0,0.04)',
                                                padding: '18px 20px',
                                                cursor: 'pointer',
                                                transition: 'all 0.2s',
                                                display: 'flex',
                                                alignItems: 'center',
                                                gap: 16,
                                            }}
                                            onMouseEnter={e => { if (!isSelected) (e.currentTarget as HTMLElement).style.boxShadow = '0 4px 16px rgba(0,0,0,0.08)'; }}
                                            onMouseLeave={e => { if (!isSelected) (e.currentTarget as HTMLElement).style.boxShadow = '0 1px 6px rgba(0,0,0,0.04)'; }}
                                        >
                                            {/* Dot sévérité */}
                                            <div style={{ width: 10, height: 10, borderRadius: '50%', background: sev.dot, flexShrink: 0 }} />

                                            {/* Avatar */}
                                            <div style={{
                                                width: 40, height: 40, borderRadius: '50%', flexShrink: 0,
                                                background: getAvatarGradient(bug.user_name),
                                                display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                fontSize: 13, fontWeight: 600, color: '#fff',
                                            }}>
                                                {getInitials(bug.user_name)}
                                            </div>

                                            {/* Contenu principal */}
                                            <div style={{ flex: 1, minWidth: 0 }}>
                                                <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
                                                    <p style={{ margin: 0, fontSize: 14, fontWeight: 600, color: 'var(--text-main)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                                                        {bug.title}
                                                    </p>
                                                </div>
                                                <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                                                    <span style={{ fontSize: 11, color: 'var(--text-faint)', fontWeight: 600 }}>{bug.user_name}</span>
                                                    <span style={{ color: 'var(--border)' }}>·</span>
                                                    <span style={{ fontSize: 11, color: 'var(--text-faint)', fontWeight: 600 }}>{bug.category}</span>
                                                    <span style={{ color: 'var(--border)' }}>·</span>
                                                    <span style={{ fontSize: 11, color: 'var(--text-faint)', fontWeight: 600 }}>
                                                        {new Date(bug.created_at).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: '2-digit' })}
                                                    </span>
                                                </div>
                                            </div>

                                            {/* Badges */}
                                            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 6, flexShrink: 0 }}>
                                                <span style={{
                                                    fontSize: 12, fontWeight: 600, padding: '3px 10px', borderRadius: 99,
                                                    background: sev.bg, border: `1px solid ${sev.border}`, color: sev.text,
                                                }}>
                                                    {bug.severity}
                                                </span>
                                                <span style={{
                                                    fontSize: 12, fontWeight: 600, padding: '3px 10px', borderRadius: 99,
                                                    background: sta.bg, border: `1px solid ${sta.border}`, color: sta.text,
                                                    display: 'flex', alignItems: 'center', gap: 4,
                                                }}>
                                                    {sta.icon}{bug.status}
                                                </span>
                                            </div>
                                        </div>
                                    );
                                })}
                            </div>
                        </>
                    )}
                </div>

                {/* ── Panel Détail ── */}
                {selected && (() => {
                    const sev = SEVERITY_STYLE[selected.severity] || SEVERITY_STYLE.Mineur;
                    const sta = STATUS_STYLE[selected.status] || STATUS_STYLE.Nouveau;
                    return (
                        <div style={{
                            background: 'var(--surface)', borderRadius: 'var(--radius-lg)',
                            border: '1px solid var(--border)',
                            boxShadow: 'var(--shadow-soft)',
                            overflow: 'hidden auto',
                            maxHeight: 'calc(100vh - 40px)',
                            position: 'sticky', top: 20,
                        }}>
                            {/* Header */}
                            <div style={{
                                background: 'linear-gradient(135deg, #1a1a2e 0%, #16213e 100%)',
                                padding: '24px 24px 20px',
                                color: '#fff',
                            }}>
                                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 14 }}>
                                    <div style={{ display: 'flex', gap: 8 }}>
                                        <span style={{ fontSize: 12, fontWeight: 600, padding: '4px 12px', borderRadius: 99, background: sev.bg, color: sev.text, border: `1px solid ${sev.border}` }}>
                                            {selected.severity}
                                        </span>
                                        <span style={{ fontSize: 12, fontWeight: 600, padding: '4px 12px', borderRadius: 99, background: sta.bg, color: sta.text, border: `1px solid ${sta.border}`, display: 'flex', alignItems: 'center', gap: 4 }}>
                                            {sta.icon}{selected.status}
                                        </span>
                                    </div>
                                    <button
                                        onClick={() => deleteBug(selected.id)}
                                        disabled={deletingId === selected.id}
                                        style={{ width: 32, height: 32, borderRadius: '50%', border: 'none', background: 'rgba(255,255,255,0.1)', color: '#f87171', cursor: 'pointer', display: 'flex', alignItems: 'center', justifyContent: 'center' }}
                                        title="Supprimer"
                                    >
                                        <Trash2 size={14} />
                                    </button>
                                </div>
                                <h2 style={{ margin: 0, fontSize: 16, fontWeight: 600, lineHeight: 1.3, color: '#fff' }}>{selected.title}</h2>
                            </div>

                            <div style={{ padding: '20px 24px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>

                                {/* Utilisateur */}
                                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                                    <div style={{ width: 44, height: 44, borderRadius: '50%', background: getAvatarGradient(selected.user_name), display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 15, fontWeight: 600, color: '#fff', flexShrink: 0 }}>
                                        {getInitials(selected.user_name)}
                                    </div>
                                    <div>
                                        <p style={{ margin: 0, fontSize: 14, fontWeight: 600, color: 'var(--text-main)' }}>{selected.user_name}</p>
                                        <p style={{ margin: 0, fontSize: 12, color: 'var(--text-faint)', fontWeight: 500 }}>{selected.user_email}</p>
                                    </div>
                                </div>

                                {/* Méta-infos */}
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                                    {[
                                        { icon: <Tag size={13} color="var(--primary)" />, label: 'Catégorie', value: selected.category },
                                        { icon: <Calendar size={13} color="var(--primary)" />, label: 'Date', value: new Date(selected.created_at).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) },
                                        { icon: <Smartphone size={13} color="var(--primary)" />, label: 'Appareil', value: selected.device_info || 'N/A' },
                                        { icon: <Layers size={13} color="var(--primary)" />, label: 'Version app', value: selected.app_version || 'N/A' },
                                    ].map(({ icon, label, value }) => (
                                        <div key={label} style={{ background: 'var(--surface-hover)', borderRadius: 14, padding: '10px 12px' }}>
                                            <div style={{ display: 'flex', alignItems: 'center', gap: 5, marginBottom: 4 }}>
                                                {icon}
                                                <span style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-faint)' }}>{label}</span>
                                            </div>
                                            <p style={{ margin: 0, fontSize: 12, fontWeight: 600, color: 'var(--text-secondary)', wordBreak: 'break-word' }}>{value}</p>
                                        </div>
                                    ))}
                                </div>

                                {/* Description */}
                                <div>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 8 }}>
                                        <Info size={14} color="var(--text-muted)" />
                                        <span style={{ fontSize: 11, fontWeight: 600, color: 'var(--text-muted)' }}>Description</span>
                                    </div>
                                    <p style={{ margin: 0, fontSize: 13, fontWeight: 500, color: 'var(--text-secondary)', lineHeight: 1.7, background: 'var(--surface-hover)', borderRadius: 14, padding: '12px 14px' }}>
                                        {selected.description}
                                    </p>
                                </div>

                                {/* Étapes de reproduction */}
                                {selected.steps_to_reproduce && (
                                    <div>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 8 }}>
                                            <TrendingUp size={14} color="var(--text-muted)" />
                                            <span style={{ fontSize: 11, fontWeight: 600, color: 'var(--text-muted)' }}>Étapes pour reproduire</span>
                                        </div>
                                        <p style={{ margin: 0, fontSize: 13, fontWeight: 500, color: 'var(--text-secondary)', lineHeight: 1.7, background: 'var(--warning-soft)', borderRadius: 14, padding: '12px 14px', borderLeft: '3px solid #fcd34d' }}>
                                            {selected.steps_to_reproduce}
                                        </p>
                                    </div>
                                )}

                                {/* Capture d'écran */}
                                {selected.screenshot && (
                                    <div>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 8 }}>
                                            <Info size={14} color="var(--text-muted)" />
                                            <span style={{ fontSize: 11, fontWeight: 600, color: 'var(--text-muted)' }}>Capture d'écran jointe</span>
                                        </div>
                                        <div style={{ borderRadius: 14, overflow: 'hidden', border: '1px solid var(--border)', background: 'var(--text-main)' }}>
                                            <a href={selected.screenshot} target="_blank" rel="noopener noreferrer" title="Cliquer pour agrandir">
                                                <img src={selected.screenshot} alt="Capture d'écran du bug" style={{ width: '100%', maxHeight: 350, objectFit: 'contain', display: 'block', cursor: 'zoom-in' }} />
                                            </a>
                                        </div>
                                    </div>
                                )}

                                {/* Changer le statut */}
                                <div>
                                    <p style={{ margin: '0 0 10px', fontSize: 11, fontWeight: 600, color: 'var(--text-muted)' }}>Mettre à jour le statut</p>
                                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                                        {(['Nouveau', 'En cours', 'Résolu', 'Fermé'] as const).map(status => {
                                            const s = STATUS_STYLE[status];
                                            const isActive = selected.status === status;
                                            const isUpdating = updatingId === selected.id;
                                            return (
                                                <button
                                                    key={status}
                                                    onClick={() => updateStatus(selected.id, status)}
                                                    disabled={isActive || isUpdating}
                                                    style={{
                                                        height: 40, borderRadius: 12, border: `1.5px solid ${isActive ? s.border : 'var(--border)'}`,
                                                        background: isActive ? s.bg : '#fff',
                                                        color: isActive ? s.text : 'var(--text-muted)',
                                                        fontSize: 12, fontWeight: 600,
                                                        cursor: isActive ? 'default' : 'pointer',
                                                        display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 6,
                                                        transition: 'all 0.15s',
                                                        opacity: isUpdating ? 0.6 : 1,
                                                    }}
                                                >
                                                    {s.icon}{status}
                                                    {isActive && <span style={{ fontSize: 12 }}>✓</span>}
                                                </button>
                                            );
                                        })}
                                    </div>
                                </div>
                            </div>
                        </div>
                    );
                })()}
            </div>
        </div>
    );
}
