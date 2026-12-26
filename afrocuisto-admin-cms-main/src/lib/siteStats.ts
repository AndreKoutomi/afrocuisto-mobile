import { AdminApiError } from './adminAccounts';
import { supabase } from './supabase';

export interface Totals { views: number; visitors: number; downloads: number; accounts: number }
export interface Day { day: string; views: number; visitors: number; downloads: number; lcp: number | null }
export interface DimRow { key: string | null; visitors: number; downloads: number }
export interface PageRow { key: string; views: number; visitors: number }
export type Metric = 'lcp' | 'inp' | 'cls' | 'fcp' | 'ttfb';
export interface SpeedRow { metric: Metric; device: string | null; p75: number; n: number; good: number; mid: number; bad: number }
export interface SlowPage { key: string; n: number; lcp: number | null; inp: number | null; cls: number | null }

export interface SiteStats {
    /** Première mesure reçue. */
    since: string | null;
    totals: { current: Totals; previous: Totals };
    daily: Day[];
    pages: PageRow[];
    dims: Partial<Record<'sources' | 'countries' | 'devices' | 'browsers', DimRow[]>>;
    speed: SpeedRow[];
    slow_pages: SlowPage[];
}

export async function fetchSiteStats(days: number): Promise<SiteStats> {
    const { data: { session } } = await supabase.auth.getSession();
    const tz = Intl.DateTimeFormat().resolvedOptions().timeZone;
    const res = await fetch(`/api/site-stats?days=${days}&tz=${encodeURIComponent(tz)}`, {
        headers: { 'x-admin-auth': `Bearer ${session?.access_token ?? ''}` },
    });
    const data = await res.json().catch(() => null);
    if (!res.ok || !data) throw new AdminApiError(res.status, data?.error || `Erreur du serveur (${res.status}).`);
    return data as SiteStats;
}

export interface AppVersion { build: number; publishedAt: string; downloads: number }

/** Fichiers récupérés sur GitHub : c’est de là que l’app se met à jour. Le total ne dépend pas de la période. */
export async function fetchAppVersions(): Promise<AppVersion[]> {
    const res = await fetch('https://api.github.com/repos/AndreKoutomi/kokot-mobile/releases?per_page=100');
    if (!res.ok) throw new Error('GitHub ne répond pas pour le moment. Réessayez dans une heure.');
    const releases = await res.json() as Array<{ tag_name: string; published_at: string; assets: Array<{ name: string; download_count: number }> }>;
    return releases
        .map(release => ({
            build: Number(release.tag_name.match(/^ota-production-.*-b(\d+)$/)?.[1]),
            publishedAt: release.published_at,
            downloads: release.assets.filter(asset => asset.name.endsWith('.apk')).reduce((sum, asset) => sum + asset.download_count, 0),
        }))
        .filter(version => version.build)
        .sort((a, b) => b.build - a.build);
}

export const METRICS: Record<Metric, { name: string; help: string; good: number; poor: number }> = {
    lcp: { name: 'Affichage du contenu', help: 'Temps avant de voir l’élément principal de la page (LCP).', good: 2500, poor: 4000 },
    inp: { name: 'Réaction au toucher', help: 'Temps de réponse le plus long après un appui (INP).', good: 200, poor: 500 },
    cls: { name: 'Stabilité', help: 'Ce qui bouge à l’écran pendant le chargement (CLS). Plus c’est bas, mieux c’est.', good: 0.1, poor: 0.25 },
    fcp: { name: 'Premier affichage', help: 'Temps avant de voir quelque chose à l’écran (FCP).', good: 1800, poor: 3000 },
    ttfb: { name: 'Réponse du serveur', help: 'Temps avant de recevoir le début de la page (TTFB).', good: 800, poor: 1800 },
};

export type Mark = 'good' | 'mid' | 'bad';
export const MARKS: Record<Mark, string> = { good: 'Bon', mid: 'À améliorer', bad: 'Mauvais' };
export const markOf = (metric: Metric, value: number): Mark =>
    value <= METRICS[metric].good ? 'good' : value <= METRICS[metric].poor ? 'mid' : 'bad';

export const fmt = (value: number) => value.toLocaleString('fr-FR');
export function formatMetric(metric: Metric, value: number) {
    if (metric === 'cls') return value.toLocaleString('fr-FR', { maximumFractionDigits: 3 });
    return value >= 1000 ? `${(value / 1000).toLocaleString('fr-FR', { maximumFractionDigits: 1 })} s` : `${Math.round(value)} ms`;
}

const SOURCES: Record<string, string> = { google: 'Google', facebook: 'Facebook', instagram: 'Instagram', whatsapp: 'WhatsApp' };
export const DEVICES: Record<string, string> = { phone: 'Téléphone', tablet: 'Tablette', computer: 'Ordinateur' };
const countries = new Intl.DisplayNames(['fr'], { type: 'region' });

export const labels = {
    sources: (key: string | null) => (key ? SOURCES[key] ?? key : 'Accès direct ou inconnu'),
    countries: (key: string | null) => (key && /^[A-Z]{2}$/.test(key) ? countries.of(key) ?? key : 'Pays inconnu'),
    devices: (key: string | null) => DEVICES[key ?? ''] ?? 'Inconnu',
    browsers: (key: string | null) => key ?? 'Inconnu',
};

export function pageLabel(path: string) {
    if (path === '/') return 'Accueil';
    if (path === '/recettes/') return 'Toutes les recettes';
    if (path.startsWith('/legal')) return 'Mentions légales';
    const slug = path.match(/^\/recettes\/([a-z0-9-]+)\/$/)?.[1]?.replace(/-/g, ' ');
    return slug ? slug[0].toUpperCase() + slug.slice(1) : path;
}
