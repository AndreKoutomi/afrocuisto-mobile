import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowDown, ArrowUp, Save } from '../components/SolarIcons';
import { Field, NumberInput, TextInput, Toggle } from '../components/SectionContentEditor';
import '../components/content-editor.css';
import {
    DEFAULT_HOME_SETTINGS, DEFAULT_RECIPE_PAGE, RECIPE_BLOCKS, SECTION_HOME_SETTINGS, SECTION_RECIPE_PAGE,
    loadPageSettings, savePageSettings,
} from '../lib/appContent';
import type { HomeSettings, RecipePageSettings } from '../lib/appContent';

type Tab = 'home' | 'recipe';

/**
 * Réglages des pages de l’app qui ne sont pas des sections : l’en-tête de l’accueil et toute la page
 * recette. Les sections de l’accueil, elles, se règlent dans « Sections d’accueil ».
 */
export default function AppPages() {
    const [tab, setTab] = useState<Tab>('home');
    const [home, setHome] = useState<HomeSettings>({ ...DEFAULT_HOME_SETTINGS });
    const [recipe, setRecipe] = useState<RecipePageSettings>({ ...DEFAULT_RECIPE_PAGE });
    const [ids, setIds] = useState<{ home: string | null; recipe: string | null }>({ home: null, recipe: null });
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [message, setMessage] = useState<{ tone: 'ok' | 'error'; text: string } | null>(null);

    useEffect(() => {
        (async () => {
            try {
                const [h, r] = await Promise.all([
                    loadPageSettings(SECTION_HOME_SETTINGS, DEFAULT_HOME_SETTINGS),
                    loadPageSettings(SECTION_RECIPE_PAGE, DEFAULT_RECIPE_PAGE),
                ]);
                setHome(h.value);
                setRecipe(r.value);
                setIds({ home: h.id, recipe: r.id });
            } catch (err) {
                setMessage({ tone: 'error', text: 'Chargement impossible : ' + (err as Error).message });
            } finally {
                setLoading(false);
            }
        })();
    }, []);

    const save = async () => {
        setSaving(true);
        setMessage(null);
        try {
            if (tab === 'home') {
                const id = await savePageSettings(SECTION_HOME_SETTINGS, 'Réglages de l’accueil', ids.home, home);
                setIds(prev => ({ ...prev, home: id }));
            } else {
                const id = await savePageSettings(SECTION_RECIPE_PAGE, 'Réglages de la page recette', ids.recipe, recipe);
                setIds(prev => ({ ...prev, recipe: id }));
            }
            setMessage({ tone: 'ok', text: 'Enregistré. L’app l’affiche à sa prochaine actualisation.' });
        } catch (err) {
            setMessage({ tone: 'error', text: 'Enregistrement impossible : ' + (err as Error).message });
        } finally {
            setSaving(false);
        }
    };

    if (loading) return <div className="loader" />;

    return (
        <div className="app-pages">
            <div className="page-head">
                <div>
                    <p className="page-lede">
                        L’en-tête de l’accueil et la page recette. Les sections de l’accueil se règlent dans{' '}
                        <Link to="/sections">Sections d’accueil</Link>, le contenu de chaque plat dans sa fiche recette.
                    </p>
                </div>
            </div>

            <div className="toolbar">
                <div className="segmented" role="tablist">
                    <button type="button" role="tab" aria-selected={tab === 'home'} className={`segmented-item ${tab === 'home' ? 'is-active' : ''}`} onClick={() => setTab('home')}>
                        Accueil
                    </button>
                    <button type="button" role="tab" aria-selected={tab === 'recipe'} className={`segmented-item ${tab === 'recipe' ? 'is-active' : ''}`} onClick={() => setTab('recipe')}>
                        Page recette
                    </button>
                </div>
                <div className="toolbar-end">
                    <button type="button" className="btn btn-primary" onClick={save} disabled={saving}>
                        <Save size={16} /> {saving ? 'Enregistrement…' : 'Enregistrer'}
                    </button>
                </div>
            </div>

            {message && (
                <div className={`notice ${message.tone === 'error' ? 'is-error' : ''}`} role="status">{message.text}</div>
            )}

            {tab === 'home' ? <HomeSettingsForm value={home} onChange={setHome} /> : <RecipePageForm value={recipe} onChange={setRecipe} />}
        </div>
    );
}

function Card({ title, hint, children }: { title: string; hint?: string; children: React.ReactNode }) {
    return (
        <section className="card" style={{ padding: 24, display: 'flex', flexDirection: 'column', gap: 16 }}>
            <header className="ce-panel-head">
                <h3>{title}</h3>
                {hint && <p>{hint}</p>}
            </header>
            {children}
        </section>
    );
}

function HomeSettingsForm({ value, onChange }: { value: HomeSettings; onChange: (v: HomeSettings) => void }) {
    const set = (patch: Partial<HomeSettings>) => onChange({ ...value, ...patch });
    return (
        <div style={{ display: 'grid', gap: 16 }}>
            <Card title="Message d’accueil" hint="En haut de l’accueil, au-dessus du carrousel.">
                <div className="ce-grid">
                    <div className="ce-field"><Toggle checked={value.showGreeting} onChange={showGreeting => set({ showGreeting })} label="Afficher le message" /></div>
                    <div className="ce-field"><Toggle checked={value.showDate} onChange={showDate => set({ showDate })} label="Afficher la date du jour" /></div>
                    <Field label="Texte du message" wide hint="Vide : « Bonjour » ou « Bonsoir » suivi du prénom. Écrivez {prenom} pour insérer le prénom.">
                        <TextInput value={value.greetingTitle} placeholder="Bonjour {prenom}" onChange={greetingTitle => set({ greetingTitle })} />
                    </Field>
                </div>
            </Card>
            <Card title="Recherche et carrousel">
                <div className="ce-grid">
                    <Field label="Texte de la barre de recherche">
                        <TextInput value={value.searchPlaceholder} placeholder="Plat, pays ou ingrédient..." onChange={searchPlaceholder => set({ searchPlaceholder })} />
                    </Field>
                    <Field label="Plats dans le carrousel" hint="Quand aucune recette n’y est choisie à la main. Entre 1 et 20.">
                        <NumberInput value={value.heroCount} min={1} max={20} onChange={heroCount => set({ heroCount })} />
                    </Field>
                </div>
            </Card>
        </div>
    );
}

