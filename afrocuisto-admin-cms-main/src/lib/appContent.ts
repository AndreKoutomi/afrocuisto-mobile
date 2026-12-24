import { supabaseAdmin } from './supabase';
import { isConfigItem } from './smartSections';

/**
 * Contenus de l’accueil et de la page recette réglés depuis l’admin.
 *
 * Tout est rangé dans la table home_sections, en JSON dans un élément de item_ids qui commence par
 * CONTENT_PREFIX. Deux lignes ne sont pas des sections mais les réglages d’une page : home_settings et
 * recipe_page. Ces formes doivent rester identiques à AppContentConfig.kt dans l’application Android.
 * Un champ vide laisse l’app afficher son texte par défaut.
 */

export const CONTENT_PREFIX = '__content__:';
export const SECTION_HOME_SETTINGS = 'home_settings';
export const SECTION_RECIPE_PAGE = 'recipe_page';
export const PAGE_SETTINGS_TYPES = [SECTION_HOME_SETTINGS, SECTION_RECIPE_PAGE];

/* ── Accueil ─────────────────────────────────────────────────────────── */

export interface HomeSettings {
    showGreeting: boolean;
    showDate: boolean;
    greetingTitle: string;
    searchPlaceholder: string;
    heroCount: number;
}

export const DEFAULT_HOME_SETTINGS: HomeSettings = {
    showGreeting: true,
    showDate: true,
    greetingTitle: '',
    searchPlaceholder: '',
    heroCount: 5,
};

export interface RecipeListContent {
    count: number;
    showSeeAll: boolean;
}

export const DEFAULT_RECIPE_LIST: RecipeListContent = { count: 8, showSeeAll: true };

export interface DailyMenuItem {
    label: string;
    badge: string;
    title: string;
    subtitle: string;
    recipeId: string;
    pairingNote: string;
    timeLabel: string;
    servingsLabel: string;
}

export interface DailyMenuContent { menus: DailyMenuItem[] }

export const EMPTY_DAILY_MENU_ITEM: DailyMenuItem = {
    label: '', badge: '', title: '', subtitle: '', recipeId: '', pairingNote: '', timeLabel: '', servingsLabel: '',
};

/** Ce que l’app affiche tant que rien n’est réglé. */
export const DEFAULT_DAILY_MENU: DailyMenuContent = {
    menus: [
        { label: 'Déjeuner', badge: 'MENU DU MIDI', title: 'Atassi Royale & Bissap Glacé', subtitle: 'Un duo généreux, complet en protéines végétales et prêt rapidement pour une pause équilibrée.', recipeId: 'P11', pairingNote: 'Accord : Jus de Bissap à la Menthe', timeLabel: '15 min', servingsLabel: '4 pers.' },
        { label: 'Dîner', badge: 'TABLE DU SOIR', title: 'Amiwô Royal au Poulet Braisé', subtitle: 'La signature festive béninoise, veloutée à la tomate fraîche et relevée d’un trait de gingembre.', recipeId: 'P02', pairingNote: 'Accord : Pimentade maison & Bissap', timeLabel: '35 min', servingsLabel: '4 pers.' },
        { label: 'Convivial', badge: 'PARTAGE & GRILL', title: 'Brochettes Suya & Sauce Dékoun', subtitle: 'Saveurs fumées au Kankan torréfié et sauce graine onctueuse pour réunir toute la table.', recipeId: 'V03', pairingNote: 'Accord : Oignons rouges & citron vert', timeLabel: '30 min', servingsLabel: '4 pers.' },
    ],
};

export interface TerroirItem {
    name: string;
    tagline: string;
    keyword: string;
    imageUrl: string;
    color: string;
}

export interface TerroirContent { title: string; items: TerroirItem[] }

export const EMPTY_TERROIR: TerroirItem = { name: '', tagline: '', keyword: '', imageUrl: '', color: '#6B0103' };

