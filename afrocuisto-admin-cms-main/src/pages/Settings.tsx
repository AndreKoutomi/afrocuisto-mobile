import { useState, useEffect } from 'react';
import { AdminSelect } from '../components/AdminSelect';
import {
    KeyRound, Sparkles, CheckCircle2, AlertCircle, Eye, EyeOff,
    Save, RotateCcw, ShieldCheck, Loader2
} from '../components/SolarIcons';
import { AI_STORAGE_KEYS, getStoredAiModel } from '../lib/ai';
import { supabase, supabaseAdmin } from '../lib/supabase';

interface GeminiModelOption {
    value: string;
    label: string;
}

const FALLBACK_MODELS: GeminiModelOption[] = [
    { value: 'gemini-3.8-flash', label: 'Gemini 3.8 Flash (par défaut)' },
    { value: 'gemini-3.5-flash-lite', label: 'Gemini 3.5 Flash-Lite' },
    { value: 'gemini-3.6-flash', label: 'Gemini 3.6 Flash' },
    { value: 'gemini-3.1-flash-lite', label: 'Gemini 3.1 Flash-Lite' },
];

export function SettingsPage() {
    const envModel = ((import.meta as any).env?.VITE_AI_MODEL || 'gemini-3.8-flash').trim();

    const [hasServerKey, setHasServerKey] = useState(false);
    const [serverDefaultModel, setServerDefaultModel] = useState(envModel);
    const [apiKey, setApiKey] = useState('');
    const [model, setModel] = useState(() => getStoredAiModel() || envModel);
    const [showKey, setShowKey] = useState(false);

    const [models, setModels] = useState<GeminiModelOption[]>(() => {
        const current = getStoredAiModel() || envModel;
        const exists = FALLBACK_MODELS.some(m => m.value === current);
        return exists ? FALLBACK_MODELS : [{ value: current, label: current }, ...FALLBACK_MODELS];
    });
    const [keyValidated, setKeyValidated] = useState(false);
    const [validating, setValidating] = useState(false);
    const [saving, setSaving] = useState(false);
    const [aiConfigRowId, setAiConfigRowId] = useState<string | null>(null);
    const [status, setStatus] = useState<{ type: 'success' | 'error'; message: string } | null>(null);

    useEffect(() => {
        let cancelled = false;
        (async () => {
            try {
                const { data: configRow } = await supabaseAdmin
                    .from('home_sections')
                    .select('id, item_ids')
                    .eq('section_type', 'ai_config')
                    .limit(1)
                    .maybeSingle();

                if (!cancelled && configRow) {
                    setAiConfigRowId(configRow.id);
                    const items: string[] = Array.isArray(configRow.item_ids) ? configRow.item_ids : [];
                    const remoteModel = items.find(i => typeof i === 'string' && i.startsWith('model:'))?.slice(6).trim() || '';
                    if (remoteModel) {
                        setModel(remoteModel);
                        localStorage.setItem(AI_STORAGE_KEYS.AI_MODEL, remoteModel);
                    }
                }
            } catch {
                // ignore if not yet created
            }

            try {
                const { data: { session } } = await supabase.auth.getSession();
                if (!session?.access_token) return;
                const res = await fetch('/api/ai-models', {
                    headers: { Authorization: `Bearer ${session.access_token}` },
                });
                if (!res.ok) return;
                const data = await res.json();
                if (!cancelled) {
                    setHasServerKey(Boolean(data?.hasServerKey));
                    if (data?.defaultModel) {
                        setServerDefaultModel(data.defaultModel);
                        if (!getStoredAiModel()) {
                            setModel(data.defaultModel);
                        }
                    }
                }
            } catch {
                // ignore offline/dev check
            }
        })();
        return () => { cancelled = true; };
    }, []);

    const isUsingCustomKey = Boolean(apiKey.trim());
    const hasEffectiveKey = isUsingCustomKey || hasServerKey;

    const handleKeyChange = (value: string) => {
        setApiKey(value);
        setKeyValidated(false);
    };

    const handleValidateKey = async () => {
        if (!hasEffectiveKey) {
            setStatus({
                type: 'error',
                message: 'Veuillez saisir une clé API Gemini avant de valider.',
            });
            return;
        }

        setValidating(true);
        setStatus(null);
        setKeyValidated(false);

        try {
            const { data: { session } } = await supabase.auth.getSession();
            if (!session?.access_token) {
                throw new Error('Session administrateur expirée. Veuillez vous reconnecter.');
            }

            const res = await fetch('/api/ai-models', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    Authorization: `Bearer ${session.access_token}`,
                },
                body: JSON.stringify({
                    customApiKey: apiKey.trim() || undefined,
                }),
            });
            const data = await res.json();
            if (!res.ok) {
                throw new Error(data?.error || `Erreur HTTP ${res.status}`);
            }

            const compatible: GeminiModelOption[] = Array.isArray(data?.models) ? data.models : [];
            if (compatible.length === 0) {
                throw new Error('Clé valide, mais aucun modèle Gemini compatible (generateContent) n’a été trouvé.');
            }

            setModels(compatible);
            if (!compatible.some(m => m.value === model)) {
                const preferred =
                    compatible.find(m => m.value === 'gemini-3.8-flash') ||
                    compatible.find(m => m.value === 'gemini-3.5-flash-lite') ||
                    compatible.find(m => m.value === 'gemini-3.6-flash') ||
                    compatible.find(m => m.value === 'gemini-3.1-flash-lite') ||
                    compatible.find(m => m.value === 'gemini-flash-latest') ||
                    compatible[0];
                setModel(preferred.value);
            }

            setKeyValidated(true);
            setStatus({
                type: 'success',
                message: `Clé API valide : ${compatible.length} modèle${compatible.length > 1 ? 's' : ''} Gemini compatible${compatible.length > 1 ? 's' : ''} détecté${compatible.length > 1 ? 's' : ''}.`,
            });
        } catch (err: any) {
            setStatus({
                type: 'error',
                message: `Clé API invalide : ${err?.message || 'Erreur inconnue'}`,
            });
        } finally {
            setValidating(false);
        }
    };

    const handleSave = async (e: React.FormEvent) => {
        e.preventDefault();
        const cleanKey = apiKey.trim();
        const cleanModel = model.trim();

        if (cleanModel) {
            localStorage.setItem(AI_STORAGE_KEYS.AI_MODEL, cleanModel);
        } else {
            localStorage.removeItem(AI_STORAGE_KEYS.AI_MODEL);
        }

        setSaving(true);
        setStatus(null);
        try {
            if (cleanKey) {
                const { data: { session } } = await supabase.auth.getSession();
                if (!session?.access_token) {
                    throw new Error('session administrateur expirée, reconnectez-vous.');
                }
                const res = await fetch('/api/ai-models', {
                    method: 'PUT',
                    headers: {
                        'Content-Type': 'application/json',
                        Authorization: `Bearer ${session.access_token}`,
                    },
                    body: JSON.stringify({ apiKey: cleanKey }),
                });
                if (!res.ok) {
                    const data = await res.json().catch(() => null);
                    throw new Error(data?.error || `erreur HTTP ${res.status}`);
                }
                setApiKey('');
                setShowKey(false);
                setHasServerKey(true);
            }

            // Ligne inactive : l’app ne la lit pas, et la clé n’y figure jamais.
            const payloadItems = cleanModel ? [`model:${cleanModel}`] : [];

            if (aiConfigRowId) {
                const { error } = await supabaseAdmin
                    .from('home_sections')
                    .update({
                        item_ids: payloadItems,
                        is_active: false,
                    })
                    .eq('id', aiConfigRowId);
                if (error) throw error;
            } else {
                const { data, error } = await supabaseAdmin
                    .from('home_sections')
                    .insert([{
                        title: 'Configuration IA (Gemini)',
                        section_type: 'ai_config',
                        item_ids: payloadItems,
                        is_active: false,
                        order_index: 9999,
                    }])
                    .select('id')
                    .single();
                if (error) throw error;
                if (data?.id) setAiConfigRowId(data.id);
            }

            setStatus({
                type: 'success',
                message: cleanKey
                    ? `Clé API Gemini et modèle (${cleanModel}) enregistrés.`
                    : `Configuration enregistrée (modèle actif : ${cleanModel}).`,
            });
        } catch (err: any) {
            setStatus({
                type: 'error',
                message: `Enregistrement impossible : ${err?.message || 'Erreur inconnue'}`,
            });
        } finally {
            setSaving(false);
        }
    };

    const handleReset = async () => {
        localStorage.removeItem(AI_STORAGE_KEYS.AI_MODEL);
        setApiKey('');
        setModel(serverDefaultModel);
        setModels(FALLBACK_MODELS);
        setKeyValidated(false);

        if (aiConfigRowId) {
            try {
                await supabaseAdmin
                    .from('home_sections')
                    .update({ item_ids: [] })
                    .eq('id', aiConfigRowId);
            } catch {
                // ignore
            }
        }

        setStatus({
            type: 'success',
            message: 'Modèle par défaut rétabli. La clé enregistrée est conservée.',
        });
    };

    return (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
            <form onSubmit={handleSave} className="card" style={{ padding: '28px' }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '16px', flexWrap: 'wrap', marginBottom: '24px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        <div style={{ width: 42, height: 42, borderRadius: '12px', background: 'var(--primary-light)', color: 'var(--primary)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                            <KeyRound size={20} />
                        </div>
                        <div>
                            <h2 style={{ margin: 0, fontSize: '18px', fontWeight: 600, color: 'var(--text-main)' }}>
                                Configuration API Gemini
                            </h2>
                            <p style={{ margin: '2px 0 0', fontSize: '12.5px', color: 'var(--text-muted)' }}>
                                Les appels Gemini passent par le proxy serveur sécurisé (/api/ai).
                            </p>
                        </div>
                    </div>

                    <span className={`badge ${hasEffectiveKey ? 'badge-success' : 'badge-primary'}`}>
                        {isUsingCustomKey
                            ? 'Clé personnalisée active'
                            : hasServerKey
                                ? 'Clé serveur sécurisée active'
                                : 'Non configurée'}
                    </span>
                </div>

                {status && (
                    <div style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: '10px',
                        padding: '12px 14px',
                        borderRadius: '12px',
                        marginBottom: '20px',
                        background: status.type === 'success' ? 'rgba(16, 185, 129, 0.1)' : 'rgba(239, 68, 68, 0.1)',
                        border: `1px solid ${status.type === 'success' ? 'rgba(16, 185, 129, 0.25)' : 'rgba(239, 68, 68, 0.25)'}`,
                        color: status.type === 'success' ? 'var(--success)' : 'var(--danger)',
                        fontSize: '13px',
                        fontWeight: 600,
                    }}>
                        {status.type === 'success' ? <CheckCircle2 size={17} /> : <AlertCircle size={17} />}
                        <span>{status.message}</span>
                    </div>
                )}

                <div style={{ display: 'flex', flexDirection: 'column', gap: '18px' }}>
                    <div>
                        <label className="form-label">1. Clé API Google Gemini</label>
                        <div style={{ display: 'flex', gap: '10px', alignItems: 'center', flexWrap: 'wrap' }}>
                            <div style={{ position: 'relative', flex: '1 1 280px' }}>
                                <input
                                    type={showKey ? 'text' : 'password'}
                                    className="form-control font-mono"
                                    placeholder={hasServerKey ? 'Clé enregistrée. Saisissez-en une nouvelle pour la remplacer.' : 'AIzaSy...'}
                                    value={apiKey}
                                    onChange={(e) => handleKeyChange(e.target.value)}
                                    style={{ paddingRight: '44px', height: '46px' }}
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowKey(s => !s)}
                                    style={{ position: 'absolute', right: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }}
                                    aria-label={showKey ? 'Masquer la clé' : 'Afficher la clé'}
                                >
                                    {showKey ? <EyeOff size={17} /> : <Eye size={17} />}
                                </button>
                            </div>
                            <button
                                type="button"
                                onClick={handleValidateKey}
                                disabled={validating || !hasEffectiveKey}
                                className="btn btn-secondary"
                                style={{ height: '46px', whiteSpace: 'nowrap' }}
                            >
                                {validating ? <Loader2 className="spinning" size={15} /> : <ShieldCheck size={15} />}
                                {validating ? 'Validation...' : 'Valider la clé API'}
                            </button>
                        </div>
                        <p style={{ marginTop: '6px', fontSize: '11.5px', color: 'var(--text-muted)' }}>
                            Cette clé sert à l’admin et à tous les utilisateurs de l’app (Chef IA et Frigo Magique). Elle reste sur le serveur et n’est jamais réaffichée. Laissez vide pour garder la clé actuelle.
                        </p>
                    </div>

                    <div>
                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '6px' }}>
                            <label className="form-label" style={{ marginBottom: 0 }}>2. Modèle Gemini compatible</label>
                            {keyValidated && (
                                <span className="badge badge-success">{models.length} compatibles</span>
                            )}
                        </div>
                        <AdminSelect
                            ariaLabel="Modèle Gemini"
                            value={model}
                            onChange={setModel}
                            options={models.map(option => ({ value: option.value, label: option.label }))}
                            style={{ width: '100%' }}
                            triggerStyle={{ height: '46px' }}
                        />
                    </div>
                </div>

                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap', marginTop: '24px', paddingTop: '20px', borderTop: '1px solid var(--border)' }}>
                    <button
                        type="button"
                        onClick={handleReset}
                        className="btn btn-secondary"
                    >
                        <RotateCcw size={15} />
                        Réinitialiser
                    </button>

                    <button type="submit" disabled={saving} className="btn btn-primary">
                        {saving ? <Loader2 className="spinning" size={15} /> : <Save size={15} />}
                        {saving ? 'Enregistrement...' : 'Enregistrer'}
                    </button>
                </div>
            </form>

            <div className="card" style={{ padding: '20px 24px', display: 'flex', alignItems: 'flex-start', gap: '14px' }}>
                <div style={{ width: 36, height: 36, borderRadius: '10px', background: 'var(--primary-light)', color: 'var(--primary)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                    <Sparkles size={18} />
                </div>
                <div>
                    <h3 style={{ margin: '0 0 4px', fontSize: '14px', fontWeight: 600, color: 'var(--text-main)' }}>
                        Fonctionnalités alimentées par Gemini
                    </h3>
                    <p style={{ margin: 0, fontSize: '13px', color: 'var(--text-muted)', lineHeight: 1.5 }}>
                        Cette configuration contrôle l’assistant de création de recettes (<strong>Générer avec l’IA</strong>) ainsi que le remplissage automatique des fiches dans le formulaire recette.
                    </p>
                </div>
            </div>
        </div>
    );
}
