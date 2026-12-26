import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { Link, Navigate, Route, Routes } from 'react-router-dom';
import { FormError } from '../components/TwoFactor';
import { ExternalLink, RefreshCw } from '../components/SolarIcons';
import { DayBars, Empty, Panel, RankList, Tile, type Rank } from '../components/site/StatsParts';
import { errorText } from '../lib/adminAccounts';
import {
    DEVICES, MARKS, METRICS, fetchAppVersions, fetchSiteStats, fmt, formatMetric, labels, markOf, pageLabel,
    type AppVersion, type Mark, type Metric, type SiteStats, type SpeedRow,
} from '../lib/siteStats';
import './site.css';

const PERIODS = [7, 30, 90];
/** En dessous, une ou deux connexions lentes suffisent à fausser le résultat. */
const FEW_MEASURES = 20;

interface ViewProps { stats: SiteStats; days: number }

const plural = (count: number, one: string, many: string) => `${fmt(count)} ${count > 1 ? many : one}`;
const percent = (part: number, total: number) => (total ? `${(100 * part / total).toLocaleString('fr-FR', { maximumFractionDigits: 1 })} %` : '–');
const dateLabel = (value: string) => new Date(value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });

type Total = keyof SiteStats['totals']['current'];
/** La comparaison attend que la période d’avant soit entièrement mesurée. */
function compare({ stats, days }: ViewProps, key: Total) {
    const start = new Date(`${stats.daily[0].day}T00:00:00`);
    start.setDate(start.getDate() - days);
    if (key !== 'accounts' && (!stats.since || new Date(stats.since) > start)) return null;
    return { now: stats.totals.current[key], before: stats.totals.previous[key], days };
}

const dimRanks = (stats: SiteStats, dim: 'sources' | 'countries' | 'devices' | 'browsers'): Rank[] =>
    (stats.dims[dim] ?? []).map(row => ({ key: row.key ?? '', label: labels[dim](row.key), value: row.visitors, detail: percent(row.visitors, stats.totals.current.visitors) }));

const pageRanks = (stats: SiteStats): Rank[] =>
    stats.pages.map(page => ({ key: page.key, label: pageLabel(page.key), value: page.views, detail: plural(page.visitors, 'visiteur', 'visiteurs') }));

const overall = (stats: SiteStats, metric: Metric) => stats.speed.find(row => row.metric === metric && row.device === null);

const MarkBadge = ({ mark }: { mark: Mark }) => <span className={`st-mark is-${mark}`}>{MARKS[mark]}</span>;

const NO_VISIT = 'Aucune visite mesurée sur cette période.';

function Overview(props: ViewProps) {
    const { stats } = props;
    const now = stats.totals.current;
    const lcp = overall(stats, 'lcp');
    const steps = [
        { label: 'Visiteurs du site', value: now.visitors },
        { label: 'Ont touché « Télécharger »', value: now.downloads },
        { label: 'Nouveaux comptes dans l’app', value: now.accounts },
    ];
    const top = Math.max(...steps.map(step => step.value), 1);
    return (
        <>
            <div className="st-tiles">
                <Tile label="Visiteurs" value={fmt(now.visitors)} compare={compare(props, 'visitors')} note="comptés une fois par jour" />
                <Tile label="Pages vues" value={fmt(now.views)} compare={compare(props, 'views')} note="toutes pages confondues" />
                <Tile label="Téléchargements" value={fmt(now.downloads)} compare={compare(props, 'downloads')} note="depuis le site" />
                <Tile label="Affichage du contenu" value={lcp ? formatMetric('lcp', lcp.p75) : '–'} note={lcp ? `${MARKS[markOf('lcp', lcp.p75)]} (bon jusqu’à 2,5 s)` : 'pas encore de mesure'} />
            </div>
            <div className="st-grid">
                <Panel title="Visiteurs par jour" wide><DayBars title="Visiteurs" days={stats.daily} pick={day => day.visitors} unit={['visiteur', 'visiteurs']} /></Panel>
                <Panel title="Du site à l’app" wide note="Les comptes peuvent aussi venir de personnes qui ont reçu l’app autrement que par le site.">
                    <ol className="st-funnel">
                        {steps.map(step => (
                            <li key={step.label}><span>{step.label}</span><strong>{fmt(step.value)}</strong><i style={{ width: `${(step.value / top) * 100}%` }} aria-hidden="true" /></li>
                        ))}
                    </ol>
                </Panel>
                <Panel title="Pages les plus vues"><RankList rows={pageRanks(stats)} limit={5} empty={NO_VISIT} /><Link className="st-more" to="/site/visites">Toutes les visites</Link></Panel>
                <Panel title="D’où viennent les visiteurs"><RankList rows={dimRanks(stats, 'sources')} limit={5} empty={NO_VISIT} /><Link className="st-more" to="/site/telechargements">Ce qui mène au téléchargement</Link></Panel>
            </div>
        </>
    );
}

