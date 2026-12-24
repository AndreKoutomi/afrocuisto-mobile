import { useState } from 'react';
import type { ReactNode } from 'react';
import { ArrowDown, ArrowUp, Plus, Trash2 } from './SolarIcons';
import { AdminSelect } from './AdminSelect';
import { ImageField } from './sections/ImageField';
import {
    DEFAULT_DAILY_MENU, EMPTY_CHEF_SECRET, EMPTY_DAILY_MENU_ITEM, EMPTY_TERROIR,
} from '../lib/appContent';
import type {
    ChefSecretsContent, DailyMenuContent, RecipeListContent, TerroirContent, WeeklyChallengeContent,
} from '../lib/appContent';
import './content-editor.css';

export interface RecipeOption {
    id: string;
    name: string;
}

/* ── Petits champs ───────────────────────────────────────────────────── */

export function Field({ label, hint, children, wide }: { label: string; hint?: string; children: ReactNode; wide?: boolean }) {
    return (
        <label className={`ce-field ${wide ? 'is-wide' : ''}`}>
            <span className="ce-label">{label}</span>
            {children}
            {hint && <span className="ce-hint">{hint}</span>}
        </label>
    );
}

export function TextInput({ value, onChange, placeholder }: { value: string; onChange: (v: string) => void; placeholder?: string }) {
    return <input className="form-control" value={value} placeholder={placeholder} onChange={e => onChange(e.target.value)} />;
}

export function TextArea({ value, onChange, placeholder, rows = 3 }: { value: string; onChange: (v: string) => void; placeholder?: string; rows?: number }) {
    return <textarea className="form-control" rows={rows} value={value} placeholder={placeholder} onChange={e => onChange(e.target.value)} />;
}

export function NumberInput({ value, onChange, min = 0, max }: { value: number; onChange: (v: number) => void; min?: number; max?: number }) {
    return (
        <input
            className="form-control"
            type="number"
            min={min}
            max={max}
            value={value}
            onChange={e => onChange(Number(e.target.value) || 0)}
        />
    );
}

export function Toggle({ checked, onChange, label, hint }: { checked: boolean; onChange: (v: boolean) => void; label: string; hint?: string }) {
    return (
        <label className="ce-toggle">
            <input type="checkbox" checked={checked} onChange={e => onChange(e.target.checked)} />
            <span className="ce-toggle-track" aria-hidden="true"><span /></span>
            <span className="ce-toggle-text">
                <span>{label}</span>
                {hint && <small>{hint}</small>}
            </span>
        </label>
    );
}

export function RecipeSelect({ value, onChange, recipes, emptyLabel = 'Aucune' }: {
    value: string; onChange: (v: string) => void; recipes: RecipeOption[]; emptyLabel?: string;
}) {
    const known = !value || recipes.some(r => r.id === value);
    return (
        <AdminSelect
            ariaLabel="Recette"
            value={value}
            onChange={onChange}
            options={[
                { value: '', label: emptyLabel },
                ...(known ? [] : [{ value, label: `${value} (introuvable)` }]),
                ...recipes.map(r => ({ value: r.id, label: r.name })),
            ]}
        />
    );
}

/* ── Liste d’éléments réordonnables ──────────────────────────────────── */

function ItemList<T>({ items, onChange, empty, make, title, render, max = 12 }: {
    items: T[];
    onChange: (next: T[]) => void;
    empty: T;
    make?: () => T;
    title: (item: T, index: number) => string;
    render: (item: T, set: (patch: Partial<T>) => void) => ReactNode;
    max?: number;
}) {
    /** Un élément qu’on vient d’ajouter s’ouvre tout de suite. */
    const [added, setAdded] = useState(-1);
    const update = (index: number, patch: Partial<T>) =>
        onChange(items.map((item, i) => (i === index ? { ...item, ...patch } : item)));
    const move = (index: number, step: number) => {
        const next = [...items];
        const [moved] = next.splice(index, 1);
        next.splice(index + step, 0, moved);
        setAdded(-1);
        onChange(next);
    };
    return (
        <div className="ce-list">
            {items.map((item, index) => (
                <details key={index} className="ce-item" open={items.length <= 2 || index === added}>
                    <summary>
                        <span className="ce-item-index">{index + 1}</span>
                        <span className="ce-item-title">{title(item, index) || 'Sans titre'}</span>
                        <span className="ce-item-actions" onClick={e => e.preventDefault()}>
                            <button type="button" className="row-action" disabled={index === 0} onClick={() => move(index, -1)} aria-label="Monter"><ArrowUp size={15} /></button>
                            <button type="button" className="row-action" disabled={index === items.length - 1} onClick={() => move(index, 1)} aria-label="Descendre"><ArrowDown size={15} /></button>
                            <button type="button" className="row-action is-danger" onClick={() => { setAdded(-1); onChange(items.filter((_, i) => i !== index)); }} aria-label="Supprimer"><Trash2 size={15} /></button>
                        </span>
                    </summary>
                    <div className="ce-grid">{render(item, patch => update(index, patch))}</div>
                </details>
            ))}
            {items.length < max && (
                <button type="button" className="btn btn-secondary ce-add" onClick={() => { setAdded(items.length); onChange([...items, make ? make() : { ...empty }]); }}>
                    <Plus size={15} /> Ajouter
                </button>
            )}
        </div>
    );
}

