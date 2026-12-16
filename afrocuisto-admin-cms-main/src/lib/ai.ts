/**
 * ============================================================================
 * EXPLICATION DU FICHIER POUR LES DÉBUTANTS
 * ============================================================================
 * Rôle principal : Connecteur IA pour l'administration. Appelle le proxy
 * sécurisé côté serveur (/api/ai) afin que les clés API restent privées.
 * ============================================================================
 */

import { CATEGORIES } from '../pages/RecipeForm';
import { supabase } from '../lib/supabase';

const DEFAULT_MODEL = 'gemini-3.8-flash';

export interface AIServiceResponse {
    data?: any;
    error?: string;
}

export const AI_STORAGE_KEYS = {
    GEMINI_API_KEY: 'afrocuisto_gemini_api_key',
    AI_MODEL: 'afrocuisto_ai_model',
} as const;

export function getStoredGeminiKey(): string {
    try {
        return localStorage.getItem(AI_STORAGE_KEYS.GEMINI_API_KEY)?.trim() || '';
    } catch {
        return '';
    }
}

export function getStoredAiModel(): string {
    try {
        return localStorage.getItem(AI_STORAGE_KEYS.AI_MODEL)?.trim() || '';
    } catch {
        return '';
    }
}

/**
 * Service central pour toutes les opérations d'Intelligence Artificielle de l'Admin.
 * Toutes les requêtes passent par la Vercel Function authentifiée /api/ai.
 */
class AIService {
    private getModel(): string {
        const model = getStoredAiModel() || (import.meta as any).env?.VITE_AI_MODEL || DEFAULT_MODEL;
        const isSupported =
            model.startsWith('gemini') ||
            model.startsWith('gpt') ||
            model.startsWith('o1') ||
            model.startsWith('claude');
        if (!isSupported) {
            console.warn(`Modèle non supporté (${model}), retour à ${DEFAULT_MODEL}`);
            return DEFAULT_MODEL;
        }
        return model;
    }

