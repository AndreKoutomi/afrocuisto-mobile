import { supabaseAdmin } from './supabase';

/**
 * Sections intelligentes de l’accueil. Les identifiants et les réglages doivent rester identiques
 * à ceux de HomeSmartSections.kt dans l’application Android.
 */
export interface SmartSectionConfig {
    showTitle: boolean;
    /** Catégories ou collections, dans l’ordre d’affichage. Vide = toutes. */
    entries: string[];
    /** Durées proposées, en minutes. */
    durations: number[];
    /** Nombre de plats du classement. */
    count: number;
}

export const SMART_CONFIG_PREFIX = '__section_config__:';
export const HOME_LAYOUT_MARKER = 'home_layout';

export const DEFAULT_SMART_CONFIG: SmartSectionConfig = {
    showTitle: true,
    entries: [],
    durations: [15, 30, 60],
    count: 5,
};

export const SMART_SECTION_TYPES = ['category_circles', 'smart_collections', 'time_picker', 'top_ranked'];

/** Types qui acceptent aussi une sélection manuelle de recettes. */
export const SMART_TYPES_WITH_RECIPES = ['time_picker', 'top_ranked'];

export const isSmartSection = (type: string) => SMART_SECTION_TYPES.includes(type);

export const CATEGORY_ENTRIES = [
    { id: 'sauces', label: 'Sauces' },
    { id: 'pates', label: 'Pâtes' },
    { id: 'grillades', label: 'Grillades' },
    { id: 'boissons', label: 'Boissons' },
    { id: 'poissons', label: 'Poissons' },
    { id: 'vegetal', label: 'Végétal' },
];

export const COLLECTION_ENTRIES = [
    { id: 'smart_quick', label: 'Vite prêt', hint: '20 min de préparation ou moins' },
    { id: 'smart_easy', label: 'Sans stress', hint: 'Difficulté « Facile »' },
    { id: 'smart_few', label: 'Peu d’ingrédients', hint: '7 ingrédients ou moins' },
    { id: 'smart_top', label: 'Les mieux notés', hint: 'Note de 4,9 ou plus' },
    { id: 'smart_slow', label: 'Longs mijotés', hint: '45 min de cuisson ou plus' },
    { id: 'smart_video', label: 'En vidéo', hint: 'Recettes avec une vidéo' },
];

export const DURATION_CHOICES = [10, 15, 20, 30, 45, 60, 90, 120];

/** Entrée technique (réglages) rangée dans item_ids à côté des identifiants de recettes. */
export const isConfigItem = (item: string) => item.startsWith('__');

export function encodeSmartItems(config: SmartSectionConfig, recipeIds: string[]): string[] {
    return [SMART_CONFIG_PREFIX + JSON.stringify(config), ...recipeIds.filter(item => !isConfigItem(item))];
}

export function decodeSmartConfig(items?: string[] | null): SmartSectionConfig {
    const raw = items?.find(item => item.startsWith(SMART_CONFIG_PREFIX));
    if (!raw) return { ...DEFAULT_SMART_CONFIG };
    try {
        return { ...DEFAULT_SMART_CONFIG, ...JSON.parse(raw.slice(SMART_CONFIG_PREFIX.length)) };
    } catch {
        return { ...DEFAULT_SMART_CONFIG };
    }
}

/**
 * Tant que ce repère n’existe pas, l’app place elle-même les sections intelligentes. Il lui dit que
 * l’admin a pris la main, même si toutes ces sections sont ensuite masquées ou supprimées.
 */
export async function ensureHomeLayoutMarker(): Promise<void> {
    const { data, error } = await supabaseAdmin
        .from('home_sections').select('id').eq('section_type', HOME_LAYOUT_MARKER).limit(1);
    if (error) throw error;
    if (data && data.length > 0) return;
    const { error: insertError } = await supabaseAdmin.from('home_sections').insert([{
        title: 'Disposition de l’accueil',
        section_type: HOME_LAYOUT_MARKER,
        item_ids: [SMART_CONFIG_PREFIX + '{}'],
        order_index: 9999,
        is_active: true,
    }]);
    if (insertError) throw insertError;
}

interface PlacedSection { id: string; section_type: string; order_index: number }

/** Crée les 4 sections à la place exacte où l’app les affiche par défaut. */
export async function installRecommendedSections(current: PlacedSection[]): Promise<void> {
    const make = (section_type: string, title: string, showTitle = true) => ({
        section_type,
        title,
        item_ids: encodeSmartItems({ ...DEFAULT_SMART_CONFIG, showTitle }, []),
        is_active: true,
    });
    const hero = current.filter(s => s.section_type === 'carousel_hero').slice(0, 1);
    const body = current.filter(s => !hero.includes(s));
    const grid = body.findIndex(s => s.section_type === 'popular_grid' || s.section_type === 'recipes');
    const split = grid < 0 ? body.length : grid + 1;
    const order = [
        ...hero,
        make('category_circles', 'Catégories', false),
        make('smart_collections', 'De quoi avez-vous envie ?'),
        ...body.slice(0, split),
        make('time_picker', 'Combien de temps avez-vous ?'),
        ...body.slice(split),
        make('top_ranked', 'Top 5 du moment'),
    ];

    const created = order.flatMap((s, order_index) => ('id' in s ? [] : [{ ...s, order_index }]));
    const { error } = await supabaseAdmin.from('home_sections').insert(created);
    if (error) throw error;
    const results = await Promise.all(order.flatMap((s, order_index) => (
        'id' in s && s.order_index !== order_index
            ? [supabaseAdmin.from('home_sections').update({ order_index }).eq('id', s.id)]
            : []
    )));
    const failed = results.find(r => r.error);
    if (failed?.error) throw failed.error;
    await ensureHomeLayoutMarker();
}