function Visits(props: ViewProps) {
    const { stats } = props;
    const now = stats.totals.current;
    return (
        <>
            <div className="st-tiles">
                <Tile label="Visiteurs" value={fmt(now.visitors)} compare={compare(props, 'visitors')} note="comptés une fois par jour" />
                <Tile label="Pages vues" value={fmt(now.views)} compare={compare(props, 'views')} note="toutes pages confondues" />
                <Tile label="Pages par visiteur" value={now.visitors ? (now.views / now.visitors).toLocaleString('fr-FR', { maximumFractionDigits: 1 }) : '–'} note="en moyenne, par jour de visite" />
            </div>
            <div className="st-grid">
                <Panel title="Visiteurs par jour" wide><DayBars title="Visiteurs" days={stats.daily} pick={day => day.visitors} unit={['visiteur', 'visiteurs']} /></Panel>
                <Panel title="Pages vues par jour" wide><DayBars title="Pages vues" days={stats.daily} pick={day => day.views} unit={['page vue', 'pages vues']} /></Panel>
                <Panel title="Pages" note="Nombre de vues"><RankList rows={pageRanks(stats)} empty={NO_VISIT} /></Panel>
                <Panel title="Provenance" note="Visiteurs selon le site ou l’app d’où ils arrivent"><RankList rows={dimRanks(stats, 'sources')} empty={NO_VISIT} /></Panel>
                <Panel title="Pays" note="Visiteurs"><RankList rows={dimRanks(stats, 'countries')} empty={NO_VISIT} /></Panel>
                <div className="st-stack">
                    <Panel title="Appareils" note="Visiteurs"><RankList rows={dimRanks(stats, 'devices')} empty={NO_VISIT} /></Panel>
                    <Panel title="Navigateurs" note="Visiteurs"><RankList rows={dimRanks(stats, 'browsers')} empty={NO_VISIT} /></Panel>
                </div>
            </div>
            <p className="st-foot">
                Pour les mots tapés dans Google, ouvrez <a href="https://search.google.com/search-console?resource_id=https%3A%2F%2Fkokotcuisines.com%2F" target="_blank" rel="noreferrer">Search Console <ExternalLink size={13} /></a>.
            </p>
        </>
    );
}

function SpeedCard({ metric, row }: { metric: Metric; row?: SpeedRow }) {
    const { name, help } = METRICS[metric];
    const mark = row && markOf(metric, row.p75);
    return (
        <div className="card st-speed">
            <div className="st-speed-head"><h2>{name}</h2>{mark && <MarkBadge mark={mark} />}</div>
            <strong>{row ? formatMetric(metric, row.p75) : '–'}</strong>
            {row ? (
                <>
                    <div className="st-split" aria-hidden="true">
                        {(['good', 'mid', 'bad'] as const).map(key => row[key] > 0 && <i key={key} className={`is-${key}`} style={{ flexGrow: row[key] }} />)}
                    </div>
                    <ul className="st-split-legend">
                        {(['good', 'mid', 'bad'] as const).map(key => <li key={key} className={`is-${key}`}>{MARKS[key]} {percent(row[key], row.n)}</li>)}
                    </ul>
                </>
            ) : <Empty>Pas encore de mesure.</Empty>}
            <p>{help}{row && ` ${plural(row.n, 'mesure', 'mesures')}.`}</p>
        </div>
    );
}