export const DEFAULT_TERROIRS: TerroirContent = {
    title: 'Voyage par Terroirs',
    items: [
        { name: 'Bénin', tagline: 'Amiwô, Atassi & sauces royales', keyword: 'Bénin', imageUrl: 'https://images.unsplash.com/photo-1604329760661-e71dc83f8f26?w=600&q=80', color: '#6B0103' },
        { name: 'Togo & Lagunes', tagline: 'Dékoun & poissons fumés', keyword: 'Togo', imageUrl: 'https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=600&q=80', color: '#0D9488' },
        { name: 'Niger & Sahel', tagline: 'Grillades Suya & Kankan', keyword: 'Niger', imageUrl: 'https://images.unsplash.com/photo-1555939594-58d7cb561ad1?w=600&q=80', color: '#D97706' },
        { name: 'Sénégal', tagline: 'Bissap rubis & arômes frais', keyword: 'Sénégal', imageUrl: 'https://images.unsplash.com/photo-1544145945-f90425340c7e?w=600&q=80', color: '#E11D48' },
    ],
};

export interface ChefSecretItem {
    tag: string;
    title: string;
    preview: string;
    technique: string;
    diaspora: string;
    recipeId: string;
    buttonLabel: string;
}

export interface ChefSecretsContent { title: string; items: ChefSecretItem[] }

export const EMPTY_CHEF_SECRET: ChefSecretItem = {
    tag: '', title: '', preview: '', technique: '', diaspora: '', recipeId: '', buttonLabel: '',
};

export const DEFAULT_CHEF_SECRETS: ChefSecretsContent = {
    title: 'Secrets du Terroir',
    items: [
        { tag: 'Geste de chef', title: 'Amiwô velouté sans grumeaux', preview: 'Versez la farine en pluie fine sur bouillon frémissant, jamais à gros bouillons.', technique: 'Filtrez soigneusement le bouillon tomaté, baissez à léger frémissement et délayez 3 c. à soupe de farine dans un peu de bouillon tiède avant d’incorporer le reste en pluie continue à la spatule en bois.', diaspora: 'Hors d’Afrique : remplacez la farine de maïs locale par de la polenta très fine ou de la farine de maïs PAN blanche précuite.', recipeId: 'P02', buttonLabel: 'Ouvrir la recette Amiwô' },
        { tag: 'Art des épices', title: 'Parfumer au piment sans brûler', preview: 'Un piment frais entier non percé libère tout son parfum fruité en douceur.', technique: 'Déposez un piment habanero frais et intact dans votre sauce les 10 dernières minutes de cuisson sans jamais l’écraser. Retirez-le au service ou écrasez-le à part en pimentade pour les amateurs de feu.', diaspora: 'Alternative douce : utilisez du piment végétarien antillais (aji dulce) qui offre exactement le même bouquet aromatique sans piquant.', recipeId: '', buttonLabel: 'Poser une question au Chef IA' },
        { tag: 'Sauce graine', title: 'Obtenir la brillance du Dékoun', preview: 'Laissez frémir à découvert en fin de cuisson pour révéler l’huile rouge naturelle.', technique: 'Portez d’abord l’extrait de noix de palme dilué à bonne ébullition 20 minutes jusqu’à apparition d’un fin voile d’huile rouge, puis ajoutez le gombo uniquement sur les 8 dernières minutes à découvert.', diaspora: 'En épicerie exotique : privilégiez la crème de noix de palme 100 % pure en boîte (sauce graine) diluée à l’eau tiède et filtrée.', recipeId: 'S05', buttonLabel: 'Ouvrir la recette Dékoun' },
        { tag: 'Astuce express', title: 'La teinte dorée de l’Atassi', preview: 'Cuisez le riz directement dans le bouillon parfumé des haricots.', technique: 'Conservez l’eau de cuisson riche des haricots œil noir, ajoutez une pincée de potasse naturelle (ou une pointe de bicarbonate alimentaire) et laissez le riz absorber tout le jus à couvert hors du feu 5 minutes.', diaspora: 'Astuce rapide semaine : les haricots cornille (black-eyed peas) en bocal rincés + un trait de bouillon réduisent la cuisson à 15 min.', recipeId: 'P11', buttonLabel: 'Ouvrir la recette Atassi' },
    ],
};

export interface WeeklyChallengeContent {
    badge: string;
    title: string;
    description: string;
    recipeId: string;
    participants: number;
    goal: number;
    ctaLabel: string;
    showMarket: boolean;
    marketTitle: string;
    marketSubtitle: string;
}

