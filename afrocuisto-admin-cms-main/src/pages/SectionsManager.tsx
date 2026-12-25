import { PAGE_SETTINGS_TYPES } from '../lib/appContent';
import { confirmAction, notify } from '../lib/dialogs';
import { useEffect, useState } from 'react';
import { supabaseAdmin } from '../lib/supabase';
import {
    Plus, Trash2, ArrowUp, ArrowDown, LayoutGrid,
    RefreshCw, Eye, EyeOff, Edit2
} from '../components/SolarIcons';
import { Link, useMatch, useNavigate } from 'react-router-dom';
import { SectionModal } from '../components/sections/SectionModal';
import { describeSection } from '../lib/sectionForm';
import type { HomeSectionRow } from '../lib/sectionForm';
import { getAppSectionTypeMeta } from '../lib/sectionTypes';
import { decodeKidsBannerItems, encodeKidsBannerItem } from '../lib/kidsBanner';
import '../components/kids-recipe.css';
import { HOME_LAYOUT_MARKER, installRecommendedSections, isSmartSection } from '../lib/smartSections';

const HIDDEN_TYPES = ['ai_config', HOME_LAYOUT_MARKER, ...PAGE_SETTINGS_TYPES];

export function SectionsManager() {
    const [sections, setSections] = useState<HomeSectionRow[]>([]);
    const [loading, setLoading] = useState(true);
    const [deletingId, setDeletingId] = useState<string | null>(null);
    const [managed, setManaged] = useState(true);
    const [installing, setInstalling] = useState(false);
    const [togglingId, setTogglingId] = useState<string | null>(null);
    const [notice, setNotice] = useState('');

    // La modale suit l’adresse : lien direct et bouton Retour du navigateur fonctionnent.
    const navigate = useNavigate();
    const creating = !!useMatch('/sections/create');
    const editId = useMatch('/sections/edit/:id')?.params.id;
    const editing = sections.find(s => s.id === editId) ?? null;
    const closeModal = () => navigate('/sections');

    useEffect(() => {
        fetchSections();
    }, []);

    async function fetchSections() {
        try {
            const { data, error } = await supabaseAdmin
                .from('home_sections')
                .select('*')
                .order('order_index', { ascending: true });
            if (error) throw error;
            setSections((data || []).filter((s: HomeSectionRow) => !HIDDEN_TYPES.includes(s.section_type)));
            setNotice('');
            setManaged((data || []).some((s: HomeSectionRow) => s.section_type === HOME_LAYOUT_MARKER || isSmartSection(s.section_type)));
        } catch (err) {
            console.error('Erreur chargement sections:', err);
            setNotice('Chargement impossible : ' + (err as Error).message);
        } finally {
            setLoading(false);
        }
    }

    async function handleInstall() {
        setInstalling(true);
        try {
            await installRecommendedSections(sections);
        } catch (err) {
            notify('Ajout impossible : ' + (err as Error).message, 'error');
        } finally {
            setInstalling(false);
            fetchSections();
        }
    }

    async function handleDelete(id: string) {
        if (!await confirmAction({ title: 'Supprimer cette section ?', message: 'Ses réglages seront perdus. Pour la retirer de l’accueil sans la perdre, masquez-la.', confirmLabel: 'Supprimer', danger: true })) return;
        setDeletingId(id);
        try {
            const { error } = await supabaseAdmin.from('home_sections').delete().eq('id', id);
            if (error) throw error;
            setSections(prev => prev.filter(s => s.id !== id));
        } catch (err) {
            notify('Suppression impossible : ' + (err as Error).message, 'error');
        } finally {
            setDeletingId(null);
        }
    }

    async function handleToggleActive(section: HomeSectionRow) {
        setTogglingId(section.id);
        try {
            const next = !section.is_active;
            const { error } = await supabaseAdmin
                .from('home_sections')
                .update({ is_active: next })
                .eq('id', section.id);
            if (error) throw error;
            setSections(prev => prev.map(s => s.id === section.id ? { ...s, is_active: next } : s));
        } catch (err) {
            notify('Mise à jour impossible : ' + (err as Error).message, 'error');
        } finally {
            setTogglingId(null);
        }
    }

    /** Ouvre la page Enfants, ou la ferme : sa bannière affiche alors « Bientôt ». */
    async function handleToggleKids(section: HomeSectionRow) {
        const config = decodeKidsBannerItems(section.item_ids);
        const item_ids = encodeKidsBannerItem({ ...config, isOpen: !config.isOpen });
        setTogglingId(section.id);
        try {
            const { error } = await supabaseAdmin.from('home_sections').update({ item_ids }).eq('id', section.id);
            if (error) throw error;
            setSections(prev => prev.map(s => s.id === section.id ? { ...s, item_ids } : s));
            notify(config.isOpen ? 'La page Enfants est fermée : sa bannière affiche « Bientôt ».' : 'La page Enfants est ouverte.');
        } catch (err) {
            notify('Mise à jour impossible : ' + (err as Error).message, 'error');
        } finally {
            setTogglingId(null);
        }
    }

    async function handleMove(index: number, direction: 'up' | 'down') {
        const targetIndex = direction === 'up' ? index - 1 : index + 1;
        if (targetIndex < 0 || targetIndex >= sections.length) return;

        const reordered = [...sections];
        const [moved] = reordered.splice(index, 1);
        reordered.splice(targetIndex, 0, moved);

        const updated = reordered.map((sec, idx) => ({ ...sec, order_index: idx }));
        setSections(updated);

        try {
            const updates = updated.map(s =>
                supabaseAdmin.from('home_sections').update({ order_index: s.order_index }).eq('id', s.id)
            );
            await Promise.all(updates);
        } catch (err) {
            console.error('Erreur réorganisation:', err);
            fetchSections();
        }
    }

    return (
        <div className="sections-page">
            <div className="page-head">
                <p className="page-lede">
                    L’ordre de cette liste est celui de l’écran d’accueil de l’app. Masquez une section pour la retirer sans la perdre.
                </p>
                <div className="page-head-actions">
                    <button onClick={() => { setLoading(true); fetchSections(); }} className="row-action" title="Actualiser" aria-label="Actualiser">
                        <RefreshCw size={16} className={loading ? 'spinning' : ''} />
                    </button>
                    <Link to="/sections/create" className="btn btn-primary">
                        <Plus size={16} /> Nouvelle section
                    </Link>
                </div>
            </div>

            {notice && <div className="notice is-error" role="alert">{notice}</div>}
            {!loading && editId && !editing && !notice && (
                <div className="notice is-error" role="alert">Cette section n’existe plus.</div>
            )}

            {!loading && !managed && sections.length > 0 && (
                <div className="notice">
                    <div className="notice-text">
                        <strong>4 sections sont placées automatiquement par l’app</strong>
                        <p>Catégories en images, envies du moment, temps disponible et classement. Ajoutez-les à cette liste pour les régler, les déplacer ou les masquer.</p>
                    </div>
                    <button type="button" className="btn btn-secondary" onClick={handleInstall} disabled={installing}>
                        {installing ? 'Ajout…' : 'Les ajouter à la liste'}
                    </button>
                </div>
            )}

            {loading ? (
                <div className="center-content"><div className="loader" aria-label="Chargement des sections" /></div>
            ) : sections.length === 0 ? (
                <div className="empty-state">
                    <LayoutGrid size={32} />
                    <h3>Aucune section</h3>
                    <p>Créez la première section de l’écran d’accueil.</p>
                    <Link to="/sections/create" className="btn btn-primary">
                        <Plus size={16} /> Créer une section
                    </Link>
                </div>
            ) : (
                <ol className="grouped-list">
                    {sections.map((section, idx) => {
                        const meta = getAppSectionTypeMeta(section.section_type);
                        const Icon = meta.icon;
                        const isFirst = idx === 0;
                        const isLast = idx === sections.length - 1;
                        return (
                            <li
                                key={section.id}
                                className={`grouped-row ${section.is_active ? '' : 'is-muted'}`}
                                style={{ opacity: deletingId === section.id ? 0.5 : undefined }}
                            >
                                <span className="grouped-index">{idx + 1}</span>
                                <span className="grouped-icon"><Icon size={18} /></span>
                                <div className="grouped-main">
                                    <Link to={`/sections/edit/${section.id}`} className="grouped-title">{section.title}</Link>
                                    <span className="grouped-meta">
                                        {meta.label} · {describeSection(section)}
                                        {!section.is_active && <span className="badge">Masquée</span>}
                                    </span>
                                </div>
                                <div className="row-actions">
                                    {section.section_type === 'kids_banner' && (() => {
                                        const isOpen = decodeKidsBannerItems(section.item_ids).isOpen;
                                        return (
                                            <button
                                                type="button"
                                                className={`kids-toggle${isOpen ? ' is-on' : ''}`}
                                                aria-pressed={isOpen}
                                                aria-label="Page Enfants ouverte"
                                                title={isOpen ? 'Fermer la page Enfants' : 'Ouvrir la page Enfants'}
                                                disabled={togglingId === section.id}
                                                onClick={() => handleToggleKids(section)}
                                            >
                                                {isOpen ? 'Ouverte' : 'Bientôt'}
                                            </button>
                                        );
                                    })()}
                                    <button onClick={() => handleMove(idx, 'up')} disabled={isFirst} className="row-action" title="Monter" aria-label="Monter">
                                        <ArrowUp size={16} />
                                    </button>
                                    <button onClick={() => handleMove(idx, 'down')} disabled={isLast} className="row-action" title="Descendre" aria-label="Descendre">
                                        <ArrowDown size={16} />
                                    </button>
                                    <button
                                        onClick={() => handleToggleActive(section)}
                                        disabled={togglingId === section.id}
                                        className="row-action"
                                        title={section.is_active ? 'Masquer' : 'Afficher'}
                                        aria-label={section.is_active ? 'Masquer' : 'Afficher'}
                                    >
                                        {section.is_active ? <Eye size={16} /> : <EyeOff size={16} />}
                                    </button>
                                    <Link to={`/sections/edit/${section.id}`} className="row-action" title="Modifier" aria-label="Modifier">
                                        <Edit2 size={16} />
                                    </Link>
                                    <button
                                        onClick={() => handleDelete(section.id)}
                                        disabled={deletingId === section.id}
                                        className="row-action is-danger"
                                        title="Supprimer"
                                        aria-label="Supprimer"
                                    >
                                        <Trash2 size={16} />
                                    </button>
                                </div>
                            </li>
                        );
                    })}
                </ol>
            )}

            {!loading && (creating || editing) && (
                <SectionModal
                    key={editing?.id ?? 'create'}
                    section={editing}
                    sections={sections}
                    onClose={closeModal}
                    onSaved={async warning => {
                        closeModal();
                        await fetchSections();
                        if (warning) setNotice(warning);
                    }}
                />
            )}
        </div>
    );
}