function Speed({ stats }: ViewProps) {
    const measures = overall(stats, 'fcp')?.n ?? 0;
    const lcpDays = stats.daily.map(day => day.lcp ?? 0);
    const main: Metric[] = ['lcp', 'inp', 'cls'];
    const cell = (metric: Metric, value?: number | null) =>
        value == null ? <span className="text-muted">–</span> : <span className="st-cell">{formatMetric(metric, value)} <MarkBadge mark={markOf(metric, value)} /></span>;
    const devices = Object.keys(DEVICES).filter(device => stats.speed.some(row => row.device === device));
    return (
        <>
            <p className="st-intro">
                Vitesse vécue par les visiteurs. 3 visites sur 4 font au moins aussi bien que la valeur affichée. Les seuils sont ceux de Google.
                {measures > 0 && measures < FEW_MEASURES && ` Seulement ${plural(measures, 'mesure', 'mesures')} pour l’instant : les résultats peuvent encore beaucoup bouger.`}
            </p>
            <div className="st-speeds">
                {(Object.keys(METRICS) as Metric[]).map(metric => <SpeedCard key={metric} metric={metric} row={overall(stats, metric)} />)}
            </div>
            <div className="st-grid">
                <Panel title="Affichage du contenu par jour" note="Bon jusqu’à 2,5 s, mauvais au-delà de 4 s" wide>
                    <DayBars title="Affichage du contenu" days={stats.daily} pick={day => day.lcp} format={value => (value ? formatMetric('lcp', value) : '0')} unit={['', '']}
                        max={Math.max(4000, Math.ceil(Math.max(...lcpDays) / 2000) * 2000)} />
                </Panel>
                <Panel title="Par appareil" wide>
                    {devices.length ? (
                        <div className="table-wrapper"><table className="table">
                            <thead><tr><th>Appareil</th>{main.map(metric => <th key={metric}>{METRICS[metric].name}</th>)}</tr></thead>
                            <tbody>{devices.map(device => (
                                <tr key={device}><td>{DEVICES[device]}</td>{main.map(metric => <td key={metric}>{cell(metric, stats.speed.find(row => row.device === device && row.metric === metric)?.p75)}</td>)}</tr>
                            ))}</tbody>
                        </table></div>
                    ) : <Empty>Pas encore de mesure.</Empty>}
                </Panel>
                <Panel title="Par page" note="De la plus lente à la plus rapide" wide>
                    {stats.slow_pages.length ? (
                        <div className="table-wrapper"><table className="table">
                            <thead><tr><th>Page</th>{main.map(metric => <th key={metric}>{METRICS[metric].name}</th>)}<th>Mesures</th></tr></thead>
                            <tbody>{stats.slow_pages.map(page => (
                                <tr key={page.key}><td>{pageLabel(page.key)}</td>{main.map(metric => <td key={metric}>{cell(metric, page[metric as 'lcp'])}</td>)}<td className="text-muted">{fmt(page.n)}</td></tr>
                            ))}</tbody>
                        </table></div>
                    ) : <Empty>Pas encore de mesure.</Empty>}
                </Panel>
            </div>
            <p className="st-foot">
                Pour un diagnostic détaillé d’une page, ouvrez <a href="https://pagespeed.web.dev/analysis?url=https%3A%2F%2Fkokotcuisines.com%2F" target="_blank" rel="noreferrer">PageSpeed Insights <ExternalLink size={13} /></a>.
            </p>
        </>
    );
}

