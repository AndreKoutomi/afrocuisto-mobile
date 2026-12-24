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
import {
    countChecks, findSources, readLink, toRecipeFields, writeRecipe,
    type AskOptions, type RecipeDraft, type RecipeSource, type ResearchRequest,
} from './recipeResearch';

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
        return (await this.ask(prompt, systemPrompt)).text;
    }

    private ask = async (prompt: string, systemPrompt: string, options: AskOptions = {}): Promise<{ text: string; urlRead: boolean }> => {
        const { data: { session } } = await supabase.auth.getSession();
        if (!session?.access_token) {
            throw new Error('Session administrateur expirée. Veuillez vous reconnecter.');
        }

        const model = this.getModel();
        const customApiKey = getStoredGeminiKey() || undefined;

        const response = await fetch('/api/ai', {
            method: 'POST',
            signal: options.signal,
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${session.access_token}`,
            },
            body: JSON.stringify({
                prompt,
                systemPrompt,
                model,
                customApiKey,
                json: options.json,
                temperature: options.temperature,
                url: options.url,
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
        return { text, urlRead: json?.urlRead === true };
    };

    async generateRecipeDetails(recipeName: string): Promise<AIServiceResponse> {
        const systemPrompt = `Tu es un chef expert en cuisine africaine.\nGénère les détails complets pour la recette : "${recipeName}".\nRéponds UNIQUEMENT en JSON valide avec ces clés :\n{\n  \"alias\": \"nom local\",\n  \"region\": \"région d'origine\",\n  \"category\": \"une parmi: ${CATEGORIES.map((c: any) => c.value).join(', ')}\",\n  \"difficulty\": \"Facile, Moyen ou Difficile\",\n  \"prep_time\": \"ex: 15 min\",\n  \"cook_time\": \"ex: 45 min\",\n  \"description\": \"2 phrases d'histoire/culture\",\n  \"technique_title\": \"titre technique\",\n  \"technique_description\": \"2 phrases d'explication\",\n  \"benefits\": \"bienfaits en 1 phrase\",\n  \"style\": \"style de cuisson\",\n  \"type\": \"type de plat\"\n}`;
        try {
            const text = await this.callModel('', systemPrompt);
            return { data: this.extractJson(text) };
        } catch (err: any) {
            return { error: err.message };
        }
    }

    readRecipeLink(url: string, dish: string, signal?: AbortSignal): Promise<RecipeSource> {
        return readLink(this.ask, url, dish, signal);
    }

    writeRecipe(request: ResearchRequest, sources: RecipeSource[], onStage?: (stage: 'write' | 'review') => void, signal?: AbortSignal): Promise<RecipeDraft> {
        return writeRecipe(this.ask, text => this.extractJson(text), request, sources, CATEGORIES.map(c => c.value), onStage, signal);
    }

    /** Remplissage en un clic du formulaire : sources trouvées seules, et nombre d’éléments à vérifier dans `toCheck`. */
    async generateFullRecipe(dishName: string, context?: string): Promise<AIServiceResponse> {
        try {
            const found = await findSources(dishName).catch(() => []);
            const draft = await this.writeRecipe(
                { dish: dishName, notes: context, mode: 'complete', detail: 'detailed' },
                found.filter(source => source.match).slice(0, 3),
            );
            return { data: { ...toRecipeFields(draft), toCheck: countChecks(draft), warnings: draft.warnings, sourceCount: draft.sources.length } };
        } catch (err: any) {
            return { error: err.message };
        }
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
        const systemPrompt = `Tu es un expert UX pour l'app Kokot. Ton rôle est de créer une section attractive pour la page d'accueil de l'application mobile.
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
