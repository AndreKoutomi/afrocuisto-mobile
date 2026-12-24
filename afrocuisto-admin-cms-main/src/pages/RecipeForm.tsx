/**
 * ============================================================================
 * EXPLICATION DU FICHIER POUR LES DÉBUTANTS
 * ============================================================================
 * Rôle principal : Formulaire massif permettant l'ajout ou la modification intégrale d'une recette (image, étapes, ingrédients, temps de cuisson, etc.).
 * 
 * Conseils de lecture :
 * - Cherchez les mots-clés "function" ou "const" pour voir les actions définies.
 * - Le mot "return" suivi de balises HTML (ex: <div>) indique un élément visuel (Composant React).
 * - "import" en haut signifie qu'on utilise des outils d'autres fichiers pour s'aider.
 * ============================================================================
 */

import { useEffect, useState } from 'react';
import { notify, showInfo } from '../lib/dialogs';
import { supabase, supabaseAdmin } from '../lib/supabase';
import { AdminSelect } from '../components/AdminSelect';
import { useNavigate, useParams, Link } from 'react-router-dom';
import { ArrowLeft, Save, ImagePlus, X, Clock, Flame, Globe, Tag, BookOpen, Sparkles, ChefHat, Leaf, Wand2, Zap, Youtube, Crop, Plus, Trash2, ArrowUp, ArrowDown, ListOrdered, ShoppingBasket, AlertCircle } from '../components/SolarIcons';
import { aiService } from '../lib/ai';
import { ImageCropModal } from '../components/ImageCropModal';

interface IngredientItem {
    name: string;
    amount: string;
    unit: string;
    isOptional?: boolean;
    substitute?: string;
}

function normalizeIngredients(raw: any): IngredientItem[] {
    if (!Array.isArray(raw)) return [];
    return raw.map((item: any) => ({
        name: String(item?.name || ''),
        amount: String(item?.amount ?? item?.quantity ?? ''),
        unit: String(item?.unit || ''),
        isOptional: Boolean(item?.isOptional),
        substitute: item?.substitute ? String(item.substitute) : '',
    }));
}

function normalizeSteps(raw: any): string[] {
    if (!Array.isArray(raw)) return [];
    return raw
        .map((s: any) =>
            typeof s === 'string'
                ? s
                : [s?.title, s?.description].filter(Boolean).join(' : ')
        )
        .filter((s: string) => s.trim().length > 0);
}

const COOKING_STEP_KEYWORDS = [
    'cuisson', 'cuire', 'ébullition', 'bouillir', 'friture', 'frire',
    'mijot', 'brais', 'grill', 'rôt', 'vapeur', 'étouffée',
    'chauff', 'four', 'dorer', 'poêle'
];

function splitRecipePhaseSteps(rawData: any): { prepSteps: string[]; cookSteps: string[] } {
    if (Array.isArray(rawData?.prep_steps) || Array.isArray(rawData?.cook_steps)) {
        const prepSteps = normalizeSteps(rawData?.prep_steps).map(s => s.replace(/^\[Préparation\]\s*/i, '').trim()).filter(Boolean);
        const cookSteps = normalizeSteps(rawData?.cook_steps).map(s => s.replace(/^\[Cuisson\]\s*/i, '').trim()).filter(Boolean);
        if (prepSteps.length > 0 || cookSteps.length > 0) {
            return { prepSteps, cookSteps };
        }
    }

    const prepSteps: string[] = [];
    const cookSteps: string[] = [];
    normalizeSteps(rawData?.steps ?? rawData).forEach((raw) => {
        if (/^\[Cuisson\]\s*/i.test(raw)) {
            cookSteps.push(raw.replace(/^\[Cuisson\]\s*/i, '').trim());
        } else if (/^\[Préparation\]\s*/i.test(raw)) {
            prepSteps.push(raw.replace(/^\[Préparation\]\s*/i, '').trim());
        } else {
            const titlePart = raw.split(':')[0]?.toLowerCase() || raw.toLowerCase();
            if (COOKING_STEP_KEYWORDS.some(kw => titlePart.includes(kw))) {
                cookSteps.push(raw.trim());
            } else {
                prepSteps.push(raw.trim());
            }
        }
    });
    return { prepSteps, cookSteps };
}

function mergeRecipePhaseSteps(prepSteps: string[], cookSteps: string[]): string[] {
    return [
        ...prepSteps.map(s => s.trim()).filter(Boolean).map(s => `[Préparation] ${s.replace(/^\[Préparation\]\s*/i, '')}`),
        ...cookSteps.map(s => s.trim()).filter(Boolean).map(s => `[Cuisson] ${s.replace(/^\[Cuisson\]\s*/i, '')}`),
    ];
}

const INITIAL_STATE = {
    name: '',
    alias: '',
    region: '',
    category: '',
    difficulty: 'Moyen',
    prep_time: '',
    cook_time: '',
    image: '',
    description: '',
    technique_title: '',
    technique_description: '',
    benefits: '',
    style: '',
    type: '',
    base: '',
    origine_humaine: '',
    video_url: '',
    is_kids: false,
    is_featured: false,
    diaspora_substitutes: '',
    suggested_sides: [] as string[],
    ingredients: [] as IngredientItem[],
    prep_steps: [] as string[],
    cook_steps: [] as string[],
    steps: [] as string[],
};

export const CATEGORIES = [
    { value: "Pâtes et Céréales (Wɔ̌)", label: "Pâtes et Céréales" },
    { value: "Sauces (Nùsúnnú)", label: "Sauces" },
    { value: "Plats de Résistance & Ragoûts", label: "Plats de Résistance" },
    { value: "Protéines & Grillades", label: "Protéines & Grillades" },
    { value: "Street Food & Snacks (Amuse-bouche)", label: "Street Food & Snacks" },
    { value: "Boissons & Douceurs", label: "Boissons & Douceurs" },
    { value: "Condiments & Accompagnements", label: "Condiments & Accompagnements" },
];

const DIFFICULTIES = ['Très Facile', 'Facile', 'Intermédiaire', 'Moyen', 'Difficile', 'Très Difficile', 'Extrême'];

/* ── reusable style tokens ── */
const inputStyle: React.CSSProperties = {
    height: '46px', width: '100%',
    borderRadius: '12px', border: '1.5px solid var(--border)',
    fontSize: '14px', fontWeight: 600, color: 'var(--text-main)',
    backgroundColor: 'var(--surface)', padding: '0 14px', outline: 'none',
    transition: 'border-color 0.2s', boxSizing: 'border-box',
};

