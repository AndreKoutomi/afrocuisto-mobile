import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { supabaseAdmin } from '../../lib/supabase';
import { exceptAdmins, useMe } from '../../lib/adminAccounts';
import { HOME_LAYOUT_MARKER } from '../../lib/smartSections';
import { PAGE_SETTINGS_TYPES } from '../../lib/appContent';
import { ArrowUpRight } from '../SolarIcons';
import { AnimatedCounter } from './DashboardPrimitives';
import './kpi-bento.css';

/*
 * Bento of KPI cards for the dashboard. Each card loads real figures from Supabase and shows
 * a headline number, its trend over 30 days, and a compact chart or breakdown.
 */

const DAY = 86400000;
const WEEKS = 12;

// eslint-disable-next-line @typescript-eslint/no-explicit-any -- rows come from several loosely typed tables
type Row = Record<string, any>;

interface BentoData {
    recipes: Row[];
    profiles: Row[];
    reviews: Row[];
    bugs: Row[];
    suggestions: Row[];
    sections: Row[];
    posts: Row[];
    waitlist: Row[];
}

const EMPTY: BentoData = { recipes: [], profiles: [], reviews: [], bugs: [], suggestions: [], sections: [], posts: [], waitlist: [] };

function dateOf(row: Row): number {
    const raw = row.created_at ?? row.joined_date ?? row.inserted_at ?? row.updated_at;
    const t = raw ? new Date(raw).getTime() : NaN;
    return Number.isFinite(t) ? t : 0;
}

/** Count of rows in the last `days` days, and in the `days` before that. */
function windowCounts(rows: Row[], days = 30) {
    const now = Date.now();
    let current = 0;
    let previous = 0;
    for (const r of rows) {
        const age = now - dateOf(r);
        if (age < days * DAY) current++;
        else if (age < 2 * days * DAY) previous++;
    }
    const pct = previous > 0 ? Math.round(((current - previous) / previous) * 100) : null;
    return { current, previous, pct };
}

/** New rows per week over the last `weeks` weeks, oldest first. */
function weeklyCounts(rows: Row[], weeks = WEEKS): number[] {
    const now = Date.now();
    const out = new Array(weeks).fill(0);
    for (const r of rows) {
        const idx = Math.floor((now - dateOf(r)) / (7 * DAY));
        if (idx >= 0 && idx < weeks) out[weeks - 1 - idx]++;
    }
    return out;
}

/** Running total at the end of each of the last `weeks` weeks. */
function cumulative(rows: Row[], weeks = WEEKS): number[] {
    const now = Date.now();
    return Array.from({ length: weeks }, (_, i) => {
        const end = now - (weeks - 1 - i) * 7 * DAY;
        return rows.filter(r => dateOf(r) <= end).length;
    });
}

const fmt = (n: number) => n.toLocaleString('fr-FR');
const pctOf = (part: number, whole: number) => (whole > 0 ? Math.round((part / whole) * 100) : 0);

function Trend({ pct, current, unit }: { pct: number | null; current: number; unit: string }) {
    const up = pct === null ? current > 0 : pct >= 0;
    return (
        <span className={`kb-trend ${up ? 'is-up' : 'is-down'}`}>
            <span aria-hidden="true">{up ? '↗' : '↘'}</span>
            {pct === null ? `+${fmt(current)}` : `${pct > 0 ? '+' : ''}${pct} %`}
            <span className="kb-trend-unit">{unit}</span>
        </span>
    );
}