export const DEFAULT_WEEKLY_CHALLENGE: WeeklyChallengeContent = {
    badge: 'Défi de la semaine',
    title: 'Maîtrisez l’Amiwô Royal',
    description: 'Préparez l’Amiwô béninois cette semaine et partagez votre dressage avec la communauté Kokot.',
    recipeId: 'P02',
    participants: 142,
    goal: 200,
    ctaLabel: 'Relever le défi',
    showMarket: true,
    marketTitle: 'Marché & Épices du Terroir',
    marketSubtitle: 'Poudre Kankan, fleurs d’hibiscus, huile rouge & liste de courses',
};

/** Types de sections dont le contenu se règle avec un éditeur dédié. */
export const CONTENT_SECTION_TYPES = [
    'daily_menu', 'terroir_atlas', 'chef_secrets', 'weekly_challenge', 'express_horizontal', 'popular_grid', 'recipes',
];

export const isContentSection = (type: string) => CONTENT_SECTION_TYPES.includes(type);

export function defaultContentFor(type: string): unknown {
    switch (type) {
        case 'daily_menu': return { menus: [] } as DailyMenuContent;
        case 'terroir_atlas': return DEFAULT_TERROIRS;
        case 'chef_secrets': return DEFAULT_CHEF_SECRETS;
        case 'weekly_challenge': return DEFAULT_WEEKLY_CHALLENGE;
        default: return DEFAULT_RECIPE_LIST;
    }
}

/* ── Page recette ────────────────────────────────────────────────────── */

export const RECIPE_BLOCKS = [
    { id: 'ingredients', label: 'Ingrédients', hint: 'Liste à cocher, portions et ajout au panier' },
    { id: 'steps', label: 'Réalisation', hint: 'Accès aux étapes de préparation et de cuisson' },
    { id: 'chef_notes', label: 'Astuces du chef', hint: 'Technique, alternative diaspora, atouts, accompagnements' },
] as const;

export interface RecipePageSettings {
    /** Blocs dans l’ordre d’affichage. Un bloc absent de la liste est masqué. */
    blocks: string[];
    showDescription: boolean;
    showMetrics: boolean;
    showAddToCart: boolean;
    showVideo: boolean;
    ingredientsTitle: string;
    stepsTitle: string;
    chefNotesTitle: string;
    chefNotesSubtitle: string;
    suggestionsTitle: string;
    suggestionsCount: number;
}

export const DEFAULT_RECIPE_PAGE: RecipePageSettings = {
    blocks: ['ingredients', 'steps', 'chef_notes', 'suggestions'],
    showDescription: true,
    showMetrics: true,
    showAddToCart: true,
    showVideo: true,
    ingredientsTitle: '',
    stepsTitle: '',
    chefNotesTitle: '',
    chefNotesSubtitle: '',
    suggestionsTitle: '',
    suggestionsCount: 8,
};

/* ── Lecture et écriture ─────────────────────────────────────────────── */

export function decodeContent<T>(items: string[] | null | undefined, fallback: T): T {
    const raw = items?.find(item => item.startsWith(CONTENT_PREFIX));
    if (!raw) return structuredClone(fallback);
    try {
        return { ...structuredClone(fallback), ...JSON.parse(raw.slice(CONTENT_PREFIX.length)) };
    } catch {
        return structuredClone(fallback);
    }
}

/** Remplace le contenu rangé dans item_ids et garde les recettes choisies. */
export function encodeContentItems(content: unknown, items: string[] = []): string[] {
    return [CONTENT_PREFIX + JSON.stringify(content), ...items.filter(item => !isConfigItem(item))];
}

export async function loadPageSettings<T>(type: string, fallback: T): Promise<{ id: string | null; value: T }> {
    const { data, error } = await supabaseAdmin
        .from('home_sections').select('id, item_ids').eq('section_type', type).limit(1);
    if (error) throw error;
    const row = data?.[0];
    return { id: row?.id ?? null, value: decodeContent(row?.item_ids, fallback) };
}

export async function savePageSettings(type: string, title: string, id: string | null, value: unknown): Promise<string> {
    const payload = {
        title,
        section_type: type,
        item_ids: encodeContentItems(value),
        order_index: 10000,
        is_active: true,
    };
    if (id) {
        const { error } = await supabaseAdmin.from('home_sections').update(payload).eq('id', id);
        if (error) throw error;
        return id;
    }
    const { data, error } = await supabaseAdmin.from('home_sections').insert([payload]).select('id').single();
    if (error) throw error;
    return data.id;
}