const textareaStyle: React.CSSProperties = {
    ...inputStyle, height: 'auto', padding: '12px 14px', resize: 'vertical', lineHeight: 1.6,
};

const labelStyle: React.CSSProperties = {
    display: 'block', fontSize: '12px', fontWeight: 600,
    color: 'var(--text-muted)', marginBottom: '8px',
};

const cardStyle: React.CSSProperties = {
    background: 'var(--surface)', borderRadius: '20px',
    border: '1px solid var(--border)', boxShadow: 'var(--shadow-soft)',
    overflow: 'hidden',
};

const sectionHeader = (icon: React.ReactNode, title: string, subtitle: string, _iconBg?: string) => (
    <div style={{ padding: '20px 24px', borderBottom: '1px solid var(--border)', display: 'flex', alignItems: 'center', gap: '12px' }}>
        <div style={{ width: '36px', height: '36px', borderRadius: '10px', background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
            {icon}
        </div>
        <div>
            <p style={{ margin: 0, fontSize: '16px', fontWeight: 600, letterSpacing: '-0.01em', color: 'var(--text-main)' }}>{title}</p>
            <p style={{ margin: 0, fontSize: '13px', color: 'var(--text-muted)' }}>{subtitle}</p>
        </div>
    </div>
);

const Field = ({ label, children }: { label: string; children: React.ReactNode }) => (
    <div style={{ display: 'flex', flexDirection: 'column' }}>
        <label style={labelStyle}>{label}</label>
        {children}
    </div>
);

export function RecipeForm() {
    const { id } = useParams();
    const navigate = useNavigate();
    const [formData, setFormData] = useState(INITIAL_STATE);
    const [loading, setLoading] = useState(false);
    const [uploading, setUploading] = useState(false);
    const [initialLoading, setInitialLoading] = useState(!!id);
    const [aiLoading, setAiLoading] = useState(false);
    const [aiError, setAiError] = useState('');

    const [aiPrefilled, setAiPrefilled] = useState(false);
    const [cropSrc, setCropSrc] = useState<string | null>(null);

    useEffect(() => {
        if (id) {
            supabaseAdmin.from('recipes').select('*').eq('id', id).single().then(({ data, error }) => {
                if (data && !error) {
                    const { prepSteps, cookSteps } = splitRecipePhaseSteps(data);
                    setFormData({
                        ...INITIAL_STATE,
                        ...data,
                        ingredients: normalizeIngredients(data.ingredients),
                        prep_steps: prepSteps,
                        cook_steps: cookSteps,
                        steps: normalizeSteps(data.steps),
                    });
                }
                setInitialLoading(false);
            });
        } else {
            // Vérifier s'il y a des données IA à pré-remplir
            const aiData = sessionStorage.getItem('ai_recipe_prefill');
            if (aiData) {
                try {
                    const parsed = JSON.parse(aiData);
                    const { prepSteps, cookSteps } = splitRecipePhaseSteps(parsed);
                    setFormData(prev => ({
                        ...prev,
                        ...parsed,
                        ingredients: normalizeIngredients(parsed.ingredients),
                        prep_steps: prepSteps,
                        cook_steps: cookSteps,
                        steps: normalizeSteps(parsed.steps),
                    }));
                    setAiPrefilled(true);
                    sessionStorage.removeItem('ai_recipe_prefill');
                } catch (_) { }
            }
        }
    }, [id]);

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) => {
        setFormData(prev => ({ ...prev, [e.target.name]: e.target.value }));
    };

    const addIngredient = () => {
        setFormData(prev => ({
            ...prev,
            ingredients: [...prev.ingredients, { name: '', amount: '', unit: '', isOptional: false, substitute: '' }],
        }));
    };

    const updateIngredient = (index: number, patch: Partial<IngredientItem>) => {
        setFormData(prev => ({
            ...prev,
            ingredients: prev.ingredients.map((ing, i) => (i === index ? { ...ing, ...patch } : ing)),
        }));
    };

    const removeIngredient = (index: number) => {
        setFormData(prev => ({
            ...prev,
            ingredients: prev.ingredients.filter((_, i) => i !== index),
        }));
    };

    const addPhaseStep = (phase: 'prep' | 'cook') => {
        setFormData(prev => phase === 'prep'
            ? { ...prev, prep_steps: [...prev.prep_steps, ''] }
            : { ...prev, cook_steps: [...prev.cook_steps, ''] }
        );
    };

    const updatePhaseStep = (phase: 'prep' | 'cook', index: number, value: string) => {
        setFormData(prev => phase === 'prep'
            ? { ...prev, prep_steps: prev.prep_steps.map((s, i) => (i === index ? value : s)) }
            : { ...prev, cook_steps: prev.cook_steps.map((s, i) => (i === index ? value : s)) }
        );
    };

    const removePhaseStep = (phase: 'prep' | 'cook', index: number) => {
        setFormData(prev => phase === 'prep'
            ? { ...prev, prep_steps: prev.prep_steps.filter((_, i) => i !== index) }
            : { ...prev, cook_steps: prev.cook_steps.filter((_, i) => i !== index) }
        );
    };

    const movePhaseStep = (phase: 'prep' | 'cook', index: number, direction: 'up' | 'down') => {
        const target = direction === 'up' ? index - 1 : index + 1;
        setFormData(prev => {
            const list = phase === 'prep' ? prev.prep_steps : prev.cook_steps;
            if (target < 0 || target >= list.length) return prev;
            const next = [...list];
            const [moved] = next.splice(index, 1);
            next.splice(target, 0, moved);
            return phase === 'prep' ? { ...prev, prep_steps: next } : { ...prev, cook_steps: next };
        });
    };

    const switchStepPhase = (from: 'prep' | 'cook', index: number) => {
        setFormData(prev => {
            const source = from === 'prep' ? [...prev.prep_steps] : [...prev.cook_steps];
            const [item] = source.splice(index, 1);
            if (item === undefined) return prev;
            if (from === 'prep') {
                return { ...prev, prep_steps: source, cook_steps: [...prev.cook_steps, item] };
            }
            return { ...prev, cook_steps: source, prep_steps: [...prev.prep_steps, item] };
        });
    };

    const handleImageUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        e.target.value = '';
        if (!file) return;

        const reader = new FileReader();
        reader.onload = () => {
            if (typeof reader.result === 'string') {
                setCropSrc(reader.result);
            }
        };
        reader.readAsDataURL(file);
    };

    const handleCroppedUpload = async (croppedBlob: Blob) => {
        setCropSrc(null);
        const filePath = `recipe_${Date.now()}_${Math.random().toString(36).slice(2, 8)}.jpg`;
        setUploading(true);
        try {
            const { error: uploadError } = await supabaseAdmin.storage
                .from('recipe-images')
                .upload(filePath, croppedBlob, { contentType: 'image/jpeg' });
            if (uploadError) throw uploadError;
            const { data } = supabase.storage.from('recipe-images').getPublicUrl(filePath);
            setFormData(prev => ({ ...prev, image: data.publicUrl }));
        } catch (err) {
            console.error('Upload error:', err);
            notify('L’image n’a pas pu être envoyée.', 'error');
        } finally {
            setUploading(false);
        }
    };

    const handleAIFill = async () => {
        if (!formData.name.trim()) { notify('Entrez d’abord le nom du plat.', 'error'); return; }
        setAiLoading(true);
        setAiError('');
        try {
            const { data, error } = await aiService.generateFullRecipe(formData.name);
            if (data) {
                const ingredients = normalizeIngredients(data.ingredients);
                const { prepSteps, cookSteps } = splitRecipePhaseSteps(data);
                const steps = mergeRecipePhaseSteps(prepSteps, cookSteps);
                setFormData(prev => ({
                    ...prev,
                    alias: data.alias || prev.alias,
                    region: data.region || prev.region,
                    category: data.category || prev.category,
                    difficulty: data.difficulty || prev.difficulty,
                    prep_time: data.prep_time || prev.prep_time,
                    cook_time: data.cook_time || prev.cook_time,
                    description: data.description || prev.description,
                    technique_title: data.technique_title || prev.technique_title,
                    technique_description: data.technique_description || prev.technique_description,
                    benefits: data.benefits || prev.benefits,
                    style: data.style || prev.style,
                    type: data.type || prev.type,
                    base: data.base || prev.base,
                    name: prev.name,
                    ingredients,
                    prep_steps: prepSteps,
                    cook_steps: cookSteps,
                    steps,
                }));
                setAiPrefilled(true);
                if (ingredients.length === 0 || steps.length === 0) {
                    setAiError('La fiche a été générée, mais les ingrédients ou les étapes sont incomplets. Réessayez pour compléter la recette.');
                } else if (!data.sourceCount) {
                    setAiError('Aucune source trouvée pour ce plat : l’IA a écrit de mémoire. Vérifiez toute la fiche, ou passez par « Générer avec l’IA » dans Recettes pour donner un lien.');
                } else if (data.toCheck > 0 || data.warnings.length > 0) {
                    setAiError([
                        data.toCheck > 0 ? `${data.toCheck} élément${data.toCheck > 1 ? 's ne sont pas confirmés' : ' n’est pas confirmé'} par les sources : relisez la fiche.` : '',
                        ...data.warnings,
                    ].filter(Boolean).join(' '));
                }
            } else {
                setAiError(error || 'La génération IA a échoué. Réessayez.');
            }
        } catch (error: any) {
            setAiError(error?.message || 'La génération IA a échoué. Réessayez.');
        } finally {
            setAiLoading(false);
        }
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        const mergedSteps = mergeRecipePhaseSteps(formData.prep_steps || [], formData.cook_steps || []);
        const cleanData = {
            ...formData,
            ingredients: (formData.ingredients || []).filter(i => i.name.trim().length > 0),
            suggested_sides: (formData.suggested_sides || []).map(side => side.trim()).filter(Boolean),
            steps: mergedSteps,
        };
        // `servings`, `prep_steps`, and `cook_steps` are UI/wizard helpers and not columns in recipes.
        delete (cleanData as any).servings;
        delete (cleanData as any).prep_steps;
        delete (cleanData as any).cook_steps;

        let createdRecipeId: string | null = null;
        const trySave = async (data: Record<string, any>) => {
            if (id) {
                return supabaseAdmin.from('recipes').update(data).eq('id', id);
            } else {
                createdRecipeId = `rec_${Date.now()}`;
                (data as any).id = createdRecipeId;
                return supabaseAdmin.from('recipes').insert([data]);
            }
        };

        const publishNewRecipeNotification = async () => {
            if (id || !createdRecipeId) return;
            const region = cleanData.region?.trim() || 'Terroir';
            const prep = cleanData.prep_time?.trim() || '30 min';
            const desc = (cleanData.description || '').trim();
            const snippet = desc.length > 90 ? `${desc.slice(0, 87)}...` : desc;
            await supabaseAdmin.from('app_notifications').insert([{
                title: `Nouvelle recette : ${cleanData.name}`,
                body: snippet
                    ? `${region} • ${prep} — ${snippet}`
                    : `${region} • ${prep} — Découvrez ce nouveau plat authentique sur Kokot.`,
                action_route: `recipe:${createdRecipeId}`,
                is_active: true,
            }]);
        };

        try {
            let { error } = await trySave({ ...cleanData });

            // Si une colonne (video_url ou is_kids) n'existe pas encore en BDD, réessayer sans elle
            if (error && (error.message?.includes('video_url') || error.message?.includes('is_kids') || (error as any).code === '42703')) {
                console.warn('Colonne video_url ou is_kids absente — sauvegarde sans ces champs.');
                const dataFallback = { ...cleanData };
                delete (dataFallback as any).video_url;
                delete (dataFallback as any).is_kids;
                const retry = await trySave(dataFallback);
                if (!retry.error) {
                    await publishNewRecipeNotification();
                    await showInfo({
                        title: 'Recette enregistrée, sauf certains champs',
                        message: 'La vidéo et l’option « Recette Enfants » n’ont pas pu être enregistrées : leurs colonnes n’existent pas encore dans la base. Pour les activer, exécutez ce SQL dans Supabase :',
                        code: 'ALTER TABLE recipes ADD COLUMN IF NOT EXISTS is_kids BOOLEAN NOT NULL DEFAULT false;\nALTER TABLE recipes ADD COLUMN IF NOT EXISTS video_url TEXT;',
                    });
                    navigate('/recipes');
                    return;
                }
                error = retry.error;
            }

            if (error) throw error;
            await publishNewRecipeNotification();
            navigate('/recipes');
        } catch (err) {
            console.error('Save error:', err);
            const message = err instanceof Error ? err.message : String(err || 'Erreur inconnue');
            notify(`Enregistrement impossible : ${message}`, 'error');
        } finally {
            setLoading(false);
        }
    };

    if (initialLoading) return <div className="center-content"><div className="loader"></div></div>;

    return (
        <div style={{ width: '100%', boxSizing: 'border-box' }}>

            {/* ── Header ── */}
            <div className="recipe-form-header" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '28px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
                    <Link to="/recipes" style={{
                        display: 'flex', alignItems: 'center', justifyContent: 'center',
                        width: '40px', height: '40px', borderRadius: '12px',
                        background: 'var(--fill)', border: 'none', color: 'var(--text-secondary)',
                        textDecoration: 'none', transition: 'background 0.15s',
                    }}>
                        <ArrowLeft size={18} />
                    </Link>
                    <div>
                        <p style={{ margin: 0, fontSize: '12px', fontWeight: 600, color: 'var(--text-faint)' }}>Recettes</p>


                    </div>
                </div>
                <button
                    type="button"
                    onClick={handleSubmit as any}
                    disabled={loading}
                    style={{
                        display: 'inline-flex', alignItems: 'center', gap: '8px',
                        background: 'var(--primary)', color: '#fff', border: 'none',
                        borderRadius: '14px', padding: '12px 24px',
                        fontSize: '14px', fontWeight: 600, cursor: loading ? 'not-allowed' : 'pointer',
                        opacity: loading ? 0.7 : 1,
                        boxShadow: '0 4px 16px rgba(0, 0, 0, 0.15)',
                    }}
                >
                    {loading
                        ? <div className="loader" style={{ width: 18, height: 18, borderLeftColor: '#fff' }} />
                        : <><Save size={17} /> Enregistrer</>
                    }
                </button>
            </div>

            <form onSubmit={handleSubmit} className="grid-form-layout" style={{ display: 'grid', gridTemplateColumns: '1fr 360px', gap: '20px', alignItems: 'start' }}>
                {/* ══ LEFT COLUMN ══ */}
                <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>

                    {/* Bandeau pré-remplissage IA */}
                    {aiPrefilled && (
                        <div style={{
                            borderRadius: '16px',
                            background: 'var(--primary-soft)',
                            border: '1.5px solid var(--warning-soft)',
                            padding: '14px 18px',
                            display: 'flex', alignItems: 'center', gap: '12px',
                        }}>
                            <div style={{ width: '34px', height: '34px', borderRadius: '10px', background: 'linear-gradient(135deg, var(--primary), var(--primary))', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                                <Sparkles size={16} color="#fff" />
                            </div>
                            <div style={{ flex: 1 }}>
                                <p style={{ margin: 0, fontSize: '13px', fontWeight: 600, color: 'var(--warning)' }}>Pré-rempli par l'Assistant IA ✨</p>
                                <p style={{ margin: '2px 0 0', fontSize: '12px', color: 'var(--warning)' }}>Vérifiez et complétez les champs — ajoutez notamment une photo du plat.</p>
                            </div>
                            <button onClick={() => setAiPrefilled(false)} style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-faint)', padding: '4px' }}>
                                <X size={15} />
                            </button>
                        </div>
                    )}

                    {/* Panel: Identity */}
                    <div style={cardStyle}>
                        {sectionHeader(<ChefHat size={18} color="var(--primary)" />, 'Identité du plat', 'Nom, alias et classification', 'var(--primary-soft)')}
                        <div style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '18px' }}>
                            <Field label="Nom de la recette *">
                                <div style={{ display: 'flex', gap: '10px' }}>
                                    <input required name="name" value={formData.name} onChange={handleChange} placeholder="Ex: Amiwo, Gbegiri, Aloko..." style={{ ...inputStyle, flex: 1 }} />
                                    <button
                                        type="button"
                                        onClick={handleAIFill}
                                        disabled={aiLoading}
                                        style={{
                                            ...inputStyle,
                                            width: 'auto',
                                            padding: '0 16px',
                                            background: aiLoading ? 'var(--fill)' : 'linear-gradient(135deg, var(--primary), var(--primary))',
                                            color: aiLoading ? 'var(--text-faint)' : '#fff',
                                            border: 'none',
                                            cursor: aiLoading ? 'not-allowed' : 'pointer',
                                            display: 'flex', alignItems: 'center', gap: '8px',
                                            boxShadow: aiLoading ? 'none' : '0 4px 12px rgba(0, 0, 0, 0.12)',
                                        }}
                                    >
                                        {aiLoading ? <Zap size={14} className="animate-spin" /> : <Wand2 size={14} />}
                                        <span style={{ whiteSpace: 'nowrap' }}>{aiLoading ? 'IA en cours...' : 'Remplir par l\'IA'}</span>
                                    </button>
                                </div>
                                {aiError && (
                                    <div role="alert" style={{ display: 'flex', alignItems: 'flex-start', gap: '8px', marginTop: '8px', padding: '10px 12px', borderRadius: '10px', background: 'var(--warning-soft)', color: 'var(--warning)', fontSize: '12px', lineHeight: 1.5 }}>
                                        <AlertCircle size={15} style={{ flexShrink: 0, marginTop: '1px' }} />
                                        <span style={{ flex: 1 }}>{aiError}</span>
                                        <button type="button" onClick={handleAIFill} disabled={aiLoading} style={{ border: 0, background: 'transparent', color: 'var(--warning)', fontSize: '12px', fontWeight: 600, cursor: aiLoading ? 'wait' : 'pointer', whiteSpace: 'nowrap' }}>
                                            Réessayer
                                        </button>
                                    </div>
                                )}
                            </Field>
                            <div className="grid-2-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px' }}>
                                <Field label="Alias / Nom local">
                                    <input name="alias" value={formData.alias || ''} onChange={handleChange} placeholder="Nom en langue locale" style={inputStyle} />
                                </Field>
                                <Field label="Catégorie">
                                    <AdminSelect
                                        ariaLabel="Catégorie de la recette"
                                        value={formData.category || ''}
                                        onChange={value => setFormData(prev => ({ ...prev, category: value }))}
                                        options={[
                                            { value: '', label: 'Sélectionner...' },
                                            ...CATEGORIES.map(category => ({ value: category.value, label: category.label })),
                                        ]}
                                        style={{ width: '100%' }}
                                        triggerStyle={{ height: '46px' }}
                                    />
                                </Field>
                            </div>
                            <div className="grid-2-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px' }}>
                                <Field label="Type de Plat">
                                    <input name="type" value={formData.type || ''} onChange={handleChange} placeholder="Plat principal, Dessert..." style={inputStyle} />
                                </Field>
                                <Field label="Style de Cuisson">
                                    <input name="style" value={formData.style || ''} onChange={handleChange} placeholder="Braisé, Vapeur, Frit..." style={inputStyle} />
                                </Field>
                            </div>
                            <div className="grid-2-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px' }}>
                                <Field label="Ingrédient de Base">
                                    <input name="base" value={formData.base || ''} onChange={handleChange} placeholder="Maïs, Manioc, Poulet..." style={inputStyle} />
                                </Field>
                                <Field label="Origine Culturelle">
                                    <input name="origine_humaine" value={formData.origine_humaine || ''} onChange={handleChange} placeholder="Fon, Mina, Yoruba..." style={inputStyle} />
                                </Field>
                            </div>
                        </div>
                    </div>

                    {/* Panel: Description */}
                    <div style={cardStyle}>
                        {sectionHeader(<BookOpen size={18} color="var(--primary)" />, "Détails de la recette", "Description, technique et bénéfices", "var(--primary-soft)")}
                        <div style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '18px' }}>
                            <Field label="Description / Introduction">
                                <textarea
                                    name="description"
                                    value={formData.description || ''}
                                    onChange={handleChange}
                                    rows={4}
                                    placeholder="Décrivez le plat, son histoire, son contexte culturel..."
                                    style={textareaStyle}
                                />
                            </Field>
                            <div className="grid-2-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px' }}>
                                <Field label="Technique — Titre">
                                    <input name="technique_title" value={formData.technique_title || ''} onChange={handleChange} placeholder="Ex: La cuisson à l'étouffée" style={inputStyle} />
                                </Field>
                                <Field label="Bienfaits Nutritionnels">
                                    <input name="benefits" value={formData.benefits || ''} onChange={handleChange} placeholder="Ex: Riche en fibres, protéines..." style={inputStyle} />
                                </Field>
                            </div>
                            <Field label="Technique — Description">
                                <textarea
                                    name="technique_description"
                                    value={formData.technique_description || ''}
                                    onChange={handleChange}
                                    rows={3}
                                    placeholder="Détaillez la technique de préparation..."
                                    style={textareaStyle}
                                />
                            </Field>

                            <Field label="Alternative diaspora">
                                <textarea
                                    name="diaspora_substitutes"
                                    value={formData.diaspora_substitutes || ''}
                                    onChange={handleChange}
                                    rows={2}
                                    placeholder="Ex: Hors d’Afrique, remplacez la farine de maïs locale par de la polenta fine."
                                    style={textareaStyle}
                                />
                            </Field>
                            <Field label="Accompagnements recommandés (un par ligne)">
                                <textarea
                                    value={(formData.suggested_sides || []).join('\n')}
                                    onChange={e => setFormData(prev => ({ ...prev, suggested_sides: e.target.value.split('\n') }))}
                                    rows={3}
                                    placeholder={'Sauce piment\nJus de bissap'}
                                    style={textareaStyle}
                                />
                            </Field>

                            <label
                                htmlFor="recipe_is_featured"
                                style={{
                                    display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px',
                                    padding: '14px 16px', borderRadius: '14px', marginBottom: '14px', cursor: 'pointer',
                                    background: formData.is_featured ? 'color-mix(in srgb, var(--primary) 8%, transparent)' : 'var(--surface-hover)',
                                    border: formData.is_featured ? '1.5px solid var(--primary)' : '1px solid var(--border)',
                                }}
                            >
                                <div>
                                    <div style={{ fontSize: '14px', fontWeight: 600, color: 'var(--text-main)' }}>Mettre en avant</div>
                                    <div style={{ fontSize: '12px', color: 'var(--text-muted)', marginTop: '2px' }}>
                                        Proposée dans le grand carrousel de l’accueil quand aucune recette n’y est choisie à la main.
                                    </div>
                                </div>
                                <input
                                    id="recipe_is_featured"
                                    type="checkbox"
                                    checked={Boolean(formData.is_featured)}
                                    onChange={e => setFormData(prev => ({ ...prev, is_featured: e.target.checked }))}
                                    style={{ width: '20px', height: '20px', accentColor: 'var(--primary)', cursor: 'pointer', flexShrink: 0 }}
                                />
                            </label>

                            {/* ── Recette dédiée aux enfants ── */}
                            <div
                                style={{
                                    display: 'flex',
                                    alignItems: 'center',
                                    justifyContent: 'space-between',
                                    gap: '12px',
                                    padding: '14px 16px',
                                    borderRadius: '14px',
                                    background: Boolean((formData as any).is_kids) ? '#FEF9C3' : 'var(--surface-hover)',
                                    border: Boolean((formData as any).is_kids) ? '1.5px solid #F5A800' : '1px solid var(--border)',
                                    marginBottom: '14px',
                                }}
                            >
                                <div>
                                    <label
                                        htmlFor="recipe_is_kids"
                                        style={{ display: 'block', fontSize: '14px', fontWeight: 600, color: 'var(--text-main)', cursor: 'pointer' }}
                                    >
                                        Recette dédiée aux enfants
                                    </label>
                                    <div style={{ fontSize: '12px', color: 'var(--text-muted)', marginTop: '2px' }}>
                                        Activée : la recette n’apparaît QUE dans la page Enfants de l’app.
                                    </div>
                                </div>
                                <input
                                    id="recipe_is_kids"
                                    type="checkbox"
                                    checked={Boolean((formData as any).is_kids)}
                                    onChange={(e) => setFormData(prev => ({ ...prev, is_kids: e.target.checked }))}
                                    style={{ width: '20px', height: '20px', accentColor: '#F5A800', cursor: 'pointer', flexShrink: 0 }}
                                />
                            </div>

                            {/* ── Vidéo YouTube ── */}
                            <Field label="Lien Vidéo YouTube">
                                <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                                    <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                                        <Youtube size={16} color="#ff0000" style={{ position: 'absolute', left: '13px', flexShrink: 0 }} />
                                        <input
                                            name="video_url"
                                            value={(formData as any).video_url || ''}
                                            onChange={handleChange}
                                            placeholder="https://www.youtube.com/watch?v=... ou https://youtu.be/..."
                                            style={{ ...inputStyle, paddingLeft: '38px', fontSize: '13px' }}
                                        />
                                    </div>
                                    {/* Prévisualisation */}
                                    {(() => {
                                        const url = (formData as any).video_url || '';
                                        let embedId = '';
                                        if (url.includes('youtu.be/')) {
                                            embedId = url.split('youtu.be/')[1]?.split('?')[0];
                                        } else if (url.includes('v=')) {
                                            embedId = url.split('v=')[1]?.split('&')[0];
                                        }
                                        if (!embedId) return null;
                                        return (
                                            <div style={{ borderRadius: '12px', overflow: 'hidden', border: '1.5px solid var(--border)', aspectRatio: '16/9', position: 'relative', background: '#000' }}>
                                                <iframe
                                                    src={`https://www.youtube.com/embed/${embedId}`}
                                                    style={{ width: '100%', height: '100%', border: 'none', position: 'absolute', inset: 0 }}
                                                    allowFullScreen
                                                    title="Aperçu vidéo"
                                                />
                                            </div>
                                        );
                                    })()}
                                    <p style={{ fontSize: '12px', color: 'var(--text-faint)', fontStyle: 'italic', margin: 0 }}>
                                        Copiez l'URL complète de la vidéo YouTube. Elle sera affichée sur la page détail du plat dans l'app.
                                    </p>
                                </div>
                            </Field>
                        </div>
                    </div>

                    {/* Panel: Ingrédients */}
                    <div style={cardStyle}>
                        <div style={{ padding: '20px 24px', borderBottom: '1px solid var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap' }}>
                            <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                <div style={{ width: '36px', height: '36px', borderRadius: '11px', background: 'var(--success-soft)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                                    <ShoppingBasket size={18} color="var(--success)" />
                                </div>
                                <div>
                                    <p style={{ margin: 0, fontSize: '15px', fontWeight: 600, color: 'var(--text-main)' }}>
                                        Ingrédients ({formData.ingredients.length})
                                    </p>
                                    <p style={{ margin: 0, fontSize: '12px', color: 'var(--text-faint)', fontWeight: 500 }}>
                                        Ajoutez, modifiez ou retirez les ingrédients du plat
                                    </p>
                                </div>
                            </div>
                            <button
                                type="button"
                                onClick={addIngredient}
                                className="btn btn-secondary"
                                style={{ padding: '8px 12px', fontSize: '12px' }}
                            >
                                <Plus size={14} /> Ajouter un ingrédient
                            </button>
                        </div>

                        <div style={{ padding: '20px 24px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                            {formData.ingredients.length === 0 ? (
                                <div style={{ textAlign: 'center', padding: '24px', borderRadius: '12px', background: 'var(--surface-hover)', border: '1px dashed var(--border)', color: 'var(--text-faint)', fontSize: '13px' }}>
                                    Aucun ingrédient ajouté. Cliquez sur « Ajouter un ingrédient » pour commencer.
                                </div>
                            ) : (
                                formData.ingredients.map((ing, idx) => (
                                    <div
                                        key={idx}
                                        style={{
                                            padding: '12px',
                                            borderRadius: '14px',
                                            border: '1px solid var(--border)',
                                            background: 'var(--surface-hover)',
                                            display: 'flex',
                                            flexDirection: 'column',
                                            gap: '10px',
                                        }}
                                    >
                                        <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr 1fr auto', gap: '8px', alignItems: 'center' }}>
                                            <input
                                                value={ing.name}
                                                onChange={(e) => updateIngredient(idx, { name: e.target.value })}
                                                placeholder="Nom de l'ingrédient"
                                                style={{ ...inputStyle, height: '40px', fontSize: '13px' }}
                                            />
                                            <input
                                                value={ing.amount}
                                                onChange={(e) => updateIngredient(idx, { amount: e.target.value })}
                                                placeholder="Qté (ex: 500)"
                                                style={{ ...inputStyle, height: '40px', fontSize: '13px' }}
                                            />
                                            <input
                                                value={ing.unit}
                                                onChange={(e) => updateIngredient(idx, { unit: e.target.value })}
                                                placeholder="Unité (g, ml...)"
                                                style={{ ...inputStyle, height: '40px', fontSize: '13px' }}
                                            />
                                            <button
                                                type="button"
                                                onClick={() => removeIngredient(idx)}
                                                title="Retirer cet ingrédient"
                                                style={{
                                                    width: '36px', height: '36px', borderRadius: '10px',
                                                    background: 'var(--danger-soft)', color: 'var(--danger)', border: 'none',
                                                    display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer',
                                                }}
                                            >
                                                <Trash2 size={15} />
                                            </button>
                                        </div>
                                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap' }}>
                                            <input
                                                value={ing.substitute || ''}
                                                onChange={(e) => updateIngredient(idx, { substitute: e.target.value })}
                                                placeholder="Substitut diaspora (optionnel)"
                                                style={{ ...inputStyle, height: '34px', fontSize: '12px', flex: '1 1 200px' }}
                                            />
                                            <label style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '12px', fontWeight: 600, color: 'var(--text-secondary)', cursor: 'pointer' }}>
                                                <input
                                                    type="checkbox"
                                                    checked={Boolean(ing.isOptional)}
                                                    onChange={(e) => updateIngredient(idx, { isOptional: e.target.checked })}
                                                    style={{ accentColor: 'var(--primary)' }}
                                                />
                                                Optionnel
                                            </label>
                                        </div>
                                    </div>
                                ))
                            )}
                        </div>
                    </div>

                    {/* Panel: Étapes de préparation & Étapes de cuisson séparées */}
                    {(['prep', 'cook'] as const).map((phase) => {
                        const isPrep = phase === 'prep';
                        const phaseList = isPrep ? formData.prep_steps : formData.cook_steps;
                        return (
                            <div key={phase} style={cardStyle}>
                                <div style={{ padding: '20px 24px', borderBottom: '1px solid var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap' }}>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                        <div style={{
                                            width: '36px', height: '36px', borderRadius: '11px',
                                            background: isPrep ? 'var(--primary-soft)' : 'var(--warning-soft)',
                                            display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0,
                                        }}>
                                            {isPrep ? <ListOrdered size={18} color="var(--primary)" /> : <Flame size={18} color="var(--warning)" />}
                                        </div>
                                        <div>
                                            <p style={{ margin: 0, fontSize: '15px', fontWeight: 600, color: 'var(--text-main)' }}>
                                                {isPrep ? `Étapes de préparation (${phaseList.length})` : `Étapes de cuisson (${phaseList.length})`}
                                            </p>
                                            <p style={{ margin: 0, fontSize: '12px', color: 'var(--text-faint)', fontWeight: 500 }}>
                                                {isPrep
                                                    ? 'Nettoyage, découpe, mélange, marinade, dressage (affiché dans le bouton Préparation)'
                                                    : 'Ébullition, friture, mijotage, four, vapeur (affiché dans le bouton Cuisson)'}
                                            </p>
                                        </div>
                                    </div>
                                    <button
                                        type="button"
                                        onClick={() => addPhaseStep(phase)}
                                        className="btn btn-secondary"
                                        style={{ padding: '8px 12px', fontSize: '12px' }}
                                    >
                                        <Plus size={14} /> {isPrep ? 'Ajouter une étape de préparation' : 'Ajouter une étape de cuisson'}
                                    </button>
                                </div>

                                <div style={{ padding: '20px 24px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                                    {phaseList.length === 0 ? (
                                        <div style={{ textAlign: 'center', padding: '24px', borderRadius: '12px', background: 'var(--surface-hover)', border: '1px dashed var(--border)', color: 'var(--text-faint)', fontSize: '13px' }}>
                                            {isPrep
                                                ? 'Aucune étape de préparation ajoutée.'
                                                : 'Aucune étape de cuisson ajoutée (laisser vide si recette sans cuisson).'}
                                        </div>
                                    ) : (
                                        phaseList.map((stepText, idx) => (
                                            <div
                                                key={`${phase}-${idx}`}
                                                style={{
                                                    display: 'flex',
                                                    alignItems: 'flex-start',
                                                    gap: '10px',
                                                    padding: '12px',
                                                    borderRadius: '14px',
                                                    border: '1px solid var(--border)',
                                                    background: 'var(--surface-hover)',
                                                }}
                                            >
                                                <div style={{
                                                    width: '28px', height: '28px', borderRadius: '9px',
                                                    background: isPrep ? 'var(--primary)' : 'var(--primary)', color: '#fff',
                                                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                    fontSize: '12px', fontWeight: 600, flexShrink: 0, marginTop: '4px',
                                                }}>
                                                    {idx + 1}
                                                </div>
                                                <textarea
                                                    rows={2}
                                                    value={stepText}
                                                    onChange={(e) => updatePhaseStep(phase, idx, e.target.value)}
                                                    placeholder={isPrep ? `Étape de préparation ${idx + 1}...` : `Étape de cuisson ${idx + 1}...`}
                                                    style={{ ...textareaStyle, fontSize: '13px', flex: 1, minHeight: '60px' }}
                                                />
                                                <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', flexShrink: 0 }}>
                                                    <button
                                                        type="button"
                                                        onClick={() => movePhaseStep(phase, idx, 'up')}
                                                        disabled={idx === 0}
                                                        title="Monter"
                                                        style={{
                                                            width: '30px', height: '28px', borderRadius: '8px',
                                                            border: '1px solid var(--border)', background: 'var(--surface)',
                                                            display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                            cursor: idx === 0 ? 'not-allowed' : 'pointer', opacity: idx === 0 ? 0.4 : 1,
                                                        }}
                                                    >
                                                        <ArrowUp size={13} />
                                                    </button>
                                                    <button
                                                        type="button"
                                                        onClick={() => movePhaseStep(phase, idx, 'down')}
                                                        disabled={idx === phaseList.length - 1}
                                                        title="Descendre"
                                                        style={{
                                                            width: '30px', height: '28px', borderRadius: '8px',
                                                            border: '1px solid var(--border)', background: 'var(--surface)',
                                                            display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                            cursor: idx === phaseList.length - 1 ? 'not-allowed' : 'pointer',
                                                            opacity: idx === phaseList.length - 1 ? 0.4 : 1,
                                                        }}
                                                    >
                                                        <ArrowDown size={13} />
                                                    </button>
                                                    <button
                                                        type="button"
                                                        onClick={() => switchStepPhase(phase, idx)}
                                                        title={isPrep ? 'Basculer vers Cuisson' : 'Basculer vers Préparation'}
                                                        style={{
                                                            width: '30px', height: '28px', borderRadius: '8px',
                                                            border: '1px solid var(--border)', background: 'var(--surface)',
                                                            color: isPrep ? 'var(--warning)' : 'var(--primary)',
                                                            display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                            cursor: 'pointer', fontSize: '12px', fontWeight: 600,
                                                        }}
                                                    >
                                                        {isPrep ? <Flame size={13} /> : <ListOrdered size={13} />}
                                                    </button>
                                                    <button
                                                        type="button"
                                                        onClick={() => removePhaseStep(phase, idx)}
                                                        title="Supprimer cette étape"
                                                        style={{
                                                            width: '30px', height: '28px', borderRadius: '8px',
                                                            background: 'var(--danger-soft)', color: 'var(--danger)', border: 'none',
                                                            display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer',
                                                        }}
                                                    >
                                                        <Trash2 size={13} />
                                                    </button>
                                                </div>
                                            </div>
                                        ))
                                    )}
                                </div>
                            </div>
                        );
                    })}
                </div>

                {/* ══ RIGHT COLUMN ══ */}
                <div className="sidebar-panel" style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>

                    {/* Panel: Image */}
                    <div style={cardStyle}>
                        {sectionHeader(<Globe size={18} color="var(--primary)" />, "Informations culturelles", "Origine et contexte historique", "var(--success-soft)")}
                        <div style={{ padding: '20px' }}>
                            {formData.image ? (
                                <div style={{ position: 'relative', borderRadius: '14px', overflow: 'hidden', background: 'var(--fill)', border: '1px solid var(--border)' }}>
                                    <img
                                        src={formData.image}
                                        alt="Aperçu"
                                        style={{ width: '100%', height: 'auto', maxHeight: '340px', objectFit: 'contain', display: 'block', margin: '0 auto' }}
                                        onError={e => { e.currentTarget.style.display = 'none'; }}
                                    />
                                    <div style={{ position: 'absolute', top: '10px', right: '10px', display: 'flex', gap: '6px' }}>
                                        <button
                                            type="button"
                                            onClick={() => setCropSrc(formData.image)}
                                            title="Recadrer l'image"
                                            style={{
                                                height: '30px', padding: '0 10px', borderRadius: '999px',
                                                background: 'rgba(0,0,0,0.55)', border: 'none',
                                                cursor: 'pointer', color: '#fff', fontSize: '11.5px', fontWeight: 600,
                                                display: 'flex', alignItems: 'center', gap: '5px',
                                                backdropFilter: 'blur(4px)',
                                            }}
                                        >
                                            <Crop size={13} /> Recadrer
                                        </button>
                                        <button
                                            type="button"
                                            onClick={() => setFormData(prev => ({ ...prev, image: '' }))}
                                            title="Supprimer l'image"
                                            style={{
                                                width: '30px', height: '30px', borderRadius: '50%',
                                                background: 'rgba(0,0,0,0.55)', border: 'none',
                                                cursor: 'pointer', color: '#fff',
                                                display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                backdropFilter: 'blur(4px)',
                                            }}
                                        >
                                            <X size={14} />
                                        </button>
                                    </div>
                                </div>
                            ) : (
                                <label style={{
                                    display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center',
                                    gap: '10px', padding: '32px 20px',
                                    background: 'var(--surface-hover)', border: '2px dashed var(--border)',
                                    borderRadius: '14px', cursor: 'pointer', transition: 'border-color 0.2s',
                                }}>
                                    <input type="file" accept="image/*" onChange={handleImageUpload} style={{ display: 'none' }} />
                                    {uploading ? (
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: 'var(--text-muted)' }}>
                                            <div className="loader" style={{ width: 16, height: 16 }} />
                                            <span style={{ fontSize: '13px', fontWeight: 600 }}>Téléchargement...</span>
                                        </div>
                                    ) : (
                                        <>
                                            <div style={{ width: '44px', height: '44px', borderRadius: '12px', background: 'var(--fill)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                                <ImagePlus size={22} color="var(--text-faint)" />
                                            </div>
                                            <div style={{ textAlign: 'center' }}>
                                                <p style={{ margin: 0, fontSize: '13px', fontWeight: 600, color: 'var(--text-secondary)' }}>Cliquer pour uploader</p>
                                                <p style={{ margin: '3px 0 0', fontSize: '12px', color: 'var(--text-faint)' }}>JPG, PNG, GIF — max 5 MB</p>
                                            </div>
                                        </>
                                    )}
                                </label>
                            )}

                            <div style={{ marginTop: '12px' }}>
                                <label style={labelStyle}>Ou coller une URL</label>
                                <input
                                    name="image"
                                    value={formData.image || ''}
                                    onChange={handleChange}
                                    placeholder="https://..."
                                    style={{ ...inputStyle, fontSize: '12px', color: 'var(--text-muted)' }}
                                />
                            </div>
                        </div>
                    </div>

                    {/* Panel: Details */}
                    <div style={cardStyle}>
                        {sectionHeader(<Flame size={18} color="var(--primary)" />, "Préparation et cuisson", "Détails de temps et difficulté", "var(--warning-soft)")}
                        <div style={{ padding: '20px', display: 'flex', flexDirection: 'column', gap: '16px' }}>
                            <Field label="Région / Origine">
                                <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                                    <Globe size={15} color="var(--text-faint)" style={{ position: 'absolute', left: '13px' }} />
                                    <input name="region" value={formData.region || ''} onChange={handleChange} placeholder="Ex: Bénin Sud, Côte d'Ivoire..." style={{ ...inputStyle, paddingLeft: '36px' }} />
                                </div>
                            </Field>

                            <Field label="Niveau de difficulté">
                                <AdminSelect
                                    ariaLabel="Niveau de difficulté"
                                    value={formData.difficulty || ''}
                                    onChange={value => setFormData(prev => ({ ...prev, difficulty: value }))}
                                    options={DIFFICULTIES.map(difficulty => ({ value: difficulty, label: difficulty }))}
                                    style={{ width: '100%' }}
                                    triggerStyle={{ height: '46px' }}
                                />
                            </Field>

                            <div className="grid-2-cols">
                                <Field label="Temps de Prépa.">
                                    <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                                        <Clock size={14} color="var(--text-faint)" style={{ position: 'absolute', left: '12px' }} />
                                        <input name="prep_time" value={formData.prep_time || ''} onChange={handleChange} placeholder="15 min" style={{ ...inputStyle, paddingLeft: '34px' }} />
                                    </div>
                                </Field>
                                <Field label="Temps de Cuisson">
                                    <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                                        <Flame size={14} color="var(--text-faint)" style={{ position: 'absolute', left: '12px' }} />
                                        <input name="cook_time" value={formData.cook_time || ''} onChange={handleChange} placeholder="45 min" style={{ ...inputStyle, paddingLeft: '34px' }} />
                                    </div>
                                </Field>
                            </div>
                        </div>
                    </div>

                    {/* Complétude rapide */}
                    <div style={{ background: 'var(--primary-soft)', borderRadius: '16px', padding: '16px 18px', border: '1px solid var(--warning-soft)' }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '10px' }}>
                            <Tag size={14} color="var(--primary)" />
                            <span style={{ fontSize: '12px', fontWeight: 600, color: 'var(--warning)' }}>Complétion du profil</span>
                        </div>
                        {[
                            { label: 'Nom', done: !!formData.name, icon: <ChefHat size={12} /> },
                            { label: 'Photo', done: !!formData.image, icon: <ImagePlus size={12} /> },
                            { label: 'Catégorie', done: !!formData.category, icon: <Tag size={12} /> },
                            { label: 'Description', done: !!formData.description, icon: <BookOpen size={12} /> },
                            { label: 'Région', done: !!formData.region, icon: <Globe size={12} /> },
                            { label: 'Bienfaits', done: !!formData.benefits, icon: <Leaf size={12} /> },
                            { label: `Ingrédients (${formData.ingredients.length})`, done: formData.ingredients.length > 0, icon: <ShoppingBasket size={12} /> },
                            { label: `Étapes (${formData.steps.length})`, done: formData.steps.length > 0, icon: <ListOrdered size={12} /> },
                        ].map(f => (
                            <div key={f.label} style={{ display: 'flex', alignItems: 'center', gap: '8px', padding: '5px 0' }}>
                                <div style={{
                                    width: '20px', height: '20px', borderRadius: '50%', flexShrink: 0,
                                    background: f.done ? 'var(--primary)' : 'rgba(107, 1, 3, 0.15)',
                                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                                    color: f.done ? '#fff' : 'var(--primary)',
                                }}>
                                    {f.icon}
                                </div>
                                <span style={{ fontSize: '12px', fontWeight: 600, color: f.done ? 'var(--warning)' : 'var(--primary)' }}>{f.label}</span>
                                {f.done && <span style={{ marginLeft: 'auto', fontSize: '12px', fontWeight: 600, color: 'var(--primary)' }}>✓</span>}
                            </div>
                        ))}
                        <div style={{ marginTop: '12px', height: '6px', borderRadius: '99px', background: 'rgba(107, 1, 3, 0.1)', overflow: 'hidden' }}>
                            <div style={{
                                height: '100%', borderRadius: '99px', background: 'var(--primary)',
                                width: `${([formData.name, formData.image, formData.category, formData.description, formData.region, formData.benefits, formData.ingredients.length > 0, formData.steps.length > 0].filter(Boolean).length / 8) * 100}%`,
                                transition: 'width 0.3s ease',
                            }} />
                        </div>
                    </div>
                </div>

            </form>

            {cropSrc && (
                <ImageCropModal
                    imageSrc={cropSrc}
                    onCancel={() => setCropSrc(null)}
                    onConfirm={handleCroppedUpload}
                />
            )}
        </div>
    );
}