function AreaChart({ points, id }: { points: number[]; id: string }) {
    const w = 320;
    const h = 96;
    const max = Math.max(...points, 1);
    const min = Math.min(...points);
    const span = Math.max(max - min, 1);
    const pad = 10;
    const xy = points.map((p, i) => [pad + (i / (points.length - 1)) * (w - 2 * pad), h - 8 - ((p - min) / span) * (h - 22)]);
    const line = xy.map(([x, y], i) => `${i ? 'L' : 'M'}${x.toFixed(1)},${y.toFixed(1)}`).join(' ');
    const [lx, ly] = xy[xy.length - 1];
    return (
        <svg className="kb-area" viewBox={`0 0 ${w} ${h}`} preserveAspectRatio="none" aria-hidden="true">
            <defs>
                <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0" stopColor="currentColor" stopOpacity="0.28" />
                    <stop offset="1" stopColor="currentColor" stopOpacity="0" />
                </linearGradient>
            </defs>
            <path d={`${line} L${lx},${h} L${xy[0][0]},${h} Z`} fill={`url(#${id})`} className="kb-area-fill" />
            <path d={line} fill="none" stroke="currentColor" strokeWidth="2" vectorEffect="non-scaling-stroke" className="kb-area-line" />
            <circle cx={lx} cy={ly} r="4" fill="currentColor" className="kb-area-dot" />
        </svg>
    );
}

function Bars({ values, highlightLast = true }: { values: number[]; highlightLast?: boolean }) {
    const max = Math.max(...values, 1);
    return (
        <div className="kb-bars" aria-hidden="true">
            {values.map((v, i) => (
                <span
                    key={i}
                    className={`kb-bar ${highlightLast && i === values.length - 1 ? 'is-current' : ''}`}
                    style={{ height: `${Math.max(6, (v / max) * 100)}%`, animationDelay: `${i * 35}ms` }}
                    title={`${v}`}
                />
            ))}
        </div>
    );
}

function Ring({ value, size = 76 }: { value: number; size?: number }) {
    const r = size / 2 - 6;
    const c = 2 * Math.PI * r;
    return (
        <svg className="kb-ring" width={size} height={size} viewBox={`0 0 ${size} ${size}`} aria-hidden="true">
            <circle cx={size / 2} cy={size / 2} r={r} fill="none" strokeWidth="7" className="kb-ring-track" />
            <circle
                cx={size / 2}
                cy={size / 2}
                r={r}
                fill="none"
                strokeWidth="7"
                strokeLinecap="round"
                className="kb-ring-value"
                strokeDasharray={c}
                style={{ ['--ring-offset' as string]: `${c * (1 - Math.min(Math.max(value, 0), 100) / 100)}`, ['--ring-full' as string]: `${c}` }}
                transform={`rotate(-90 ${size / 2} ${size / 2})`}
            />
            <text x="50%" y="50%" dominantBaseline="central" textAnchor="middle" className="kb-ring-label">{value} %</text>
        </svg>
    );
}

function Stack({ parts }: { parts: { label: string; value: number; tone: string }[] }) {
    const total = parts.reduce((s, p) => s + p.value, 0);
    return (
        <div className="kb-stack-wrap">
            <div className="kb-stack" aria-hidden="true">
                {parts.map(p => (
                    <span key={p.label} className={`kb-stack-seg ${p.tone}`} style={{ flexGrow: total ? p.value : 1 }} />
                ))}
            </div>
            <ul className="kb-legend">
                {parts.map(p => (
                    <li key={p.label}>
                        <span className={`kb-legend-dot ${p.tone}`} />
                        {p.label}
                        <strong>{fmt(p.value)}</strong>
                    </li>
                ))}
            </ul>
        </div>
    );
}

function CardHead({ label, to }: { label: string; to: string }) {
    return (
        <div className="kb-head">
            <span className="kb-label">{label}</span>
            <span className="kb-go" aria-hidden="true"><ArrowUpRight size={15} /></span>
            <span className="sr-only">Ouvrir {to}</span>
        </div>
    );
}