/* ── Éditeurs par type de section ────────────────────────────────────── */

interface Props {
    type: string;
    value: unknown;
    recipes: RecipeOption[];
    /** Recettes choisies à la main : leur nombre suit la sélection. */
    manual?: boolean;
    onChange: (next: unknown) => void;
}

const SPECIAL = ['daily_menu', 'terroir_atlas', 'chef_secrets', 'weekly_challenge'];

export function SectionContentEditor({ type, value, recipes, manual = false, onChange }: Props) {
    return (
        <section className="ce-panel">
            <header className="ce-panel-head">
                <h3>{SPECIAL.includes(type) ? 'Contenu affiché' : 'Affichage'}</h3>
                {SPECIAL.includes(type) && <p>Un champ vide garde le texte prévu par l’app.</p>}
            </header>
            {type === 'daily_menu' && <DailyMenuEditor value={value as DailyMenuContent} recipes={recipes} onChange={onChange} />}
            {type === 'terroir_atlas' && <TerroirEditor value={value as TerroirContent} onChange={onChange} />}
            {type === 'chef_secrets' && <ChefSecretsEditor value={value as ChefSecretsContent} recipes={recipes} onChange={onChange} />}
            {type === 'weekly_challenge' && <WeeklyChallengeEditor value={value as WeeklyChallengeContent} recipes={recipes} onChange={onChange} />}
            {!SPECIAL.includes(type) && <RecipeListEditor value={value as RecipeListContent} manual={manual} onChange={onChange} />}
        </section>
    );
}

function RecipeListEditor({ value, manual, onChange }: { value: RecipeListContent; manual: boolean; onChange: (v: RecipeListContent) => void }) {
    return (
        <div className="ce-grid">
            {!manual && (
                <Field label="Nombre de recettes affichées" hint="Entre 1 et 30.">
                    <NumberInput value={value.count} min={1} max={30} onChange={count => onChange({ ...value, count })} />
                </Field>
            )}
            <div className="ce-field ce-field-toggle">
                <Toggle checked={value.showSeeAll} onChange={showSeeAll => onChange({ ...value, showSeeAll })} label="Lien « Voir tout »" hint="Ouvre la liste complète des recettes." />
            </div>
        </div>
    );
}

function DailyMenuEditor({ value, recipes, onChange }: { value: DailyMenuContent; recipes: RecipeOption[]; onChange: (v: DailyMenuContent) => void }) {
    return (
        <>
            {value.menus.length === 0 && (
                <div className="notice">
                    <span>Sans menu réglé, l’app compose les onglets à partir de vos recettes.</span>
                    <button type="button" className="btn btn-secondary" onClick={() => onChange(structuredClone(DEFAULT_DAILY_MENU))}>
                        Partir de l’exemple
                    </button>
                </div>
            )}
            <ItemList
                items={value.menus}
                empty={EMPTY_DAILY_MENU_ITEM}
                max={4}
                onChange={menus => onChange({ menus })}
                title={m => m.label || m.title}
                render={(m, set) => (
                    <>
                        <Field label="Onglet"><TextInput value={m.label} placeholder="Déjeuner" onChange={label => set({ label })} /></Field>
                        <Field label="Étiquette"><TextInput value={m.badge} placeholder="MENU DU MIDI" onChange={badge => set({ badge })} /></Field>
                        <Field label="Recette" wide><RecipeSelect value={m.recipeId} recipes={recipes} onChange={recipeId => set({ recipeId })} /></Field>
                        <Field label="Titre" hint="Vide : le nom de la recette."><TextInput value={m.title} onChange={title => set({ title })} /></Field>
                        <Field label="Accord"><TextInput value={m.pairingNote} placeholder="Accord : Jus de Bissap" onChange={pairingNote => set({ pairingNote })} /></Field>
                        <Field label="Texte" wide hint="Vide : la description de la recette."><TextArea value={m.subtitle} onChange={subtitle => set({ subtitle })} /></Field>
                        <Field label="Durée"><TextInput value={m.timeLabel} placeholder="35 min" onChange={timeLabel => set({ timeLabel })} /></Field>
                        <Field label="Portions"><TextInput value={m.servingsLabel} placeholder="4 pers." onChange={servingsLabel => set({ servingsLabel })} /></Field>
                    </>
                )}
            />
        </>
    );
}

