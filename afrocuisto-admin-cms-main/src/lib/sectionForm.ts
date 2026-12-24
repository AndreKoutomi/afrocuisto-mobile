import { decodeContent, defaultContentFor, encodeContentItems } from './appContent';
import type { DailyMenuContent, RecipeListContent, WeeklyChallengeContent } from './appContent';
import { DEFAULT_KIDS_BANNER, decodeKidsBannerItems, encodeKidsBannerItem } from './kidsBanner';
import type { KidsBannerConfig } from './kidsBanner';
import { DEFAULT_SMART_CONFIG, decodeSmartConfig, encodeSmartItems, isConfigItem, isSmartSection } from './smartSections';
import type { SmartSectionConfig } from './smartSections';
import { APP_SECTION_TYPES, getAppSectionTypeMeta } from './sectionTypes';
import { DEFAULT_TITLE_STYLE, decodeTitleStyleItems, encodeTitleStyleItem } from './titleSectionStyle';
import type { TitleStyleConfig } from './titleSectionStyle';

/**
 * Formulaire d’une section d’accueil : ce que l’app lit pour chaque type, et la conversion entre le
 * formulaire et la ligne de home_sections. Un réglage que l’app ignore n’a pas sa place ici.
 */

export interface HomeSectionRow {
    id: string;
    title: string;
    section_type: string;
    item_ids: string[];
    order_index: number;
    is_active: boolean;
}

export interface SectionDraft {
    type: string;
    title: string;
    isActive: boolean;
    /** Rang parmi les autres sections de l’accueil. */
    position: number;
    /** Recettes choisies à la main ; sinon l’app remplit la section elle-même. */
    manual: boolean;
    picked: string[];
    categories: string[];
    smart: SmartSectionConfig;
    titleStyle: TitleStyleConfig;
    kids: KidsBannerConfig;
    /** Par type : revenir sur un type retrouve ce qui y a été saisi. */
    content: Record<string, unknown>;
}

export const TYPE_GROUPS = [
    { label: 'Recettes', types: ['carousel_hero', 'popular_grid', 'express_horizontal', 'top_ranked', 'time_picker'] },
    { label: 'Raccourcis', types: ['category_circles', 'smart_collections', 'terroir_atlas', 'kids_banner', 'categories'] },
    { label: 'Éditorial', types: ['daily_menu', 'chef_secrets', 'weekly_challenge', 'title'] },
];

/** Titre affiché par l’app quand rien n’est saisi. Un type absent n’affiche pas de titre de section. */
export const DEFAULT_TITLES: Record<string, string> = {
    popular_grid: 'Les Plus Populaires',
    express_horizontal: 'Prêt en un éclair',
    top_ranked: 'Top du moment',
    time_picker: 'Combien de temps avez-vous ?',
    category_circles: 'Catégories',
    smart_collections: 'De quoi avez-vous envie ?',
    terroir_atlas: 'Voyage par Terroirs',
    kids_banner: 'Coin des Petits Chefs',
    daily_menu: 'Menu du Jour',
    chef_secrets: 'Secrets du Terroir',
};

const UNTITLED = ['carousel_hero', 'categories', 'weekly_challenge'];
export const hasTitle = (type: string) => !UNTITLED.includes(type);

/** L’app place elle-même le carrousel (tout en haut) et les catégories (page Recettes). */
export const FIXED_PLACE: Record<string, string> = {
    carousel_hero: 'Le carrousel est toujours en haut de l’accueil.',
    categories: 'Ces catégories s’ajoutent à la page Recettes, pas à l’accueil.',
};

/** L’app dessine en grille tout type qu’elle ne connaît pas, dont les anciens types « recipes ». */
export const isRecipeList = (type: string) =>
    ['popular_grid', 'express_horizontal'].includes(type) || !APP_SECTION_TYPES.some(t => t.value === type);

export interface PickRule {
    auto: string;
    manual: string;
    orderable: boolean;
    max: number;
}

export function pickRule(draft: SectionDraft): PickRule | null {
    switch (draft.type) {
        case 'carousel_hero':
            return { auto: 'Les recettes mises en avant, sinon les premières du catalogue. Leur nombre se règle dans Pages de l’app.', manual: 'Le carrousel suit cet ordre.', orderable: true, max: 20 };
        case 'top_ranked':
            return { auto: 'Les recettes les mieux notées.', manual: 'Le classement suit cet ordre : 3 à 10 plats.', orderable: true, max: 10 };
        case 'time_picker':
            return { auto: 'Toutes les recettes du catalogue.', manual: 'Seules ces recettes sont proposées, classées selon leur durée.', orderable: false, max: 200 };
        case 'terroir_atlas':
            return { auto: 'Toutes les recettes dont la région correspond au terroir.', manual: 'Seules ces recettes apparaissent, rangées selon leur région.', orderable: false, max: 200 };
        case 'express_horizontal':
            return { auto: 'Les recettes les plus rapides du catalogue.', manual: 'L’app les classe de la plus rapide à la plus longue.', orderable: false, max: 30 };
        case 'daily_menu':
            return (draft.content.daily_menu as DailyMenuContent | undefined)?.menus.length
                ? null
                : { auto: 'Trois plats parmi les mieux notés.', manual: 'Dans l’ordre : déjeuner, dîner, convivial.', orderable: true, max: 3 };
        default:
            return isRecipeList(draft.type)
                ? { auto: 'Les recettes les mieux notées.', manual: 'La grille suit cet ordre.', orderable: true, max: 30 }
                : null;
    }
}

