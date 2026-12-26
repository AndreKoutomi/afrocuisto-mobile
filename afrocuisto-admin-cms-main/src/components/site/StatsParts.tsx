import { useState, type ReactNode } from 'react';
import { fmt, type Day } from '../../lib/siteStats';

export function Panel({ title, note, children, wide }: { title: string; note?: string; children: ReactNode; wide?: boolean }) {
    return (
        <section className={`card st-panel${wide ? ' is-wide' : ''}`}>
            <h2>{title}</h2>
            {note && <p className="st-note">{note}</p>}
            {children}
        </section>
    );
}

export const Empty = ({ children }: { children: ReactNode }) => <p className="st-empty">{children}</p>;

interface TileProps {
    label: string;
    value: string;
    /** Valeurs des deux périodes. Sans période d’avant complète, pas de comparaison. */
    compare?: { now: number; before: number; days: number } | null;
    note?: string;
}

export function Tile({ label, value, compare, note }: TileProps) {
    const diff = compare && compare.before > 0 ? Math.round(((compare.now - compare.before) / compare.before) * 100) : null;
    return (
        <div className="card st-tile">
            <span className="st-tile-label">{label}</span>
            <strong>{value}</strong>
            <span className="st-tile-note">
                {diff !== null && <b className={diff > 0 ? 'is-up' : diff < 0 ? 'is-down' : ''}>{diff > 0 ? '+' : ''}{diff} %</b>}
                {diff !== null ? ` sur les ${compare!.days} jours d’avant` : note}
            </span>
        </div>
    );
}

const dayLabel = (day: string, long = false) =>
    new Date(`${day}T12:00:00`).toLocaleDateString('fr-FR', long ? { weekday: 'long', day: 'numeric', month: 'long' } : { day: 'numeric', month: 'short' });

/** Plus petit nombre rond au-dessus du maximum, toujours pair pour une graduation au milieu. */
function niceMax(max: number) {
    if (max <= 4) return 4;
    const step = 10 ** Math.floor(Math.log10(max));
    return [1, 2, 4, 6, 8, 10].map(n => n * step).find(n => n >= max)!;
}

interface DayBarsProps {
    title: string;
    days: Day[];
    pick: (day: Day) => number | null;
    format?: (value: number) => string;
    /** Nom de la mesure, au singulier puis au pluriel. */
    unit: [string, string];
    max?: number;
}

export function DayBars({ title, days, pick, format = fmt, unit, max }: DayBarsProps) {
    const [active, setActive] = useState<number | null>(null);
    const values = days.map(pick);
    const top = max ?? niceMax(Math.max(...values.map(value => value ?? 0)));
    const every = Math.ceil(days.length / 6);
    const say = (value: number | null) => (value === null ? 'Aucune mesure' : `${format(value)} ${value > 1 ? unit[1] : unit[0]}`.trim());
    const move = (step: number) => setActive(index => Math.min(days.length - 1, Math.max(0, (index ?? days.length) + step)));

    return (
        <div className="st-chart">
            <div className="st-axis" aria-hidden="true"><span>{format(top)}</span><span>{format(top / 2)}</span><span>0</span></div>
            <div
                className="st-bars"
                role="img"
                tabIndex={0}
                aria-label={`${title}, jour par jour. Flèches gauche et droite pour lire chaque jour.`}
                onMouseLeave={() => setActive(null)}
                onBlur={() => setActive(null)}
                onKeyDown={e => {
                    if (e.key !== 'ArrowLeft' && e.key !== 'ArrowRight') return;
                    e.preventDefault();
                    move(e.key === 'ArrowLeft' ? -1 : 1);
                }}
            >
                {days.map((day, index) => (
                    <div key={day.day} className={`st-slot${active === index ? ' is-active' : ''}`} onMouseEnter={() => setActive(index)} onClick={() => setActive(index)}>
                        <i style={{ height: `${Math.min(100, ((values[index] ?? 0) / top) * 100)}%` }} />
                    </div>
                ))}
                {active !== null && (
                    <div className="st-tip" role="status" style={{ left: `clamp(70px, ${((active + 0.5) / days.length) * 100}%, calc(100% - 70px))` }}>
                        <strong>{say(values[active])}</strong>{dayLabel(days[active].day, true)}
                    </div>
                )}
            </div>
            <div className="st-days" aria-hidden="true">
                {days.map((day, index) => (days.length - 1 - index) % every === 0 && (
                    <span key={day.day} style={{ left: `${((index + 0.5) / days.length) * 100}%` }}>{dayLabel(day.day)}</span>
                ))}
            </div>
            <details>
                <summary>Voir les chiffres</summary>
                <div className="st-table">
                    <table className="table">
                        <thead><tr><th>Jour</th><th>{title}</th></tr></thead>
                        <tbody>{days.map((day, index) => <tr key={day.day}><td>{dayLabel(day.day)}</td><td>{values[index] === null ? 'Aucune mesure' : format(values[index]!)}</td></tr>).reverse()}</tbody>
                    </table>
                </div>
            </details>
        </div>
    );
}

export interface Rank { key: string; label: string; value: number; detail?: string }

/** Classement : nom, barre et valeur. */
export function RankList({ rows, empty, limit }: { rows: Rank[]; empty: string; limit?: number }) {
    if (!rows.length) return <Empty>{empty}</Empty>;
    const max = Math.max(...rows.map(row => row.value), 1);
    return (
        <ol className="st-ranks">
            {rows.slice(0, limit).map(row => (
                <li key={row.key}>
                    <span className="st-rank-label" title={row.label}>{row.label}</span>
                    <span className="st-rank-value">{fmt(row.value)}{row.detail && <small>{row.detail}</small>}</span>
                    <i style={{ width: `${(row.value / max) * 100}%` }} aria-hidden="true" />
                </li>
            ))}
        </ol>
    );
}
