import { useState } from 'react';
import { ArrowDown, ArrowUp, Plus, Search, Trash2, Utensils } from '../SolarIcons';
import { AdminSelect } from '../AdminSelect';
import type { PickRule } from '../../lib/sectionForm';

export interface RecipeSummary {
    id: string;
    name: string;
    category: string | null;
    image: string | null;
    region: string | null;
    prep_time: string | null;
}

const plain = (text: string | null) => (text || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

function Thumb({ src }: { src?: string | null }) {
    return src
        ? <img className="sm-thumb" src={src} alt="" loading="lazy" />
        : <span className="sm-thumb"><Utensils size={15} /></span>;
}

export function RecipePicker({ rule, manual, picked, recipes, loading, onManual, onPicked }: {
    rule: PickRule;
    manual: boolean;
    picked: string[];
    recipes: RecipeSummary[];
    loading: boolean;
    onManual: (manual: boolean) => void;
    onPicked: (ids: string[]) => void;
}) {
    const [search, setSearch] = useState('');
    const [category, setCategory] = useState('');
    const byId = new Map(recipes.map(r => [r.id, r]));
    const categories = [...new Set(recipes.map(r => (r.category || '').trim()).filter(Boolean))].sort((a, b) => a.localeCompare(b, 'fr'));
    const query = plain(search.trim());
    const available = recipes.filter(r => !picked.includes(r.id)
        && (!category || (r.category || '').trim() === category)
        && (!query || plain(r.name).includes(query) || plain(r.region).includes(query)));
    const full = picked.length >= rule.max;

    const move = (index: number, step: number) => {
        const next = [...picked];
        const [id] = next.splice(index, 1);
        next.splice(index + step, 0, id);
        onPicked(next);
    };

    return (
        <section className="sm-panel">
            <header className="sm-panel-head">
                <div>
                    <h3>Recettes</h3>
                    <p>{manual ? rule.manual : rule.auto}</p>
                </div>
                <div className="segmented" role="group" aria-label="Choix des recettes">
                    <button type="button" aria-pressed={!manual} className={`segmented-item ${manual ? '' : 'is-active'}`} onClick={() => onManual(false)}>Automatique</button>
                    <button type="button" aria-pressed={manual} className={`segmented-item ${manual ? 'is-active' : ''}`} onClick={() => onManual(true)}>À la main</button>
                </div>
            </header>

            {manual && (
                <div className="sm-picker">
                    <div className="sm-picker-col">
                        <div className="sm-picker-tools">
                            <label className="search-field">
                                <Search size={15} />
                                <input type="search" value={search} placeholder="Nom ou région" aria-label="Chercher une recette" onChange={e => setSearch(e.target.value)} />
                            </label>
                            <AdminSelect
                                ariaLabel="Catégorie"
                                value={category}
                                onChange={setCategory}
                                options={[{ value: '', label: 'Toutes' }, ...categories.map(name => ({ value: name, label: name }))]}
                            />
                        </div>
                        <ul className="sm-recipes">
                            {available.map(r => (
                                <li key={r.id}>
                                    <button type="button" className="sm-recipe" disabled={full} onClick={() => onPicked([...picked, r.id])} aria-label={`Ajouter ${r.name}`}>
                                        <Thumb src={r.image} />
                                        <span className="sm-recipe-text">
                                            <span>{r.name}</span>
                                            <small>{[r.region, r.prep_time].filter(Boolean).join(' · ')}</small>
                                        </span>
                                        <Plus size={16} />
                                    </button>
                                </li>
                            ))}
                            {!available.length && <li className="sm-picker-empty">{loading ? 'Chargement…' : 'Aucune recette à ajouter.'}</li>}
                        </ul>
                    </div>

                    <div className="sm-picker-col">
                        <div className="sm-picker-tools sm-picker-count">
                            <span><strong>{picked.length}</strong> choisie{picked.length > 1 ? 's' : ''}{full && ' (maximum atteint)'}</span>
                            {picked.length > 0 && <button type="button" onClick={() => onPicked([])}>Tout retirer</button>}
                        </div>
                        <ol className="sm-recipes">
                            {picked.map((id, index) => {
                                const r = byId.get(id);
                                const name = r?.name || (loading ? 'Chargement…' : `${id} (introuvable)`);
                                return (
                                    <li key={id} className="sm-recipe">
                                        {rule.orderable && <span className="sm-rank">{index + 1}</span>}
                                        <Thumb src={r?.image} />
                                        <span className="sm-recipe-text"><span>{name}</span><small>{r?.region}</small></span>
                                        {rule.orderable && (
                                            <>
                                                <button type="button" className="row-action" disabled={index === 0} onClick={() => move(index, -1)} aria-label={`Monter ${name}`}><ArrowUp size={14} /></button>
                                                <button type="button" className="row-action" disabled={index === picked.length - 1} onClick={() => move(index, 1)} aria-label={`Descendre ${name}`}><ArrowDown size={14} /></button>
                                            </>
                                        )}
                                        <button type="button" className="row-action is-danger" onClick={() => onPicked(picked.filter(x => x !== id))} aria-label={`Retirer ${name}`}><Trash2 size={14} /></button>
                                    </li>
                                );
                            })}
                            {!picked.length && <li className="sm-picker-empty">Ajoutez des recettes depuis la liste.</li>}
                        </ol>
                    </div>
                </div>
            )}
        </section>
    );
}
