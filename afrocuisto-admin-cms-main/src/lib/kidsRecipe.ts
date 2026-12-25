/** Les réglages d’une recette pour la page Enfants de l’app. Mêmes règles que KidsDishes.kt. */
export type KidsMoment = 'meal' | 'snack' | 'drink';
/** Hors de la page, dans la page et dans le reste de l’app, ou seulement dans la page. */
export type KidsPlace = 'none' | 'both' | 'only';

export interface KidsFields {
    show_in_kids?: boolean | null;
    is_kids?: boolean | null;
    kids_moment?: KidsMoment | null;
    kids_min_age?: number | null;
    kids_note?: string | null;
}

/** Colonnes ajoutées par la migration 19. */
export const KIDS_COLUMNS = ['show_in_kids', 'kids_moment', 'kids_min_age', 'kids_note'] as const;

export const KIDS_MOMENTS: Record<KidsMoment, string> = { meal: 'Repas', snack: 'Goûters', drink: 'Boissons' };

export const kidsPlaceOf = (recipe: KidsFields): KidsPlace =>
    recipe.is_kids ? 'only' : recipe.show_in_kids ? 'both' : 'none';

export const kidsPlacePatch = (place: KidsPlace) => ({ show_in_kids: place !== 'none', is_kids: place === 'only' });

/** Le filtre que l’app choisit quand aucun n’est imposé. */
export function kidsMomentFromCategory(category: string | null | undefined): KidsMoment {
    const text = (category || '').toLowerCase();
    if (/boisson|jus|smoothie|rafra[iî]chi/.test(text)) return 'drink';
    if (/dessert|goûter|petit-déj|pâtisserie|douceur|snack|en-cas|street/.test(text)) return 'snack';
    return 'meal';
}

/** Les conseils que l’app affiche d’elle-même d’après les ingrédients. */
export function kidsAutoAdvice(ingredients: { name: string }[]): string[] {
    const names = ingredients.map(item => item.name.toLowerCase());
    const advice: string[] = [];
    if (names.some(name => name.includes('piment'))) advice.push('Laissez le piment de côté, ou servez l’enfant avant d’en mettre.');
    if (names.some(name => /arachides?|cacahu[eè]tes?|amandes?|cajou|noisettes?/.test(name) && !/huile|pâte|poudre|beurre|farine|moulu/.test(name))) {
        advice.push('Écrasez les fruits à coque : entiers, un petit peut s’étouffer.');
    }
    if (names.some(name => /\bmiel\b/.test(name))) advice.push('Pas de miel avant un an : prenez du sucre.');
    return advice;
}

/** Des ingrédients qui n’ont pas leur place dans un plat pour enfant. */
export function kidsWarnings(ingredients: { name: string }[]): string[] {
    const names = ingredients.map(item => item.name.toLowerCase());
    const found = (pattern: RegExp) => names.some(name => pattern.test(name));
    const warnings: string[] = [];
    if (found(/\b(rhum|vin|bi[eè]re|liqueur|grand marnier|cognac|whisky|vodka|sodabi|champagne)\b/)) warnings.push('de l’alcool');
    if (found(/\bcaf[eé](?![a-zà-ÿ])/)) warnings.push('du café');
    return warnings;
}

/** La base n’a pas encore reçu la migration 19. */
export const isKidsColumnMissing = (error: { message?: string } | null) =>
    Boolean(error?.message && KIDS_COLUMNS.some(column => error.message!.includes(column)));
