import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { supabaseAdmin } from '../../lib/supabase';
import { confirmAction } from '../../lib/dialogs';
import { useModalFocus } from '../useModalFocus';
import { AdminSelect } from '../AdminSelect';
import { getAppSectionTypeMeta } from '../../lib/sectionTypes';
import { CATEGORY_ENTRIES, ensureHomeLayoutMarker, isSmartSection } from '../../lib/smartSections';
import {
    DEFAULT_TITLES, FIXED_PLACE, TYPE_GROUPS, contentOf, draftFromSection, emptyDraft, hasTitle, isRecipeList,
    pickRule, sectionPayload, validateDraft,
} from '../../lib/sectionForm';
import type { HomeSectionRow, SectionDraft } from '../../lib/sectionForm';
import { Field, SectionContentEditor, TextInput, Toggle } from '../SectionContentEditor';
import { SmartSectionEditor } from '../SmartSectionEditor';
import { TitleStyleEditor } from '../TitleStyleEditor';
import { ArrowLeft, X } from '../SolarIcons';
import { CategoriesEditor } from './CategoriesEditor';
import { KidsBannerEditor } from './KidsBannerEditor';
import { RecipePicker } from './RecipePicker';
import type { RecipeSummary } from './RecipePicker';
import './section-modal.css';

/** Mots par lesquels l’app range une recette dans l’une des six catégories de base. */
const BASE_WORDS = ['sauce', 'potage', 'pâte', 'pate', 'céréale', 'grillade', 'viande', 'boisson', 'cocktail', 'jus', 'poisson', 'végét', 'veget'];

interface Props {
    /** Section à modifier, ou null pour en créer une. */
    section: HomeSectionRow | null;
    /** Sections de l’accueil, dans l’ordre. */
    sections: HomeSectionRow[];
    onClose: () => void;
    onSaved: (warning?: string) => void;
}