function Downloads(props: ViewProps) {
    const { stats } = props;
    const now = stats.totals.current;
    const [versions, setVersions] = useState<AppVersion[] | null>(null);
    const [error, setError] = useState<string | null>(null);
    useEffect(() => { fetchAppVersions().then(setVersions).catch(err => setError(errorText(err))); }, []);

    const by = (dim: 'sources' | 'countries' | 'devices'): Rank[] => (stats.dims[dim] ?? [])
        .filter(row => row.downloads > 0)
        .sort((a, b) => b.downloads - a.downloads)
        .map(row => ({ key: row.key ?? '', label: labels[dim](row.key), value: row.downloads, detail: `sur ${plural(row.visitors, 'visiteur', 'visiteurs')}` }));
    const none = 'Aucun téléchargement mesuré sur cette période.';

    return (
        <>
            <div className="st-tiles">
                <Tile label="Téléchargements depuis le site" value={fmt(now.downloads)} compare={compare(props, 'downloads')} note="une fois par personne et par jour" />
                <Tile label="Visiteurs qui téléchargent" value={percent(now.downloads, now.visitors)} note={`sur ${plural(now.visitors, 'visiteur', 'visiteurs')}`} />
                <Tile label="Nouveaux comptes" value={fmt(now.accounts)} compare={compare(props, 'accounts')} note="créés dans l’app" />
            </div>
            <div className="st-grid">
                <Panel title="Téléchargements par jour" wide note="Personnes qui ont touché « Télécharger pour Android ». Le site ne sait pas si le fichier a ensuite été installé.">
                    <DayBars title="Téléchargements" days={stats.daily} pick={day => day.downloads} unit={['téléchargement', 'téléchargements']} />
                </Panel>
                <Panel title="Provenance"><RankList rows={by('sources')} empty={none} /></Panel>
                <Panel title="Pays"><RankList rows={by('countries')} empty={none} /></Panel>
                <Panel title="Fichiers récupérés sur GitHub, par version" wide note="Surtout des mises à jour lancées depuis l’app. Total depuis la sortie de chaque version, tests compris.">
                    {error ? <Empty>{error}</Empty> : !versions ? <div className="loader" aria-label="Chargement" /> : (
                        <RankList rows={versions.slice(0, 10).map(version => ({ key: String(version.build), label: `Version ${version.build}, du ${dateLabel(version.publishedAt)}`, value: version.downloads }))} empty="Aucune version publiée." />
                    )}
                </Panel>
            </div>
        </>
    );
}

export function SitePages() {
    const [days, setDays] = useState(30);
    const [result, setResult] = useState<ViewProps | null>(null);
    const [error, setError] = useState<string | null>(null);

    const load = useCallback((isCurrent: () => boolean = () => true) => fetchSiteStats(days)
        .then(stats => { if (isCurrent()) { setResult({ stats, days }); setError(null); } })
        .catch(err => { if (isCurrent()) setError(errorText(err)); }), [days]);

    useEffect(() => {
        let current = true;
        void load(() => current);
        return () => { current = false; };
    }, [load]);

    const show = (View: (props: ViewProps) => ReactNode) =>
        result ? <View {...result} /> : !error && <div className="loader" aria-label="Chargement" style={{ margin: '48px auto' }} />;

    return (
        <div className="site-stats">
            <div className="toolbar">
                <div className="segmented" role="group" aria-label="Période">
                    {PERIODS.map(period => (
                        <button key={period} type="button" className={`segmented-item${period === days ? ' is-active' : ''}`} aria-pressed={period === days} onClick={() => setDays(period)}>{period} jours</button>
                    ))}
                </div>
                <div className="toolbar-end">
                    {result && <span className="text-muted">{result.stats.since ? `Mesuré depuis le ${dateLabel(result.stats.since)}` : 'Aucune mesure reçue pour l’instant'}</span>}
                    <button type="button" className="row-action" onClick={() => load()} aria-label="Actualiser" title="Actualiser"><RefreshCw size={16} /></button>
                </div>
            </div>
            {error && <FormError message={error} />}
            <Routes>
                <Route index element={show(Overview)} />
                <Route path="visites" element={show(Visits)} />
                <Route path="vitesse" element={show(Speed)} />
                <Route path="telechargements" element={show(Downloads)} />
                <Route path="*" element={<Navigate to="/site" replace />} />
            </Routes>
        </div>
    );
}
