import { AdminSelect } from './AdminSelect';
import {
    KIDS_MOMENTS, kidsAutoAdvice, kidsMomentFromCategory, kidsPlaceOf, kidsPlacePatch, kidsWarnings,
    type KidsFields, type KidsMoment, type KidsPlace,
} from '../lib/kidsRecipe';
import './kids-recipe.css';

const PLACES: { value: KidsPlace; label: string; hint: string }[] = [
    { value: 'none', label: 'Non', hint: 'Absente de la page Enfants.' },
    { value: 'both', label: 'Oui', hint: 'Dans la page Enfants et dans le reste de l’app.' },
    { value: 'only', label: 'Seulement là', hint: 'Dans la page Enfants, et nulle part ailleurs.' },
];

const NOTE_MAX = 160;

export function KidsRecipePanel({ value, category, ingredients, onChange }: {
    value: KidsFields;
    category: string;
    ingredients: { name: string }[];
    onChange: (patch: KidsFields) => void;
}) {
    const place = kidsPlaceOf(value);
    const advice = kidsAutoAdvice(ingredients);
    const warnings = kidsWarnings(ingredients);

    return (
        <div className="kids-panel">
            <fieldset className="kids-places">
                <legend>Afficher dans la page Enfants</legend>
                {PLACES.map(option => (
                    <label key={option.value} className={place === option.value ? 'is-on' : ''}>
                        <input
                            type="radio"
                            name="kids_place"
                            checked={place === option.value}
                            onChange={() => onChange(kidsPlacePatch(option.value))}
                        />
                        <span>
                            <strong>{option.label}</strong>
                            <small>{option.hint}</small>
                        </span>
                    </label>
                ))}
            </fieldset>

            {place !== 'none' && (
                <>
                    {warnings.length > 0 && (
                        <p className="kids-warning" role="alert">
                            Cette recette contient {warnings.join(' et ')}. Vérifiez qu’elle convient à un enfant.
                        </p>
                    )}
                    <div className="kids-row">
                        <div>
                            <span className="kids-label">Filtre</span>
                            <AdminSelect
                                ariaLabel="Filtre de la page Enfants"
                                value={value.kids_moment || ''}
                                onChange={moment => onChange({ kids_moment: (moment || null) as KidsMoment | null })}
                                options={[
                                    { value: '', label: `Automatique (${KIDS_MOMENTS[kidsMomentFromCategory(category)]})` },
                                    ...Object.entries(KIDS_MOMENTS).map(([key, label]) => ({ value: key, label })),
                                ]}
                            />
                        </div>
                        <div>
                            <span className="kids-label">Âge conseillé</span>
                            <AdminSelect
                                ariaLabel="Âge conseillé"
                                value={value.kids_min_age ? String(value.kids_min_age) : ''}
                                onChange={age => onChange({ kids_min_age: age ? Number(age) : null })}
                                options={[
                                    { value: '', label: 'Non précisé' },
                                    ...[1, 2, 3, 4, 6, 8, 10].map(age => ({ value: String(age), label: `Dès ${age} an${age > 1 ? 's' : ''}` })),
                                ]}
                            />
                        </div>
                    </div>
                    <div>
                        <label className="kids-label" htmlFor="kids_note">Conseil pour l’enfant</label>
                        <textarea
                            id="kids_note"
                            className="kids-note"
                            rows={2}
                            maxLength={NOTE_MAX}
                            value={value.kids_note || ''}
                            onChange={event => onChange({ kids_note: event.target.value })}
                            placeholder="Ex : coupez la viande en petits morceaux."
                        />
                        {advice.length > 0 && (
                            <div className="kids-auto">
                                <span>L’app ajoute déjà, d’après les ingrédients :</span>
                                <ul>{advice.map(line => <li key={line}>{line}</li>)}</ul>
                            </div>
                        )}
                    </div>
                </>
            )}
        </div>
    );
}
