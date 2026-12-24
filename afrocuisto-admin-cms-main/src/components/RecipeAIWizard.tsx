/**
 * Générateur de recettes : l’administrateur choisit des sources réelles, l’IA rédige
 * la fiche à partir d’elles, puis chaque ingrédient et chaque étape est relu ici avant l’enregistrement.
 * Le travail avec l’IA est dans lib/recipeResearch.ts.
 */
import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Check, Edit2, Loader2, Save, Sparkles, X } from './SolarIcons';
import { aiService } from '../lib/ai';
import { confirmAction } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import { countChecks, findSources, plain, toRecipeFields, type FoundSource, type RecipeDraft, type RecipeSource, type ResearchRequest } from '../lib/recipeResearch';
import { SourcesPanel } from './recipe-ai/SourcesPanel';
import { RecipeReview } from './recipe-ai/RecipeReview';
import { Field, TextArea, TextInput } from './SectionContentEditor';
import { useModalFocus } from './useModalFocus';
import './content-editor.css';
import './sections/section-modal.css';
import './recipe-ai/recipe-ai.css';

interface Props {
    onClose: () => void;
    onSaved?: () => void;
}

type View = 'input' | 'working' | 'review' | 'done';
type Stage = 'read' | 'write' | 'review';
const STAGES: { id: Stage; label: string }[] = [
    { id: 'read', label: 'Lecture des sources' },
    { id: 'write', label: 'Rédaction de la fiche' },
    { id: 'review', label: 'Contrôle de chaque ingrédient et étape' },
];
const EXAMPLES = ['Ndolé', 'Jollof Rice', 'Gbegiri', 'Amiwo', 'Thiéboudienne', 'Atassi'];

