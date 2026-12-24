import { useState } from 'react';
import { Plus, X } from '../SolarIcons';

/** Catégories ajoutées à la page Recettes. L’app attend leurs noms, dans l’ordre d’affichage. */
export function CategoriesEditor({ value, suggestions, onChange }: {
    value: string[]; suggestions: string[]; onChange: (names: string[]) => void;
}) {
    const [name, setName] = useState('');
    const has = (text: string) => value.some(v => v.toLowerCase() === text.toLowerCase());
    const add = (raw: string) => {
        const clean = raw.trim();
        if (clean && !has(clean)) onChange([...value, clean]);
        setName('');
    };
    const rest = suggestions.filter(s => !has(s));

    return (
        <section className="sm-panel">
            <header className="sm-panel-head">
                <div>
                    <h3>Catégories</h3>
                    <p>Sauces, Pâtes, Grillades, Boissons, Poissons et Végétal sont toujours présentes.</p>
                </div>
            </header>
            <div className="sm-tags">
                {value.map(tag => (
                    <span key={tag} className="sm-tag">
                        {tag}
                        <button type="button" onClick={() => onChange(value.filter(v => v !== tag))} aria-label={`Retirer ${tag}`}><X size={13} /></button>
                    </span>
                ))}
                {!value.length && <span className="ce-hint">Aucune catégorie ajoutée.</span>}
            </div>
            <div className="sm-tag-add">
                <input
                    className="form-control"
                    value={name}
                    placeholder="Ex. : Desserts"
                    aria-label="Nouvelle catégorie"
                    onChange={e => setName(e.target.value)}
                    onKeyDown={e => { if (e.key === 'Enter') { e.preventDefault(); add(name); } }}
                />
                <button type="button" className="btn btn-secondary" disabled={!name.trim()} onClick={() => add(name)}><Plus size={15} /> Ajouter</button>
            </div>
            {rest.length > 0 && (
                <div className="sm-tags">
                    <span className="ce-hint">Déjà dans vos fiches :</span>
                    {rest.map(s => <button key={s} type="button" className="sm-tag is-suggestion" onClick={() => add(s)}><Plus size={12} /> {s}</button>)}
                </div>
            )}
        </section>
    );
}