export function SectionModal({ section, sections, onClose, onSaved }: Props) {
    const others = sections.filter(s => s.id !== section?.id);
    const startPosition = section ? sections.findIndex(s => s.id === section.id) : others.length;
    const [initial] = useState<SectionDraft>(() => (section ? draftFromSection(section, startPosition) : emptyDraft(startPosition)));
    /** Dernier état sans saisie de l’utilisateur : choisir un type ne compte pas comme une modification. */
    const [baseline, setBaseline] = useState(initial);
    const [draft, setDraft] = useState(initial);
    const [choosing, setChoosing] = useState(!section);
    const [recipes, setRecipes] = useState<RecipeSummary[]>([]);
    const [loadingRecipes, setLoadingRecipes] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState('');

    const set = (patch: Partial<SectionDraft>) => { setDraft(prev => ({ ...prev, ...patch })); setError(''); };
    const dirty = JSON.stringify(draft) !== JSON.stringify(baseline);
    const close = async () => {
        if (saving) return;
        if (!dirty || await confirmAction({
            title: 'Fermer sans enregistrer ?',
            message: section ? 'Vos modifications seront perdues.' : 'Cette section ne sera pas créée.',
            confirmLabel: 'Fermer',
            cancelLabel: 'Continuer',
        })) onClose();
    };
    const dialogRef = useModalFocus(close);

    useEffect(() => {
        supabaseAdmin.from('recipes').select('id, name, category, image, region, prep_time').order('name')
            .then(({ data, error: failed }) => {
                if (failed) setError('Recettes introuvables : ' + failed.message);
                setRecipes((data as RecipeSummary[]) || []);
                setLoadingRecipes(false);
            });
    }, []);

    const { type } = draft;
    const meta = getAppSectionTypeMeta(type);
    const Icon = meta.icon;
    const rule = pickRule(draft);
    const smart = isSmartSection(type);
    const titleHidden = smart && !draft.smart.showTitle;
    const extraCategories = [...new Set(recipes.map(r => (r.category || '').trim()).filter(Boolean))].filter(name => {
        const lower = name.toLowerCase();
        return !BASE_WORDS.some(word => lower.includes(word)) && !CATEGORY_ENTRIES.some(c => c.label.toLowerCase() === lower);
    });

    const chooseType = (next: string) => {
        // Le carrousel va en tête ; en le quittant, la place redevient celle de départ.
        const hero = next === 'carousel_hero';
        const position = section || hero === (type === 'carousel_hero') ? draft.position : hero ? 0 : startPosition;
        if (!section && !dirty) setBaseline({ ...draft, type: next, position });
        set({ type: next, position });
        setChoosing(false);
    };

    const save = async (e: React.FormEvent) => {
        e.preventDefault();
        const problem = validateDraft(draft);
        if (problem) { setError(problem); return; }
        setSaving(true);
        setError('');
        try {
            const moved = !section || draft.position !== startPosition;
            const payload = { ...sectionPayload(draft), order_index: moved ? draft.position : section.order_index };
            const { error: failed } = section
                ? await supabaseAdmin.from('home_sections').update(payload).eq('id', section.id)
                : await supabaseAdmin.from('home_sections').insert([payload]);
            if (failed) throw failed;
            // À partir d’ici la section existe : une erreur ne doit pas inviter à l’enregistrer deux fois.
            let warning: string | undefined;
            try {
                if (moved) {
                    const results = await Promise.all(others.flatMap((s, i) => {
                        const order_index = i < draft.position ? i : i + 1;
                        return s.order_index === order_index ? [] : [supabaseAdmin.from('home_sections').update({ order_index }).eq('id', s.id)];
                    }));
                    const bad = results.find(r => r.error);
                    if (bad?.error) throw bad.error;
                }
                if (smart) await ensureHomeLayoutMarker();
            } catch (err) {
                warning = 'Section enregistrée, mais l’ordre de l’accueil n’a pas pu être mis à jour : ' + (err as Error).message;
            }
            onSaved(warning);
        } catch (err) {
            setError('Enregistrement impossible : ' + (err as Error).message);
            setSaving(false);
        }
    };

    return createPortal(
        <div className="modal-overlay sm-overlay" onMouseDown={e => { if (e.target === e.currentTarget) close(); }}>
            <div ref={dialogRef} className="modal-content sm-dialog" role="dialog" aria-modal="true" aria-labelledby="section-modal-title" tabIndex={-1}>
                <header className="sm-head">
                    {!choosing && <span className="sm-head-icon"><Icon size={20} /></span>}
                    <div className="sm-head-text">
                        <h2 id="section-modal-title">{section ? 'Modifier la section' : choosing ? 'Quelle section ajouter ?' : 'Nouvelle section'}</h2>
                        {!choosing && (
                            <p>{meta.label} <button type="button" onClick={() => setChoosing(true)}>Changer de type</button></p>
                        )}
                    </div>
                    {choosing && type && (
                        <button type="button" className="btn btn-secondary" onClick={() => setChoosing(false)}><ArrowLeft size={15} /> Retour</button>
                    )}
                    <button type="button" className="btn-icon" onClick={close} aria-label="Fermer"><X size={18} /></button>
                </header>

                {choosing ? (
                    <div className="sm-body">
                        {TYPE_GROUPS.map(group => (
                            <section key={group.label} className="sm-types">
                                <h3>{group.label}</h3>
                                <div className="sm-types-grid">
                                    {group.types.map(value => {
                                        const spec = getAppSectionTypeMeta(value);
                                        const TypeIcon = spec.icon;
                                        const used = others.some(s => s.section_type === value);
                                        return (
                                            <button key={value} type="button" className={`sm-type ${value === type ? 'is-active' : ''}`} onClick={() => chooseType(value)}>
                                                <span className="sm-head-icon"><TypeIcon size={19} /></span>
                                                <span>
                                                    <strong>{spec.label}</strong>
                                                    <small>{spec.description}</small>
                                                    {used && <em>Déjà utilisé</em>}
                                                </span>
                                            </button>
                                        );
                                    })}
                                </div>
                            </section>
                        ))}
                    </div>
                ) : (
                    <form id="section-form" className="sm-body" onSubmit={save} noValidate>
                        <section className="sm-panel">
                            <p className="sm-intro">{meta.description}</p>
                            <div className="ce-grid">
                                {hasTitle(type) && (
                                    <Field label={type === 'title' ? 'Titre' : 'Titre dans l’app'} hint={titleHidden ? 'Masqué : il sert seulement à la reconnaître ici.' : undefined} wide={!!FIXED_PLACE[type]}>
                                        <TextInput value={draft.title} placeholder={DEFAULT_TITLES[type] || 'Ex. : Plats populaires du Bénin'} onChange={title => set({ title })} />
                                    </Field>
                                )}
                                {FIXED_PLACE[type] ? <p className="ce-hint sm-wide">{FIXED_PLACE[type]}</p> : (
                                    <Field label="Place dans l’accueil">
                                        <AdminSelect
                                            ariaLabel="Place dans l’accueil"
                                            value={String(draft.position)}
                                            onChange={position => set({ position: Number(position) })}
                                            options={[
                                                { value: '0', label: 'En premier' },
                                                ...others.map((s, i) => ({ value: String(i + 1), label: `Après « ${s.title || getAppSectionTypeMeta(s.section_type).label} »` })),
                                            ]}
                                        />
                                    </Field>
                                )}
                                {smart && (
                                    <div className="sm-wide">
                                        <Toggle checked={draft.smart.showTitle} label="Afficher le titre dans l’app" onChange={showTitle => set({ smart: { ...draft.smart, showTitle } })} />
                                    </div>
                                )}
                            </div>
                        </section>

                        {type === 'title' && <TitleStyleEditor title={draft.title} value={draft.titleStyle} onChange={titleStyle => set({ titleStyle })} />}
                        {type === 'kids_banner' && <KidsBannerEditor title={draft.title} value={draft.kids} onChange={kids => set({ kids })} />}
                        {type === 'categories' && <CategoriesEditor value={draft.categories} suggestions={extraCategories} onChange={categories => set({ categories })} />}
                        {smart && !(type === 'top_ranked' && draft.manual) && (
                            <SmartSectionEditor type={type} value={draft.smart} extraCategories={extraCategories} onChange={next => set({ smart: next })} />
                        )}
                        {(isRecipeList(type) || ['daily_menu', 'terroir_atlas', 'chef_secrets', 'weekly_challenge'].includes(type)) && (
                            <SectionContentEditor
                                type={type}
                                value={contentOf(draft)}
                                recipes={recipes}
                                manual={draft.manual}
                                onChange={next => set({ content: { ...draft.content, [type]: next } })}
                            />
                        )}
                        {rule && (
                            <RecipePicker
                                rule={rule}
                                manual={draft.manual}
                                picked={draft.picked}
                                recipes={recipes}
                                loading={loadingRecipes}
                                onManual={manual => set({ manual })}
                                onPicked={picked => set({ picked })}
                            />
                        )}
                    </form>
                )}

                {!choosing && (
                    <footer className="sm-foot">
                        <Toggle checked={draft.isActive} label="Visible dans l’app" onChange={isActive => set({ isActive })} />
                        {error && <p className="sm-error" role="alert">{error}</p>}
                        <div className="sm-foot-actions">
                            <button type="button" className="btn btn-secondary" onClick={close} disabled={saving}>Annuler</button>
                            <button type="submit" form="section-form" className="btn btn-primary" disabled={saving || (!!section && !dirty)}>
                                {saving ? 'Enregistrement…' : section ? 'Enregistrer' : 'Créer la section'}
                            </button>
                        </div>
                    </footer>
                )}
            </div>
        </div>,
        document.body,
    );
}