export const contentOf = (draft: SectionDraft): unknown => draft.content[draft.type] ?? defaultContentFor(draft.type);

const usesContent = (type: string) =>
    isRecipeList(type) || ['daily_menu', 'terroir_atlas', 'chef_secrets', 'weekly_challenge'].includes(type);

export function emptyDraft(position: number): SectionDraft {
    return {
        type: '', title: '', isActive: true, position, manual: false, picked: [], categories: [],
        smart: { ...DEFAULT_SMART_CONFIG }, titleStyle: { ...DEFAULT_TITLE_STYLE }, kids: { ...DEFAULT_KIDS_BANNER }, content: {},
    };
}

export function draftFromSection(section: HomeSectionRow, position: number): SectionDraft {
    const type = section.section_type;
    const items = section.item_ids || [];
    const plain = items.filter(item => !isConfigItem(item));
    const draft: SectionDraft = { ...emptyDraft(position), type, title: section.title || '', isActive: section.is_active ?? true };

    if (type === 'title') draft.titleStyle = decodeTitleStyleItems(items);
    else if (type === 'kids_banner') draft.kids = decodeKidsBannerItems(items);
    // Sans élément, l’app prend le titre de la section comme nom de catégorie.
    else if (type === 'categories') draft.categories = plain.length ? plain : [section.title].filter(Boolean);
    else {
        draft.picked = plain;
        draft.manual = plain.length > 0;
        if (isSmartSection(type)) draft.smart = decodeSmartConfig(items);
        if (usesContent(type)) {
            const content = decodeContent(items, defaultContentFor(type));
            draft.content = { [type]: content };
            // Pour ces deux types, l’app lit le titre dans le contenu.
            if (type === 'terroir_atlas' || type === 'chef_secrets') {
                draft.title = (content as { title: string }).title || DEFAULT_TITLES[type];
            }
        }
    }
    return draft;
}

export function validateDraft(draft: SectionDraft): string | null {
    if (draft.type === 'title' && !draft.title.trim()) return 'Écrivez le titre à afficher.';
    if (draft.type === 'categories' && !draft.categories.length) return 'Ajoutez au moins une catégorie.';
    const rule = pickRule(draft);
    if (rule && draft.manual) {
        if (!draft.picked.length) return 'Choisissez au moins une recette, ou repassez en automatique.';
        if (draft.picked.length > rule.max) return `Cette section accepte ${rule.max} recettes au plus.`;
    }
    return null;
}

const clamp = (n: number, min: number, max: number) => Math.min(max, Math.max(min, n));

export function sectionPayload(draft: SectionDraft) {
    const { type } = draft;
    const picks = pickRule(draft) && draft.manual ? draft.picked : [];
    const label = getAppSectionTypeMeta(type).label;
    let title = draft.title.trim() || DEFAULT_TITLES[type] || label;
    let items: string[];

    if (type === 'title') items = encodeTitleStyleItem(draft.titleStyle);
    else if (type === 'kids_banner') items = encodeKidsBannerItem(draft.kids);
    else if (type === 'categories') items = draft.categories;
    else if (isSmartSection(type)) {
        // Une sélection s’affiche en entier : le nombre de plats la suit.
        const count = type === 'top_ranked' && picks.length ? clamp(picks.length, 3, 10) : draft.smart.count;
        items = encodeSmartItems({ ...draft.smart, count }, picks);
    } else if (usesContent(type)) {
        let content = contentOf(draft);
        if (isRecipeList(type) && picks.length) content = { ...(content as RecipeListContent), count: clamp(picks.length, 1, 30) };
        if (type === 'terroir_atlas' || type === 'chef_secrets') content = { ...(content as object), title };
        if (type === 'weekly_challenge') title = (content as WeeklyChallengeContent).title.trim() || label;
        items = encodeContentItems(content, picks);
    } else items = picks;

    return { title, section_type: type, item_ids: items, is_active: draft.isActive };
}

/** Résumé d’une section dans la liste. */
export function describeSection(section: HomeSectionRow): string {
    const plain = (section.item_ids || []).filter(item => !isConfigItem(item)).length;
    const plural = (n: number, word: string) => `${n} ${word}${n > 1 ? 's' : ''}`;
    if (section.section_type === 'categories') return plural(plain || 1, 'catégorie');
    if (section.section_type === 'title') return 'Texte';
    if (section.section_type === 'kids_banner') return 'Bannière';
    if (['chef_secrets', 'weekly_challenge'].includes(section.section_type)) return 'Contenu éditorial';
    return plain ? `${plural(plain, 'recette')} choisie${plain > 1 ? 's' : ''}` : 'Contenu automatique';
}