export function RecipeAIWizard({ onClose, onSaved }: Props) {
    const navigate = useNavigate();
    const [view, setView] = useState<View>('input');
    const [stage, setStage] = useState<Stage>('read');
    const [error, setError] = useState('');
    const [saving, setSaving] = useState(false);
    const [savedId, setSavedId] = useState('');
    const [draft, setDraft] = useState<RecipeDraft | null>(null);

    const [dish, setDish] = useState('');
    const [region, setRegion] = useState('');
    const [notes, setNotes] = useState('');
    const [mode, setMode] = useState<ResearchRequest['mode']>('strict');
    const [detail, setDetail] = useState<ResearchRequest['detail']>('detailed');

    const [found, setFound] = useState<FoundSource[]>([]);
    const [picked, setPicked] = useState<string[]>([]);
    const [searchedFor, setSearchedFor] = useState('');
    const [searchFailed, setSearchFailed] = useState(false);
    const [attempt, setAttempt] = useState(0);
    const [links, setLinks] = useState<string[]>([]);
    const [pasted, setPasted] = useState('');
    const [catalogue, setCatalogue] = useState<{ id: string; name: string }[]>([]);
    const workRef = useRef<AbortController | null>(null);

    const cleanDish = dish.trim();
    const searching = cleanDish.length > 2 && searchedFor !== cleanDish;
    const twin = cleanDish && catalogue.find(r => plain(r.name) === plain(cleanDish));

    const close = async () => {
        if (saving) return;
        if (view === 'working' && !await confirmAction({ title: 'Arrêter la génération ?', message: 'La recette en cours sera perdue.', confirmLabel: 'Arrêter', cancelLabel: 'Continuer' })) return;
        if (view === 'review' && !await confirmAction({ title: 'Fermer sans enregistrer ?', message: 'La recette générée sera perdue.', confirmLabel: 'Fermer', cancelLabel: 'Continuer' })) return;
        workRef.current?.abort();
        onClose();
    };
    const dialogRef = useModalFocus(close);

    useEffect(() => {
        dialogRef.current?.querySelector<HTMLInputElement>('input')?.focus();
        supabaseAdmin.from('recipes').select('id, name').then(({ data }) => setCatalogue(data || []));
        return () => workRef.current?.abort();
    }, [dialogRef]);

    // Les pages libres se cherchent seules, une fois la frappe terminée.
    useEffect(() => {
        if (cleanDish.length < 3) return;
        const controller = new AbortController();
        const timer = setTimeout(async () => {
            let pages: FoundSource[] = [];
            let failed = false;
            try { pages = await findSources(cleanDish, controller.signal); } catch { failed = true; }
            if (controller.signal.aborted) return;
            setFound(pages);
            setPicked(pages.filter(p => p.match).slice(0, 3).map(p => p.id));
            setSearchFailed(failed);
            setSearchedFor(cleanDish);
        }, 800);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [cleanDish, attempt]);

    const shown = cleanDish.length > 2 && !searching ? found : [];

    const generate = async () => {
        if (!cleanDish || searching) return;
        const text = pasted.trim();
        const chosen: RecipeSource[] = [
            ...(text ? [{ id: 'pasted', kind: 'text' as const, title: 'Recette collée', site: 'Texte ajouté', text }] : []),
            ...shown.filter(s => picked.includes(s.id)),
        ];
        const noSource = chosen.length === 0 && links.length === 0;
        if (noSource && !await confirmAction({
            title: 'Générer sans source ?',
            message: 'L’IA écrira de mémoire et peut se tromper : tout sera marqué « à vérifier ». Pour une recette fiable, ajoutez un lien ou collez une recette.',
            confirmLabel: 'Générer quand même', cancelLabel: 'Ajouter une source',
        })) return;

        const controller = new AbortController();
        workRef.current = controller;
        const { signal } = controller;
        setError('');
        setStage('read');
        setView('working');
        try {
            const read = await Promise.allSettled(links.map(url => aiService.readRecipeLink(url, cleanDish, signal)));
            signal.throwIfAborted();
            const pages = read.flatMap(r => (r.status === 'fulfilled' ? [r.value] : []));
            const unread = read.flatMap(r => (r.status === 'rejected' ? [(r.reason as Error).message] : []));
            const sources = [...pages, ...chosen];
            if (!noSource && sources.length === 0) throw new Error(`${unread.join(' ')} Essayez un autre lien ou collez le texte de la recette.`);
            const next = await aiService.writeRecipe(
                { dish: cleanDish, region: region.trim(), notes: notes.trim(), mode: noSource ? 'complete' : mode, detail },
                sources, setStage, signal,
            );
            setDraft({ ...next, warnings: [...unread.map(m => `Source non utilisée. ${m}`), ...next.warnings] });
            setView('review');
        } catch (err) {
            if (signal.aborted) return;
            setError((err as Error).message || 'La génération a échoué. Réessayez.');
            setView('input');
        }
    };

    const save = async () => {
        if (!draft) return;
        const fields = toRecipeFields(draft);
        if (!fields.name || !fields.category || fields.ingredients.length === 0 || fields.steps.length === 0) {
            setError('Il faut au moins un nom, une catégorie, un ingrédient et une étape.');
            return;
        }
        const left = countChecks(draft);
        if (left > 0 && !await confirmAction({
            title: `Enregistrer avec ${left} élément${left > 1 ? 's' : ''} à vérifier ?`,
            message: 'La recette sera visible dans l’app avec ces informations non confirmées.',
            confirmLabel: 'Enregistrer', cancelLabel: 'Vérifier d’abord', danger: true,
        })) return;
        setSaving(true);
        setError('');
        const id = `rec_${Date.now()}`;
        const { ingredients, steps, ...rest } = fields;
        const { prep_steps: _prep, cook_steps: _cook, ...columns } = rest;
        void _prep; void _cook;
        const { error: failed } = await supabaseAdmin.from('recipes').insert([{ id, origine_humaine: '', ...columns, ingredients, steps }]);
        setSaving(false);
        if (failed) { setError(`Enregistrement impossible : ${failed.message}`); return; }
        setSavedId(id);
        setView('done');
        onSaved?.();
    };

    const openInForm = () => {
        if (!draft) return;
        sessionStorage.setItem('ai_recipe_prefill', JSON.stringify(toRecipeFields(draft)));
        navigate('/recipes/create');
    };

    const restart = () => {
        setDish(''); setRegion(''); setNotes(''); setLinks([]); setPasted(''); setFound([]); setPicked([]);
        setSearchedFor(''); setDraft(null); setError(''); setView('input');
    };

    const backToInput = async () => {
        if (await confirmAction({ title: 'Modifier la demande ?', message: 'Une nouvelle génération remplacera cette fiche et vos corrections.', confirmLabel: 'Modifier', cancelLabel: 'Rester ici' })) {
            setError('');
            setView('input');
        }
    };

    const stageIndex = STAGES.findIndex(s => s.id === stage);

    return createPortal(
        <div className="modal-overlay sm-overlay" onMouseDown={e => { if (e.target === e.currentTarget) close(); }}>
            <div ref={dialogRef} className="modal-content sm-dialog ra-dialog" role="dialog" aria-modal="true" aria-labelledby="recipe-ai-title" tabIndex={-1}>
                <header className="sm-head">
                    <span className="sm-head-icon"><Sparkles size={20} /></span>
                    <div className="sm-head-text">
                        <h2 id="recipe-ai-title">{view === 'review' && draft ? draft.name || 'Recette générée' : 'Générer une recette'}</h2>
                        <p>{view === 'review' ? 'Relisez, corrigez, puis enregistrez.' : 'À partir de recettes réelles, avec leurs sources.'}</p>
                    </div>
                    <button type="button" className="btn-icon" onClick={close} aria-label="Fermer"><X size={18} /></button>
                </header>

                <div className="sm-body">
                    {view === 'input' && (
                        <form id="recipe-ai-form" onSubmit={e => { e.preventDefault(); generate(); }} noValidate>
                            <section className="sm-panel">
                                <div className="ce-grid">
                                    <Field label="Nom du plat">
                                        <TextInput value={dish} placeholder="Ex. : Ndolé" onChange={setDish} />
                                    </Field>
                                    <Field label="Pays ou région (facultatif)">
                                        <TextInput value={region} placeholder="Ex. : Cameroun" onChange={setRegion} />
                                    </Field>
                                </div>
                                {!cleanDish && (
                                    <div className="ce-chips" aria-label="Exemples">
                                        {EXAMPLES.map(name => <button key={name} type="button" className="ce-chip" onClick={() => setDish(name)}>{name}</button>)}
                                    </div>
                                )}
                                {twin && <p className="ra-note">« {twin.name} » existe déjà dans le catalogue. <Link to={`/recipes/edit/${twin.id}`}>Ouvrir la recette</Link></p>}
                            </section>

                            <SourcesPanel
                                dish={cleanDish} region={region.trim()} found={shown} searching={searching} searchFailed={searchFailed && !searching}
                                picked={picked} links={links} pasted={pasted}
                                onPicked={setPicked} onLinks={setLinks} onPasted={setPasted}
                                onRetry={() => { setSearchedFor(''); setAttempt(n => n + 1); }}
                            />

                            <section className="sm-panel">
                                <Choice
                                    label="Informations manquantes"
                                    hint={mode === 'strict' ? 'Laissées vides : rien n’est ajouté aux sources.' : 'Complétées par l’IA et marquées « à vérifier ».'}
                                    value={mode} onChange={setMode}
                                    options={[{ value: 'strict', label: 'Laisser vide' }, { value: 'complete', label: 'Compléter' }]}
                                />
                                <Choice
                                    label="Étapes"
                                    hint={detail === 'detailed' ? 'Geste, durée, feu et signe de réussite.' : 'Une ou deux phrases par étape.'}
                                    value={detail} onChange={setDetail}
                                    options={[{ value: 'detailed', label: 'Détaillées' }, { value: 'short', label: 'Courtes' }]}
                                />
                                <Field label="Précisions (facultatif)" wide>
                                    <TextArea value={notes} rows={2} placeholder="Ex. : la version béninoise avec du crabe" onChange={setNotes} />
                                </Field>
                            </section>
                        </form>
                    )}

                    {view === 'working' && (
                        <div className="ra-progress" role="status">
                            <h3>{cleanDish}</h3>
                            <ol>
                                {STAGES.map(({ id, label }, i) => (
                                    <li key={id} className={i < stageIndex ? 'is-done' : i === stageIndex ? 'is-now' : undefined}>
                                        <span>{i < stageIndex ? <Check size={14} /> : i === stageIndex ? <Loader2 size={14} className="animate-spin" /> : null}</span>
                                        {label}
                                    </li>
                                ))}
                            </ol>
                        </div>
                    )}

                    {view === 'review' && draft && <RecipeReview draft={draft} onChange={setDraft} />}

                    {view === 'done' && draft && (
                        <div className="ra-done">
                            <span><Check size={26} /></span>
                            <h3>{draft.name} est dans le catalogue</h3>
                            <p>Il lui manque une photo.</p>
                        </div>
                    )}
                </div>

                <footer className="sm-foot">
                    {error && <p className="sm-error" role="alert">{error}</p>}
                    <div className="sm-foot-actions">
                        {view === 'input' && <>
                            <button type="button" className="btn btn-secondary" onClick={close}>Annuler</button>
                            <button type="submit" form="recipe-ai-form" className="btn btn-primary" disabled={!cleanDish || searching}><Sparkles size={16} /> Générer la recette</button>
                        </>}
                        {view === 'working' && <button type="button" className="btn btn-secondary" onClick={() => { workRef.current?.abort(); setView('input'); }}>Arrêter</button>}
                        {view === 'review' && <>
                            <button type="button" className="btn btn-secondary" onClick={backToInput} disabled={saving}><ArrowLeft size={15} /> Demande</button>
                            <button type="button" className="btn btn-secondary" onClick={openInForm} disabled={saving}><Edit2 size={15} /> Formulaire complet</button>
                            <button type="button" className="btn btn-primary" onClick={save} disabled={saving}><Save size={15} /> {saving ? 'Enregistrement…' : 'Enregistrer'}</button>
                        </>}
                        {view === 'done' && <>
                            <button type="button" className="btn btn-secondary" onClick={restart}>Autre recette</button>
                            <button type="button" className="btn btn-primary" onClick={() => navigate(`/recipes/edit/${savedId}`)}>Ajouter une photo</button>
                        </>}
                    </div>
                </footer>
            </div>
        </div>,
        document.body,
    );
}

function Choice<T extends string>({ label, hint, value, options, onChange }: {
    label: string; hint: string; value: T; options: { value: T; label: string }[]; onChange: (value: T) => void;
}) {
    return (
        <div className="ra-option" role="group" aria-label={label}>
            <div><strong>{label}</strong><small>{hint}</small></div>
            <div className="segmented">
                {options.map(option => (
                    <button key={option.value} type="button" aria-pressed={value === option.value} className={`segmented-item ${value === option.value ? 'is-active' : ''}`} onClick={() => onChange(option.value)}>{option.label}</button>
                ))}
            </div>
        </div>
    );
}