function TerroirEditor({ value, onChange }: { value: TerroirContent; onChange: (v: TerroirContent) => void }) {
    return (
        <>
            <ItemList
                items={value.items}
                empty={EMPTY_TERROIR}
                onChange={items => onChange({ ...value, items })}
                title={t => t.name}
                render={(t, set) => (
                    <>
                        <Field label="Nom"><TextInput value={t.name} placeholder="Bénin" onChange={name => set({ name })} /></Field>
                        <Field label="Accroche"><TextInput value={t.tagline} onChange={tagline => set({ tagline })} /></Field>
                        <Field label="Mot recherché dans la région" hint="Les recettes dont la région contient ce mot s’affichent. Vide : le nom."><TextInput value={t.keyword} onChange={keyword => set({ keyword })} /></Field>
                        <Field label="Couleur">
                            <span className="ce-color">
                                <input type="color" value={t.color || '#6B0103'} onChange={e => set({ color: e.target.value })} />
                                <TextInput value={t.color} placeholder="#6B0103" onChange={color => set({ color })} />
                            </span>
                        </Field>
                        <ImageField label="Image" hint="Vide : une photo prévue par l’app." prefix="terroir" value={t.imageUrl} onChange={imageUrl => set({ imageUrl })} />
                    </>
                )}
            />
        </>
    );
}

function ChefSecretsEditor({ value, recipes, onChange }: { value: ChefSecretsContent; recipes: RecipeOption[]; onChange: (v: ChefSecretsContent) => void }) {
    return (
        <>
            <ItemList
                items={value.items}
                empty={EMPTY_CHEF_SECRET}
                onChange={items => onChange({ ...value, items })}
                title={s => s.title}
                render={(s, set) => (
                    <>
                        <Field label="Étiquette"><TextInput value={s.tag} placeholder="Geste de chef" onChange={tag => set({ tag })} /></Field>
                        <Field label="Titre"><TextInput value={s.title} onChange={title => set({ title })} /></Field>
                        <Field label="Aperçu" wide hint="Affiché sur la carte."><TextArea rows={2} value={s.preview} onChange={preview => set({ preview })} /></Field>
                        <Field label="Technique complète" wide hint="Affichée à l’ouverture de la carte."><TextArea value={s.technique} onChange={technique => set({ technique })} /></Field>
                        <Field label="Alternative diaspora" wide><TextArea rows={2} value={s.diaspora} onChange={diaspora => set({ diaspora })} /></Field>
                        <Field label="Recette liée" hint="Aucune : le bouton ouvre le Chef IA."><RecipeSelect value={s.recipeId} recipes={recipes} onChange={recipeId => set({ recipeId })} /></Field>
                        <Field label="Texte du bouton"><TextInput value={s.buttonLabel} placeholder="Ouvrir la recette" onChange={buttonLabel => set({ buttonLabel })} /></Field>
                    </>
                )}
            />
        </>
    );
}

function WeeklyChallengeEditor({ value, recipes, onChange }: { value: WeeklyChallengeContent; recipes: RecipeOption[]; onChange: (v: WeeklyChallengeContent) => void }) {
    const set = (patch: Partial<WeeklyChallengeContent>) => onChange({ ...value, ...patch });
    return (
        <div className="ce-grid">
            <Field label="Étiquette"><TextInput value={value.badge} placeholder="Défi de la semaine" onChange={badge => set({ badge })} /></Field>
            <Field label="Titre"><TextInput value={value.title} onChange={title => set({ title })} /></Field>
            <Field label="Texte" wide><TextArea value={value.description} onChange={description => set({ description })} /></Field>
            <Field label="Recette du défi"><RecipeSelect value={value.recipeId} recipes={recipes} onChange={recipeId => set({ recipeId })} /></Field>
            <Field label="Texte du bouton"><TextInput value={value.ctaLabel} placeholder="Relever le défi" onChange={ctaLabel => set({ ctaLabel })} /></Field>
            <Field label="Participants affichés"><NumberInput value={value.participants} onChange={participants => set({ participants })} /></Field>
            <Field label="Objectif (plats)"><NumberInput value={value.goal} min={1} onChange={goal => set({ goal })} /></Field>
            <div className="ce-field is-wide ce-field-toggle">
                <Toggle checked={value.showMarket} onChange={showMarket => set({ showMarket })} label="Carte « Marché » sous le défi" />
            </div>
            {value.showMarket && (
                <>
                    <Field label="Titre de la carte Marché"><TextInput value={value.marketTitle} onChange={marketTitle => set({ marketTitle })} /></Field>
                    <Field label="Sous-titre de la carte Marché"><TextInput value={value.marketSubtitle} onChange={marketSubtitle => set({ marketSubtitle })} /></Field>
                </>
            )}
        </div>
    );
}