function RecipePageForm({ value, onChange }: { value: RecipePageSettings; onChange: (v: RecipePageSettings) => void }) {
    const set = (patch: Partial<RecipePageSettings>) => onChange({ ...value, ...patch });
    const main = value.blocks.filter(b => RECIPE_BLOCKS.some(x => x.id === b));
    const ordered = [...main, ...RECIPE_BLOCKS.map(b => b.id).filter(id => !main.includes(id))];
    const withSuggestions = (blocks: string[]) => (value.blocks.includes('suggestions') ? [...blocks, 'suggestions'] : blocks);

    const toggle = (id: string) => {
        const next = main.includes(id) ? main.filter(x => x !== id) : ordered.filter(x => x === id || main.includes(x));
        set({ blocks: withSuggestions(next) });
    };
    const move = (id: string, step: number) => {
        const next = [...main];
        const from = next.indexOf(id);
        next.splice(from, 1);
        next.splice(from + step, 0, id);
        set({ blocks: withSuggestions(next) });
    };
    const setSuggestions = (on: boolean) => set({ blocks: on ? [...main, 'suggestions'] : main });

    return (
        <div style={{ display: 'grid', gap: 16 }}>
            <Card title="Blocs sous le titre du plat" hint="Cochez les blocs à montrer et rangez-les dans l’ordre voulu.">
                <ol className="grouped-list">
                    {ordered.map(id => {
                        const block = RECIPE_BLOCKS.find(b => b.id === id)!;
                        const on = main.includes(id);
                        const index = main.indexOf(id);
                        return (
                            <li key={id} className="grouped-row" style={{ opacity: on ? 1 : 0.55 }}>
                                <span className="grouped-index">{on ? index + 1 : '–'}</span>
                                <div className="grouped-main">
                                    <span className="grouped-title">{block.label}</span>
                                    <span className="grouped-meta">{block.hint}</span>
                                </div>
                                <div className="row-actions">
                                    <button type="button" className="row-action" disabled={!on || index === 0} onClick={() => move(id, -1)} aria-label="Monter"><ArrowUp size={15} /></button>
                                    <button type="button" className="row-action" disabled={!on || index === main.length - 1} onClick={() => move(id, 1)} aria-label="Descendre"><ArrowDown size={15} /></button>
                                    <Toggle checked={on} onChange={() => toggle(id)} label="" />
                                </div>
                            </li>
                        );
                    })}
                </ol>
            </Card>

            <Card title="En-tête du plat">
                <div className="ce-grid">
                    <div className="ce-field"><Toggle checked={value.showDescription} onChange={showDescription => set({ showDescription })} label="Histoire du plat" hint="La description sous le titre." /></div>
                    <div className="ce-field"><Toggle checked={value.showMetrics} onChange={showMetrics => set({ showMetrics })} label="Mesures et portions" hint="Temps, difficulté et choix du nombre de personnes." /></div>
                    <div className="ce-field"><Toggle checked={value.showVideo} onChange={showVideo => set({ showVideo })} label="Vidéo dans la photo" hint="Pour les recettes qui ont une vidéo." /></div>
                    <div className="ce-field"><Toggle checked={value.showAddToCart} onChange={showAddToCart => set({ showAddToCart })} label="Bouton « Ajouter au panier »" hint="Sous la liste des ingrédients." /></div>
                </div>
            </Card>

            <Card title="Titres des blocs" hint="Vide : le titre prévu par l’app.">
                <div className="ce-grid">
                    <Field label="Ingrédients"><TextInput value={value.ingredientsTitle} placeholder="Ingrédients" onChange={ingredientsTitle => set({ ingredientsTitle })} /></Field>
                    <Field label="Réalisation"><TextInput value={value.stepsTitle} placeholder="Réalisation" onChange={stepsTitle => set({ stepsTitle })} /></Field>
                    <Field label="Astuces du chef" hint="Le titre technique d’une fiche recette reste prioritaire."><TextInput value={value.chefNotesTitle} placeholder="Astuces & Secrets du Chef" onChange={chefNotesTitle => set({ chefNotesTitle })} /></Field>
                    <Field label="Sous-titre des astuces"><TextInput value={value.chefNotesSubtitle} placeholder="Conseils techniques & accompagnements" onChange={chefNotesSubtitle => set({ chefNotesSubtitle })} /></Field>
                </div>
            </Card>

            <Card title="Suggestions en bas de page" hint="Des plats proches : même catégorie ou même région.">
                <div className="ce-grid">
                    <div className="ce-field"><Toggle checked={value.blocks.includes('suggestions')} onChange={setSuggestions} label="Afficher les suggestions" /></div>
                    <Field label="Nombre de plats"><NumberInput value={value.suggestionsCount} min={1} max={20} onChange={suggestionsCount => set({ suggestionsCount })} /></Field>
                    <Field label="Titre" wide><TextInput value={value.suggestionsTitle} placeholder="Suggestions pour vous" onChange={suggestionsTitle => set({ suggestionsTitle })} /></Field>
                </div>
            </Card>
        </div>
    );
}
