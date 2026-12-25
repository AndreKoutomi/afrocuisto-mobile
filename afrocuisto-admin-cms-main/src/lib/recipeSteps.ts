/**
 * Étapes d'une recette : une seule suite, dans l'ordre où on cuisine, coupée en deux à la première cuisson.
 * L'app lit « Préparation » puis « Cuisson » : regrouper les étapes par nature mettrait le service avant la cuisson.
 * Même règle dans l'app : RecipeStepPhases.kt.
 */
const COOK_PREFIX = /^\[Cuisson\]\s*/i;
const PREP_PREFIX = /^\[Préparation\]\s*/i;
// « Préparation du four », « Préchauffage » : on s'installe, même si le titre cite le four.
const SETUP_TITLE = /^(préparation|préchauff)/;
const COOKING_STEP_KEYWORDS = [
    'cuisson', 'cuire', 'ébullition', 'bouillir', 'friture', 'frire',
    'mijot', 'brais', 'grill', 'rôt', 'vapeur', 'étouffée',
    'chauff', 'four', 'dorer', 'poêle'
];

export interface PhaseSteps { prepSteps: string[]; cookSteps: string[] }

const clean = (step: string) => step.trim().replace(COOK_PREFIX, '').replace(PREP_PREFIX, '').trim();

function isCookingStep(step: string): boolean {
    if (COOK_PREFIX.test(step)) return true;
    if (PREP_PREFIX.test(step)) return false;
    const title = step.split(':')[0].toLowerCase();
    return !SETUP_TITLE.test(title) && COOKING_STEP_KEYWORDS.some(keyword => title.includes(keyword));
}

/** Coupe la suite d'étapes à la première cuisson, sans jamais changer leur ordre. */
export function splitSteps(steps: string[]): PhaseSteps {
    const filled = steps.map(s => s.trim()).filter(s => clean(s));
    const firstCooking = filled.findIndex(isCookingStep);
    const cut = firstCooking < 0 ? filled.length : firstCooking;
    return { prepSteps: filled.slice(0, cut).map(clean), cookSteps: filled.slice(cut).map(clean) };
}

/** Format enregistré dans la table recipes. */
export function mergeSteps(prepSteps: string[], cookSteps: string[]): string[] {
    return [
        ...prepSteps.map(clean).filter(Boolean).map(s => `[Préparation] ${s}`),
        ...cookSteps.map(clean).filter(Boolean).map(s => `[Cuisson] ${s}`),
    ];
}
