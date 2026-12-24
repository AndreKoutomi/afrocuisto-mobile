import { useState, type ReactNode } from 'react';
import { AlertCircle, ArrowDown, ArrowUp, Check, CheckCircle2, ExternalLink, Plus, Trash2 } from '../SolarIcons';
import { AdminSelect } from '../AdminSelect';
import { Field, TextArea, TextInput } from '../SectionContentEditor';
import { CATEGORIES } from '../../pages/RecipeForm';
import { countChecks, newKey, type DraftIngredient, type DraftStep, type RecipeDraft, type TextField } from '../../lib/recipeResearch';

type Tab = 'sheet' | 'ingredients' | 'steps' | 'sources';
const DIFFICULTIES = ['Facile', 'Moyen', 'Difficile'].map(value => ({ value, label: value }));

export function RecipeReview({ draft, onChange }: { draft: RecipeDraft; onChange: (draft: RecipeDraft) => void }) {
    const [tab, setTab] = useState<Tab>('ingredients');
    const total = countChecks(draft);
    const checks = {
        sheet: Object.keys(draft.fieldChecks).length,
        ingredients: draft.ingredients.filter(i => i.check).length,
        steps: draft.steps.filter(s => s.check).length,
        sources: 0,
    };
    const tabs: { id: Tab; label: string }[] = [
        { id: 'ingredients', label: `Ingrédients (${draft.ingredients.length})` },
        { id: 'steps', label: `Étapes (${draft.steps.length})` },
        { id: 'sheet', label: 'Fiche' },
        { id: 'sources', label: `Sources (${draft.sources.length})` },
    ];

    const clearCheck = (field: TextField) => {
        const next = { ...draft.fieldChecks };
        delete next[field];
        return next;
    };
    const setField = (field: TextField, value: string) => onChange({ ...draft, [field]: value, fieldChecks: clearCheck(field) });
    const setIngredient = (key: string, patch: Partial<DraftIngredient>) =>
        onChange({ ...draft, ingredients: draft.ingredients.map(i => (i.key === key ? { ...i, ...patch } : i)) });
    const setStep = (key: string, patch: Partial<DraftStep>) =>
        onChange({ ...draft, steps: draft.steps.map(s => (s.key === key ? { ...s, ...patch } : s)) });
    const moveStep = (step: DraftStep, by: -1 | 1) => {
        const steps = [...draft.steps];
        const from = steps.indexOf(step);
        const to = from + by;
        if (steps[to]?.phase !== step.phase) return;
        [steps[from], steps[to]] = [steps[to], steps[from]];
        onChange({ ...draft, steps });
    };
    const addStep = (phase: DraftStep['phase']) => {
        const step: DraftStep = { key: newKey(), phase, title: '', description: '', sources: [], quote: '', check: null };
        const prep = draft.steps.filter(s => s.phase === 'prep');
        const cook = draft.steps.filter(s => s.phase === 'cook');
        onChange({ ...draft, steps: phase === 'prep' ? [...prep, step, ...cook] : [...prep, ...cook, step] });
    };

    const field = (name: TextField, label: string, wide = false, long = false): ReactNode => (
        <div className={wide ? 'sm-wide' : undefined}>
            <Field label={label}>
                {long
                    ? <TextArea value={draft[name]} onChange={v => setField(name, v)} />
                    : <TextInput value={draft[name]} onChange={v => setField(name, v)} />}
            </Field>
            <FieldCheck reason={draft.fieldChecks[name]} onConfirm={() => onChange({ ...draft, fieldChecks: clearCheck(name) })} />
        </div>
    );
    const proof = (item: DraftIngredient | DraftStep, onConfirm: () => void) => item.check
        ? <FieldCheck reason={item.check} onConfirm={onConfirm} />
        : item.quote ? <p className="ra-proof" title={`« ${item.quote} »`}><CheckCircle2 size={14} /> {draft.sources[item.sources[0]]?.title} <span>« {item.quote} »</span></p> : null;

    return (
        <div className="ra-review">
            <div className={`ra-summary ${total ? 'is-check' : ''}`} role="status">
                {total ? <AlertCircle size={18} /> : <CheckCircle2 size={18} />}
                <div>
                    <strong>{total ? `${total} élément${total > 1 ? 's' : ''} à vérifier` : draft.sources.length ? 'Tout est appuyé par les sources ou confirmé' : 'Tout est confirmé'}</strong>
                    {draft.warnings.length > 0 && <ul>{draft.warnings.map(w => <li key={w}>{w}</li>)}</ul>}
                </div>
            </div>

            <div className="segmented ra-tabs" role="tablist" aria-label="Parties de la recette">
                {tabs.map(({ id, label }) => (
                    <button key={id} type="button" role="tab" aria-selected={tab === id} className={`segmented-item ${tab === id ? 'is-active' : ''}`} onClick={() => setTab(id)}>
                        {label}{checks[id] > 0 && <em aria-label={`${checks[id]} à vérifier`}>{checks[id]}</em>}
                    </button>
                ))}
            </div>

            {tab === 'ingredients' && (
                <div className="ra-list">
                    <p className="ce-hint">Quantités pour 4 personnes : l’app les recalcule quand on change le nombre de portions.</p>
                    {draft.ingredients.map(item => (
                        <div key={item.key} className={`ra-item ${item.check ? 'is-check' : ''}`}>
                            <div className="ra-ingredient">
                                <input className="form-control" aria-label="Ingrédient" placeholder="Ingrédient" value={item.name} onChange={e => setIngredient(item.key, { name: e.target.value })} />
                                <input className="form-control" aria-label={`Quantité de ${item.name}`} placeholder="Qté" value={item.amount} onChange={e => setIngredient(item.key, { amount: e.target.value })} />
                                <input className="form-control" aria-label={`Unité de ${item.name}`} placeholder="Unité" value={item.unit} onChange={e => setIngredient(item.key, { unit: e.target.value })} />
                                <button type="button" className={`ce-chip ${item.isOptional ? 'is-active' : ''}`} aria-pressed={item.isOptional} onClick={() => setIngredient(item.key, { isOptional: !item.isOptional })}>Facultatif</button>
                                <button type="button" className="btn-icon" aria-label={`Retirer ${item.name}`} onClick={() => onChange({ ...draft, ingredients: draft.ingredients.filter(i => i !== item) })}><Trash2 size={15} /></button>
                            </div>
                            {proof(item, () => setIngredient(item.key, { check: null }))}
                        </div>
                    ))}
                    <button type="button" className="btn btn-secondary ce-add" onClick={() => onChange({ ...draft, ingredients: [...draft.ingredients, { key: newKey(), name: '', amount: '', unit: '', isOptional: false, substitute: '', sources: [], quote: '', check: null }] })}><Plus size={15} /> Ajouter un ingrédient</button>
                </div>
            )}

            {tab === 'steps' && (['prep', 'cook'] as const).map(phase => {
                const steps = draft.steps.filter(s => s.phase === phase);
                return (
                    <div key={phase} className="ra-list">
                        <h3>{phase === 'prep' ? 'Préparation' : 'Cuisson'}</h3>
                        {steps.map((step, i) => (
                            <div key={step.key} className={`ra-item ${step.check ? 'is-check' : ''}`}>
                                <div className="ra-step-head">
                                    <span className="ce-item-index">{i + 1}</span>
                                    <input className="form-control" aria-label={`Titre de l’étape ${i + 1}`} placeholder="Titre" value={step.title} onChange={e => setStep(step.key, { title: e.target.value })} />
                                    <button type="button" className="btn-icon" aria-label="Monter l’étape" disabled={i === 0} onClick={() => moveStep(step, -1)}><ArrowUp size={15} /></button>
                                    <button type="button" className="btn-icon" aria-label="Descendre l’étape" disabled={i === steps.length - 1} onClick={() => moveStep(step, 1)}><ArrowDown size={15} /></button>
                                    <button type="button" className="btn-icon" aria-label="Retirer l’étape" onClick={() => onChange({ ...draft, steps: draft.steps.filter(s => s !== step) })}><Trash2 size={15} /></button>
                                </div>
                                <textarea className="form-control" rows={2} aria-label={`Description de l’étape ${i + 1}`} value={step.description} onChange={e => setStep(step.key, { description: e.target.value })} />
                                {proof(step, () => setStep(step.key, { check: null }))}
                            </div>
                        ))}
                        {steps.length === 0 && <p className="ce-hint">Aucune étape.</p>}
                        <button type="button" className="btn btn-secondary ce-add" onClick={() => addStep(phase)}><Plus size={15} /> Ajouter une étape</button>
                    </div>
                );
            })}

            {tab === 'sheet' && (
                <div className="ce-grid">
                    {field('name', 'Nom du plat')}
                    {field('alias', 'Nom local')}
                    {field('region', 'Pays ou région')}
                    <div>
                        <Field label="Catégorie">
                            <AdminSelect ariaLabel="Catégorie" value={draft.category} onChange={v => setField('category', v)} options={[{ value: '', label: 'Choisir…' }, ...CATEGORIES]} />
                        </Field>
                        <FieldCheck reason={draft.fieldChecks.category} />
                    </div>
                    <Field label="Difficulté">
                        <AdminSelect ariaLabel="Difficulté" value={draft.difficulty} onChange={v => setField('difficulty', v)} options={DIFFICULTIES} />
                    </Field>
                    {field('type', 'Type de plat')}
                    {field('prep_time', 'Temps de préparation')}
                    {field('cook_time', 'Temps de cuisson')}
                    {field('style', 'Style de cuisson')}
                    {field('base', 'Ingrédient de base')}
                    {field('description', 'Description', true, true)}
                    {field('technique_title', 'Technique clé', true)}
                    {field('technique_description', 'Explication de la technique', true, true)}
                    {field('benefits', 'Bienfaits', true, true)}
                </div>
            )}

            {tab === 'sources' && (draft.sources.length === 0
                ? <p className="ra-note">Recette écrite sans source : l’IA a utilisé sa mémoire.</p>
                : (
                    <div className="ce-list">
                        {draft.sources.map(source => (
                            <details key={source.id} className="ce-item">
                                <summary>
                                    <span className="ce-item-title">{source.title}</span>
                                    {source.url && <a className="btn-icon" href={source.url} target="_blank" rel="noreferrer" aria-label={`Ouvrir ${source.title}`}><ExternalLink size={15} /></a>}
                                </summary>
                                <p className="ra-source-body">{source.text}</p>
                            </details>
                        ))}
                    </div>
                ))}
        </div>
    );
}

function FieldCheck({ reason, onConfirm }: { reason?: string; onConfirm?: () => void }) {
    if (!reason) return null;
    return (
        <div className="ra-reason">
            <AlertCircle size={14} /><span>{reason}</span>
            {onConfirm && <button type="button" onClick={onConfirm}><Check size={13} /> C’est correct</button>}
        </div>
    );
}