    private async callModel(prompt: string, systemPrompt: string): Promise<string> {
        const { data: { session } } = await supabase.auth.getSession();
        if (!session?.access_token) {
            throw new Error('Session administrateur expirée. Veuillez vous reconnecter.');
        }

        const model = this.getModel();
        const customApiKey = getStoredGeminiKey() || undefined;

        const response = await fetch('/api/ai', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${session.access_token}`,
            },
            body: JSON.stringify({
                prompt,
                systemPrompt,
                model,
                customApiKey,
            }),
        });

        const raw = await response.text();
        let json: any = null;
        try {
            json = JSON.parse(raw);
        } catch {
            // non-JSON response
        }

        if (!response.ok) {
            throw new Error(json?.error || `Erreur serveur IA (${response.status})`);
        }

        const text = typeof json?.text === 'string' ? json.text : '';
        if (!text) {
            throw new Error("Réponse vide de l'IA.");
        }
        return text;
    }

    async generateRecipeDetails(recipeName: string): Promise<AIServiceResponse> {
        const systemPrompt = `Tu es un chef expert en cuisine africaine.\nGénère les détails complets pour la recette : "${recipeName}".\nRéponds UNIQUEMENT en JSON valide avec ces clés :\n{\n  \"alias\": \"nom local\",\n  \"region\": \"région d'origine\",\n  \"category\": \"une parmi: ${CATEGORIES.map((c: any) => c.value).join(', ')}\",\n  \"difficulty\": \"Facile, Moyen ou Difficile\",\n  \"prep_time\": \"ex: 15 min\",\n  \"cook_time\": \"ex: 45 min\",\n  \"description\": \"2 phrases d'histoire/culture\",\n  \"technique_title\": \"titre technique\",\n  \"technique_description\": \"2 phrases d'explication\",\n  \"benefits\": \"bienfaits en 1 phrase\",\n  \"style\": \"style de cuisson\",\n  \"type\": \"type de plat\"\n}`;
        try {
            const text = await this.callModel('', systemPrompt);
            return { data: this.extractJson(text) };
        } catch (err: any) {
            return { error: err.message };
        }
    }

    async generateFullRecipe(dishName: string, context?: string): Promise<AIServiceResponse> {
        const systemPrompt = `Tu es un chef cuisinier expert en cuisine africaine. 
Ton rôle est de générer une fiche recette complète, authentique et détaillée au format JSON.
Le contexte fourni par l'utilisateur est : ${context || "Aucun contexte supplémentaire"}.

Tu DOIS répondre UNIQUEMENT avec un objet JSON valide respectant cette structure exacte :
{
  "name": "Nom du plat",
  "alias": "Nom local ou alternatif",
  "region": "Région ou pays d'origine",
  "category": "Catégorie exacte parmi celles fournies",
  "difficulty": "Facile, Moyen ou Difficile",
  "prep_time": "Temps de préparation (ex: 20 min)",
  "cook_time": "Temps de cuisson (ex: 1h 15min)",
  "description": "Une description riche de 3-4 lignes sur l'histoire et la culture de ce plat",
  "technique_title": "Nom d'une technique clé (ex: Le pilage du mil)",
  "technique_description": "Explication de cette technique en 2-3 phrases",
  "benefits": "Bienfaits nutritionnels ou santé",
  "style": "Style de cuisson (ex: Grillade, Braisé, Mijoté)",
  "type": "Type de plat (ex: Accompagnement, Plat principal)",
  "base": "Ingrédient de base du plat (ex: Manioc, Riz, Mil)",
  "ingredients": [
    { "name": "Nom ingrédient", "quantity": "quantité", "unit": "unité", "category": "Catégorie (ex: Légumes, Viandes, Épices)", "notes": "optionnel" }
  ],
  "prep_steps": [
    { "order": 1, "title": "Titre étape préparation", "description": "Description détaillée uniquement de la préparation (nettoyage, découpe, mélange, marinade, trempage, dressage — aucune cuisson)" }
  ],
  "cook_steps": [
    { "order": 1, "title": "Titre étape cuisson", "description": "Description détaillée uniquement de la cuisson (cuisson, ébullition, friture, mijotage, vapeur, braisage, four — peut être vide [] si recette sans cuisson)" }
  ],
  "rating": 4.5,
  "servings": 4
}
RÈGLE IMPÉRATIVE : Sépare strictement les étapes de préparation ("prep_steps") des étapes de cuisson ("cook_steps"). Ne mets aucune étape de cuisson dans "prep_steps" et aucune mise en place froide dans "cook_steps". Assure-toi que les ingrédients et les deux listes d'étapes sont complets pour assurer la réussite du plat.`;
        try {
            const text = await this.callModel(`Génère la fiche complète pour le plat : ${dishName}`, systemPrompt);
            const raw = this.extractJson(text);
            return { data: this.normalizeGeneratedRecipeSteps(raw) };
        } catch (err: any) {
            return { error: err.message };
        }
    }

    private normalizeGeneratedRecipeSteps(raw: any): any {
        if (!raw || typeof raw !== 'object') return raw;
        const formatStepObj = (s: any, idx: number) => {
            if (typeof s === 'string') {
                const clean = s.replace(/^\[(Préparation|Cuisson)\]\s*/i, '').trim();
                const sepIdx = clean.indexOf(':');
                if (sepIdx > 0) {
                    return {
                        order: idx + 1,
                        title: clean.slice(0, sepIdx).trim(),
                        description: clean.slice(sepIdx + 1).trim(),
                    };
                }
                return { order: idx + 1, title: '', description: clean };
            }
            return {
                order: Number(s?.order) || idx + 1,
                title: String(s?.title || '').trim(),
                description: String(s?.description || '').trim(),
            };
        };

        let prepSteps = Array.isArray(raw.prep_steps) ? raw.prep_steps.map(formatStepObj) : [];
        let cookSteps = Array.isArray(raw.cook_steps) ? raw.cook_steps.map(formatStepObj) : [];

        // Fallback if model returned legacy `steps` array
        if (prepSteps.length === 0 && cookSteps.length === 0 && Array.isArray(raw.steps)) {
            const cookingKeywords = ['cuisson', 'cuire', 'ébullition', 'bouillir', 'friture', 'frire', 'mijot', 'brais', 'grill', 'rôt', 'vapeur', 'étouffée', 'chauff', 'four', 'dorer', 'poêle'];
            raw.steps.forEach((item: any, idx: number) => {
                const obj = formatStepObj(item, idx);
                const probe = (obj.title || obj.description).toLowerCase();
                if (cookingKeywords.some(kw => probe.includes(kw))) {
                    cookSteps.push({ ...obj, order: cookSteps.length + 1 });
                } else {
                    prepSteps.push({ ...obj, order: prepSteps.length + 1 });
                }
            });
        }

        const toTaggedLine = (tag: 'Préparation' | 'Cuisson', s: { title: string; description: string }) => {
            const body = [s.title, s.description].filter(Boolean).join(' : ');
            return body ? `[${tag}] ${body}` : '';
        };

        const combinedSteps = [
            ...prepSteps.map((s: any) => toTaggedLine('Préparation', s)).filter(Boolean),
            ...cookSteps.map((s: any) => toTaggedLine('Cuisson', s)).filter(Boolean),
        ];

        return {
            ...raw,
            prep_steps: prepSteps,
            cook_steps: cookSteps,
            steps: combinedSteps,
        };
    }

    private extractJson(text: string): any {
        if (!text) throw new Error("Réponse vide de l'IA.");

        const cleaned = text.replace(/```json\s*/g, '').replace(/```\s*/g, '').trim();

        try {
            return JSON.parse(cleaned);
        } catch {
            const start = cleaned.indexOf('{');
            const end = cleaned.lastIndexOf('}');
            if (start !== -1 && end !== -1 && end > start) {
                try {
                    return JSON.parse(cleaned.substring(start, end + 1));
                } catch {
                    console.error("Échec extraction JSON. Texte brut:", text);
                    throw new Error("L'IA a renvoyé un format JSON corrompu.");
                }
            }
            throw new Error(`L'IA n'a pas renvoyé de JSON valide. Réponse reçue : ${text.slice(0, 50)}...`);
        }
    }

    async suggestSections(catalogContext: string, goal: string): Promise<AIServiceResponse> {
        const systemPrompt = `Expert UX Cuisine. Analyse ce catalogue de recettes et propose une section thématique pertinente.
Catalogue actuel : ${catalogContext}
Objectif : ${goal}

Réponds avec un JSON :
{
  "theme": "titre de la section",
  "explanation": "pourquoi cette section est pertinente"
}`;
        try {
            const text = await this.callModel('', systemPrompt);
            return { data: this.extractJson(text) };
        } catch (err: any) {
            return { error: err.message };
        }
    }

    async getSampleRecipes(count: number): Promise<{ id: string; name: string }[]> {
        const { data, error } = await supabase
            .from('recipes')
            .select('id, name, category')
            .order('name')
            .limit(count);
        if (error) throw new Error(error.message);
        return data.map((r: any) => ({ id: r.id, name: `${r.name} (${r.category})` }));
    }

    async generateSection(type: string, theme: string, recipes: { id: string; name: string }[]): Promise<AIServiceResponse> {
        const catalogContext = recipes.map(r => `ID: ${r.id} | Nom: ${r.name}`).join('\n');
        const systemPrompt = `Tu es un expert UX pour l'app AfroCuisto. Ton rôle est de créer une section attractive pour la page d'accueil de l'application mobile.
Type de section : "${type}"
Thème/Objectif : "${theme}"

Catalogue disponible (Choisis UNIQUEMENT parmi ces IDs) :
${catalogContext}

Réponds avec un objet JSON PUR ayant EXACTEMENT cette structure :
{
  "title": "Titre accrocheur (ex: Spécialités Épicées)",
  "subtitle": "Un sous-titre invitant à la découverte",
  "type": "${type}",
  "page": "home",
  "recipe_ids": ["id1", "id2", "id3"], 
  "reasoning": "Explication courte du choix des plats"
}

IMPORTANT : Ne mets aucun texte avant ou après le JSON. Retourne entre 3 et 8 IDs de recettes pertinents.`;
        try {
            const text = await this.callModel('Génère le JSON de la section maintenant.', systemPrompt);
            return { data: this.extractJson(text) };
        } catch (err: any) {
            console.error('AI Generation error:', err);
            return { error: err.message };
        }
    }
}

export const aiService = new AIService();
