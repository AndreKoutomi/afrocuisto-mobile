import { ArrowDown, ArrowUp } from './SolarIcons';
import { CATEGORY_ENTRIES, COLLECTION_ENTRIES, DURATION_CHOICES } from '../lib/smartSections';
import type { SmartSectionConfig } from '../lib/smartSections';
import { Toggle } from './SectionContentEditor';

interface Props {
    type: string;
    value: SmartSectionConfig;
    /** Catégories créées dans les fiches recettes, en plus des six de base. */
    extraCategories: string[];
    onChange: (next: SmartSectionConfig) => void;
}

const formatDuration = (min: number) => (min < 60 ? `${min} min` : `${Math.floor(min / 60)} h${min % 60 ? ` ${min % 60}` : ''}`);

export function SmartSectionEditor({ type, value, extraCategories, onChange }: Props) {
    const set = (patch: Partial<SmartSectionConfig>) => onChange({ ...value, ...patch });

    if (type === 'time_picker') {
        const toggle = (min: number) => {
            const next = value.durations.includes(min) ? value.durations.filter(d => d !== min) : [...value.durations, min];
            set({ durations: next.sort((a, b) => a - b) });
        };
        return (
            <section className="ce-panel">
                <header className="ce-panel-head">
                    <h3>Durées proposées</h3>
                    <p>De 1 à 4. Une durée qui n’apporte aucune recette de plus est masquée dans l’app.</p>
                </header>
                <div className="ce-chips">
                    {DURATION_CHOICES.map(min => {
                        const on = value.durations.includes(min);
                        const locked = on ? value.durations.length === 1 : value.durations.length >= 4;
                        return (
                            <button key={min} type="button" aria-pressed={on} disabled={locked} className={`ce-chip ${on ? 'is-active' : ''}`} onClick={() => toggle(min)}>
                                {formatDuration(min)}
                            </button>
                        );
                    })}
                </div>
            </section>
        );
    }

    if (type === 'top_ranked') {
        return (
            <section className="ce-panel">
                <header className="ce-panel-head"><h3>Nombre de plats</h3></header>
                <div className="ce-chips">
                    {[3, 4, 5, 6, 7, 8, 9, 10].map(n => (
                        <button key={n} type="button" aria-pressed={value.count === n} className={`ce-chip ${value.count === n ? 'is-active' : ''}`} onClick={() => set({ count: n })}>{n}</button>
                    ))}
                </div>
            </section>
        );
    }

    const all: { id: string; label: string; hint?: string }[] = type === 'category_circles'
        ? [...CATEGORY_ENTRIES, ...extraCategories.map(name => ({ id: name, label: name }))]
        : COLLECTION_ENTRIES;
    // Liste vide = tout afficher : on la montre cochée, dans l’ordre par défaut.
    const known = value.entries.filter(id => all.some(e => e.id === id));
    const chosen = known.length ? known : all.map(e => e.id);
    const ordered = [...chosen.map(id => all.find(e => e.id === id)!), ...all.filter(e => !chosen.includes(e.id))];

    const toggle = (id: string) => {
        const next = chosen.includes(id) ? chosen.filter(x => x !== id) : [...chosen, id];
        if (next.length) set({ entries: next });
    };
    const move = (id: string, step: number) => {
        const next = [...chosen];
        const from = next.indexOf(id);
        next.splice(from, 1);
        next.splice(from + step, 0, id);
        set({ entries: next });
    };

    return (
        <section className="ce-panel">
            <header className="ce-panel-head">
                <h3>{type === 'category_circles' ? 'Catégories affichées' : 'Envies affichées'}</h3>
                <p>Une entrée sans recette est masquée dans l’app.</p>
            </header>
            <div className="ce-choices">
                {ordered.map(entry => {
                    const rank = chosen.indexOf(entry.id);
                    const on = rank >= 0;
                    return (
                        <div key={entry.id} className={`ce-choice ${on ? '' : 'is-off'}`}>
                            <Toggle checked={on} label={entry.label} hint={entry.hint} onChange={() => toggle(entry.id)} />
                            {on && (
                                <>
                                    <button type="button" className="row-action" aria-label={`Monter ${entry.label}`} disabled={rank === 0} onClick={() => move(entry.id, -1)}><ArrowUp size={15} /></button>
                                    <button type="button" className="row-action" aria-label={`Descendre ${entry.label}`} disabled={rank === chosen.length - 1} onClick={() => move(entry.id, 1)}><ArrowDown size={15} /></button>
                                </>
                            )}
                        </div>
                    );
                })}
            </div>
        </section>
    );
}