export function KpiBento() {
    const { me } = useMe();
    const [data, setData] = useState<BentoData>(EMPTY);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        let cancelled = false;
        const list = async (q: PromiseLike<{ data: unknown }>) => ((await q).data as Row[] | null) || [];
        (async () => {
            try {
                const [recipes, profiles, reviews, bugs, suggestions, sections, posts, waitlist] = await Promise.all([
                    list(supabaseAdmin.from('recipes').select('id, category, region, image, created_at').limit(5000)),
                    list(supabaseAdmin.from('profiles').select('*').not('id', 'in', exceptAdmins(me)).limit(5000)),
                    list(supabaseAdmin.from('reviews').select('rating, created_at').limit(5000)),
                    list(supabaseAdmin.from('bug_reports').select('status, severity, created_at').limit(5000)),
                    list(supabaseAdmin.from('dish_suggestions').select('status, created_at').limit(5000)),
                    list(supabaseAdmin.from('home_sections').select('id, title, section_type, is_active, order_index').order('order_index', { ascending: true })),
                    list(supabaseAdmin.from('community_posts').select('likes_count, comments_count, created_at').limit(5000)),
                    list(supabaseAdmin.from('waitlist').select('created_at').limit(5000)),
                ]);
                if (!cancelled) setData({ recipes, profiles, reviews, bugs, suggestions, sections, posts, waitlist });
            } catch (err) {
                console.error('KPI dashboard:', err);
            } finally {
                if (!cancelled) setLoading(false);
            }
        })();
        return () => { cancelled = true; };
    }, [me]);

    const k = useMemo(() => {
        const { recipes, profiles, reviews, bugs, suggestions, sections, posts, waitlist } = data;

        const catCount = new Map<string, number>();
        recipes.forEach(r => {
            const c = (r.category || 'Autres').trim() || 'Autres';
            catCount.set(c, (catCount.get(c) || 0) + 1);
        });
        const topCats = [...catCount.entries()].sort((a, b) => b[1] - a[1]).slice(0, 4);

        const ratings = reviews.map(r => Number(r.rating)).filter(n => n >= 1 && n <= 5);
        const avg = ratings.length ? ratings.reduce((s, n) => s + n, 0) / ratings.length : 0;
        const dist = [5, 4, 3, 2, 1].map(star => ({ star, count: ratings.filter(n => Math.round(n) === star).length }));

        const norm = (s: unknown) => String(s || '').toLowerCase();
        const isClosed = (b: Row) => ['résolu', 'resolu', 'fermé', 'ferme', 'resolved', 'closed'].includes(norm(b.status));
        const isNew = (b: Row) => ['nouveau', 'open', 'new'].includes(norm(b.status));
        const openBugs = bugs.filter(b => !isClosed(b));
        const blocking = openBugs.filter(b => ['bloquant', 'critique', 'critical', 'blocker'].includes(norm(b.severity))).length;

        const sugBy = (s: string) => suggestions.filter(x => norm(x.status) === s).length;
        const approved = sugBy('approved');
        const rejected = sugBy('rejected');
        const pending = suggestions.length - approved - rejected;

        const realSections = sections.filter(s => s.section_type !== HOME_LAYOUT_MARKER && !PAGE_SETTINGS_TYPES.includes(s.section_type));
        const activeSections = realSections.filter(s => s.is_active);

        const likes = posts.reduce((s, p) => s + (Number(p.likes_count) || 0), 0);
        const comments = posts.reduce((s, p) => s + (Number(p.comments_count) || 0), 0);

        return {
            recipes: {
                total: recipes.length,
                trend: windowCounts(recipes),
                curve: cumulative(recipes),
                withPhoto: pctOf(recipes.filter(r => r.image).length, recipes.length),
                categories: catCount.size,
                regions: new Set(recipes.map(r => r.region).filter(Boolean)).size,
                topCats,
            },
            users: {
                total: profiles.length,
                trend: windowCounts(profiles),
                weekly: weeklyCounts(profiles),
                waitlist: waitlist.length,
                waitlistWeek: windowCounts(waitlist, 7).current,
            },
            rating: {
                avg,
                count: ratings.length,
                dist,
                positive: pctOf(ratings.filter(n => n >= 4).length, ratings.length),
                trend: windowCounts(reviews),
            },
            bugs: {
                open: openBugs.length,
                fresh: bugs.filter(isNew).length,
                inProgress: openBugs.filter(b => !isNew(b)).length,
                closed: bugs.length - openBugs.length,
                blocking,
                resolution: pctOf(bugs.length - openBugs.length, bugs.length),
                total: bugs.length,
            },
            suggestions: { total: suggestions.length, approved, rejected, pending, approvalRate: pctOf(approved, approved + rejected) },
            sections: { active: activeSections.length, total: realSections.length, firstTitles: activeSections.slice(0, 3).map(s => s.title) },
            community: {
                posts: posts.length,
                trend: windowCounts(posts),
                weekly: weeklyCounts(posts),
                engagement: posts.length ? (likes + comments) / posts.length : 0,
                likes,
            },
        };
    }, [data]);

    const maxDist = Math.max(...k.rating.dist.map(d => d.count), 1);

    return (
        <section className={`kb-grid ${loading ? 'is-loading' : ''}`} aria-label="Indicateurs clés">
            {/* Catalogue: the hero card */}
            <Link to="/recipes" className="kb-card kb-hero kb-c6 kb-r2">
                <CardHead label="Catalogue de recettes" to="les recettes" />
                <div className="kb-hero-top">
                    <div>
                        <div className="kb-value kb-value-xl"><AnimatedCounter value={k.recipes.total} loading={loading} /></div>
                        <div className="kb-sub">recettes publiées · <Trend pct={k.recipes.trend.pct} current={k.recipes.trend.current} unit="sur 30 j" /></div>
                    </div>
                    <dl className="kb-facts">
                        <div><dt>Avec photo</dt><dd>{k.recipes.withPhoto} %</dd></div>
                        <div><dt>Catégories</dt><dd>{k.recipes.categories}</dd></div>
                        <div><dt>Régions</dt><dd>{k.recipes.regions}</dd></div>
                    </dl>
                </div>
                <div className="kb-hero-chart">
                    <AreaChart points={k.recipes.curve} id="kb-recipes-area" />
                    <div className="kb-axis"><span>il y a 12 sem.</span><span>aujourd’hui</span></div>
                </div>
                <div className="kb-cats">
                    {k.recipes.topCats.map(([name, count]) => (
                        <div key={name} className="kb-cat">
                            <span className="kb-cat-name">{name}</span>
                            <span className="kb-cat-track"><span style={{ width: `${pctOf(count, k.recipes.total)}%` }} /></span>
                            <span className="kb-cat-val">{count}</span>
                        </div>
                    ))}
                </div>
            </Link>

            {/* Users */}
            <Link to="/users" className="kb-card kb-ink kb-c3 kb-r2">
                <CardHead label="Utilisateurs" to="les utilisateurs" />
                <div className="kb-value kb-value-lg"><AnimatedCounter value={k.users.total} loading={loading} /></div>
                <div className="kb-sub">comptes · <Trend pct={k.users.trend.pct} current={k.users.trend.current} unit="sur 30 j" /></div>
                <div className="kb-chart-block">
                    <span className="kb-caption">Inscriptions par semaine</span>
                    <Bars values={k.users.weekly} />
                </div>
                <div className="kb-foot">
                    <span>Inscrits Play Store</span>
                    <strong>{fmt(k.users.waitlist)}</strong>
                    <em>+{k.users.waitlistWeek} cette semaine</em>
                </div>
            </Link>

            {/* Rating */}
            <Link to="/feedback" className="kb-card kb-cream kb-c3 kb-r2">
                <CardHead label="Satisfaction" to="les avis" />
                <div className="kb-rating">
                    <span className="kb-value kb-value-lg">{k.rating.avg ? k.rating.avg.toFixed(1).replace('.', ',') : '—'}</span>
                    <span className="kb-stars" aria-label={`${k.rating.avg.toFixed(1)} sur 5`}>
                        {[1, 2, 3, 4, 5].map(i => (
                            <span key={i} className="kb-star" style={{ ['--fill' as string]: `${Math.min(Math.max(k.rating.avg - i + 1, 0), 1) * 100}%` }} />
                        ))}
                    </span>
                </div>
                <div className="kb-sub">{fmt(k.rating.count)} avis · {k.rating.positive} % positifs</div>
                <div className="kb-dist">
                    {k.rating.dist.map(d => (
                        <div key={d.star} className="kb-dist-row">
                            <span>{d.star}</span>
                            <span className="kb-dist-track"><span style={{ width: `${(d.count / maxDist) * 100}%` }} /></span>
                            <span className="kb-dist-val">{d.count}</span>
                        </div>
                    ))}
                </div>
                <div className="kb-foot">
                    <span>Nouveaux avis</span>
                    <strong>{fmt(k.rating.trend.current)}</strong>
                    <em>sur 30 jours</em>
                </div>
            </Link>

            {/* Bugs */}
            <Link to="/bugs" className={`kb-card kb-plain kb-c3 ${k.bugs.blocking ? 'has-alert' : ''}`}>
                <CardHead label="Bugs ouverts" to="les bugs" />
                <div className="kb-split">
                    <div>
                        <div className="kb-value kb-value-md"><AnimatedCounter value={k.bugs.open} loading={loading} /></div>
                        <div className="kb-sub">{k.bugs.fresh} nouveau{k.bugs.fresh > 1 ? 'x' : ''} · taux de résolution</div>
                    </div>
                    <Ring value={k.bugs.resolution} />
                </div>
                <Stack parts={[
                    { label: 'Nouveaux', value: k.bugs.fresh, tone: 't-strong' },
                    { label: 'En cours', value: k.bugs.inProgress, tone: 't-mid' },
                    { label: 'Résolus', value: k.bugs.closed, tone: 't-soft' },
                ]} />
                {k.bugs.blocking > 0 && (
                    <span className="kb-pill is-alert kb-alert">{k.bugs.blocking} bloquant{k.bugs.blocking > 1 ? 's' : ''}</span>
                )}
            </Link>

            {/* Suggestions */}
            <Link to="/contributions" className="kb-card kb-peach kb-c3">
                <CardHead label="Suggestions de plats" to="les suggestions" />
                <div className="kb-value kb-value-md"><AnimatedCounter value={k.suggestions.pending} loading={loading} /></div>
                <div className="kb-sub">à examiner · {k.suggestions.approvalRate} % acceptées</div>
                <Stack parts={[
                    { label: 'Acceptées', value: k.suggestions.approved, tone: 't-strong' },
                    { label: 'En attente', value: k.suggestions.pending, tone: 't-mid' },
                    { label: 'Refusées', value: k.suggestions.rejected, tone: 't-soft' },
                ]} />
            </Link>

            {/* Community */}
            <Link to="/community" className="kb-card kb-sage kb-c3">
                <CardHead label="Communauté" to="la communauté" />
                <div className="kb-value kb-value-md"><AnimatedCounter value={k.community.posts} loading={loading} /></div>
                <div className="kb-sub">publications · <Trend pct={k.community.trend.pct} current={k.community.trend.current} unit="sur 30 j" /></div>
                <div className="kb-mini-chart"><Bars values={k.community.weekly} /></div>
                <div className="kb-foot">
                    <span>Interactions par publication</span>
                    <strong>{k.community.engagement.toFixed(1).replace('.', ',')}</strong>
                </div>
            </Link>

            {/* Home sections */}
            <Link to="/sections" className="kb-card kb-plain kb-c3">
                <CardHead label="Écran d’accueil" to="les sections" />
                <div className="kb-split">
                    <div>
                        <div className="kb-value kb-value-md">
                            {k.sections.active}<span className="kb-value-of">/{k.sections.total}</span>
                        </div>
                        <div className="kb-sub">sections visibles</div>
                    </div>
                    <Ring value={pctOf(k.sections.active, k.sections.total)} />
                </div>
                <ol className="kb-list">
                    {k.sections.firstTitles.map((t, i) => <li key={i}><span>{i + 1}</span>{t}</li>)}
                </ol>
            </Link>
        </section>
    );
}
