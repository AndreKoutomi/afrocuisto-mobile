/**
 * ============================================================================
 * EXPLICATION DU FICHIER POUR LES DÉBUTANTS
 * ============================================================================
 * Rôle principal : La page qui liste toutes les recettes enregistrées dans la base de données sous forme de tableau interactif (recherche, filtre, suppression).
 * 
 * Conseils de lecture :
 * - Cherchez les mots-clés "function" ou "const" pour voir les actions définies.
 * - Le mot "return" suivi de balises HTML (ex: <div>) indique un élément visuel (Composant React).
 * - "import" en haut signifie qu'on utilise des outils d'autres fichiers pour s'aider.
 * ============================================================================
 */

import { useEffect, useState, useMemo } from 'react'; // Hooks React pour le cycle de vie et le calcul optimisé
import { supabaseAdmin } from '../lib/supabase'; // Client pour communiquer avec la base de données
import { Plus, Edit2, Trash2, Search, RefreshCw, ChefHat, Clock, MapPin, Filter, X, Sparkles, Database, Eye, EyeOff, Layers } from '../components/SolarIcons'; // Collection d'icônes
import { Link, useSearchParams } from 'react-router-dom'; // Outils de navigation
import { RecipeAIWizard } from '../components/RecipeAIWizard';
import { RecipeBatchWizard } from '../components/RecipeBatchWizard';
import { confirmAction, notify } from '../lib/dialogs';
import { AdminSelect } from '../components/AdminSelect';
import { seedDemoRecipesAndSections } from '../lib/seedRecipes';
import { isKidsColumnMissing, kidsPlaceOf, kidsPlacePatch, kidsWarnings } from '../lib/kidsRecipe';
import '../components/kids-recipe.css';
import '../components/recipe-visibility.css';

// Définition des catégories avec leurs couleurs pour l'affichage
const CATEGORIES = [
    { value: "Pâtes et Céréales (Wɔ̌)", label: "Pâtes & Céréales", color: 'var(--warning)', bg: 'var(--warning-soft)' },
    { value: "Sauces (Nùsúnnú)", label: "Sauces", color: 'var(--success)', bg: 'var(--success-soft)' },
    { value: "Plats de Résistance & Ragoûts", label: "Plats de résistance", color: 'var(--danger)', bg: 'var(--danger-soft)' },
    { value: "Protéines & Grillades", label: "Grillades", color: 'var(--info)', bg: 'var(--info-soft)' },
    { value: "Street Food & Snacks (Amuse-bouche)", label: "Street Food", color: 'var(--info)', bg: 'var(--info-soft)' },
    { value: "Boissons & Douceurs", label: "Boissons", color: '#db2777', bg: '#fce7f3' },
    { value: "Condiments & Accompagnements", label: "Condiments", color: '#65a30d', bg: '#ecfccb' },
];

// Styles pour les badges de difficulté
const DIFFICULTY_META: Record<string, { color: string; bg: string }> = {
    'Facile': { color: 'var(--text-secondary)', bg: 'var(--fill)' },
    'Moyen': { color: 'var(--text-secondary)', bg: 'var(--fill)' },
    'Difficile': { color: 'var(--text-secondary)', bg: 'var(--fill)' },
};

// Fonction utilitaire pour trouver le style d'une catégorie
function getCategoryMeta(cat: string) {
    return CATEGORIES.find(c => c.value === cat) || { label: cat, color: 'var(--text-muted)', bg: 'var(--fill)' };
}

const GRID_COLUMNS = '20px 56px minmax(140px, 1.15fr) minmax(110px, 1fr) 160px 84px 96px 96px 84px';

// Sans la migration 20, la colonne n’existe pas : la recette est visible.
const isVisible = (recipe: { is_visible?: boolean | null }) => recipe.is_visible !== false;

// Composant principal de la page
export function RecipesList() {
    // Gestion de l'URL pour la recherche (mémoriser ce qu'on cherche)
    const [searchParams, setSearchParams] = useSearchParams();

    // Etats de la page
    const [recipes, setRecipes] = useState<any[]>([]); // Liste de toutes les recettes
    const [loading, setLoading] = useState(true); // Est-ce qu'on charge les données ?
    const [deletingId, setDeletingId] = useState<string | null>(null); // Id de la recette en cours de suppression
    const [searchTerm, setSearchTerm] = useState(searchParams.get('q') || ''); // Texte de recherche
    const [filterCategory, setFilterCategory] = useState(''); // Filtre par catégorie
    const [filterDifficulty, setFilterDifficulty] = useState(''); // Filtre par difficulté
    const [filterKids, setFilterKids] = useState(''); // Filtre par présence dans la page Enfants
    const [filterVisibility, setFilterVisibility] = useState(''); // Filtre par visibilité dans l’app
    const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set()); // Recettes cochées
    const [savingVisibility, setSavingVisibility] = useState<Set<string>>(new Set());
    const [savingKidsId, setSavingKidsId] = useState<string | null>(null);
    const [showAIWizard, setShowAIWizard] = useState(false); // Est-ce qu'on montre l'assistant IA ?
    const [showBatch, setShowBatch] = useState(false); // Génération de plusieurs plats à la suite
    const [seeding, setSeeding] = useState(false);

    async function handleSeedDemo() {
        if (!await confirmAction({ title: 'Importer les exemples ?', message: '6 recettes de démonstration et les sections de départ seront ajoutées à la base.', confirmLabel: 'Importer' })) return;
        setSeeding(true);
        try {
            await seedDemoRecipesAndSections();
            await fetchRecipes();
            notify('Recettes et sections de démonstration importées.');
        } catch (err: any) {
            notify('Import impossible : ' + (err?.message || err), 'error');
        } finally {
            setSeeding(false);
        }
    }

    // Fonction pour charger les recettes depuis Supabase
    async function fetchRecipes() {
        try {
            setLoading(true);
            const { data, error } = await supabaseAdmin.from('recipes').select('*').order('name');
            if (error) throw error;
            if (data) setRecipes(data);
        } catch (err) {
            console.error('Error fetching recipes:', err);
        } finally {
            setLoading(false);
        }
    }

    // On charge les recettes au premier affichage
    useEffect(() => { fetchRecipes(); }, []);

    // Mise à jour de la barre de recherche selon l'URL
    useEffect(() => {
        const q = searchParams.get('q');
        if (q !== null) setSearchTerm(q);
    }, [searchParams]);

    // Mise à jour de l'URL quand on tape dans la recherche
    useEffect(() => {
        if (searchTerm) setSearchParams({ q: searchTerm }, { replace: true });
        else { searchParams.delete('q'); setSearchParams(searchParams, { replace: true }); }
    }, [searchTerm]);

    // Filtrage dynamique de la liste des recettes (sans recharger la page)
    const filteredRecipes = useMemo(() => {
        return recipes.filter(r => {
            const matchSearch = !searchTerm || r.name.toLowerCase().includes(searchTerm.toLowerCase()) || (r.region || '').toLowerCase().includes(searchTerm.toLowerCase());
            const matchCat = !filterCategory || r.category === filterCategory;
            const matchDiff = !filterDifficulty || r.difficulty === filterDifficulty;
            const matchKids = !filterKids || (filterKids === 'in' ? kidsPlaceOf(r) !== 'none' : kidsPlaceOf(r) === filterKids);
            const matchVisibility = !filterVisibility || isVisible(r) === (filterVisibility === 'visible');
            return matchSearch && matchCat && matchDiff && matchKids && matchVisibility;
        });
    }, [recipes, searchTerm, filterCategory, filterDifficulty, filterKids, filterVisibility]);

    // Une recette cochée puis écartée par un filtre n’est pas modifiée : on n’agit que sur ce qui est à l’écran.
    const selected = filteredRecipes.filter(r => selectedIds.has(r.id));
    const allSelected = filteredRecipes.length > 0 && selected.length === filteredRecipes.length;

    // Fonction de suppression d'une recette
    async function handleDelete(id: string) {
        if (!await confirmAction({ title: 'Supprimer cette recette ?', message: 'Elle disparaîtra aussi de l’app. Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) return;
        setDeletingId(id);
        try {
            const { error } = await supabaseAdmin.from('recipes').delete().eq('id', id);
            if (error) throw error;
            // On retire la recette de l'écran sans tout recharger
            setRecipes(prev => prev.filter(r => r.id !== id));
        } catch (err) {
            console.error('Failed to delete:', err);
            notify('La recette n’a pas pu être supprimée.', 'error');
        } finally {
            setDeletingId(null);
        }
    }

    // Ajoute la recette à la page Enfants, ou l’en retire, sans ouvrir la fiche
    async function toggleKids(recipe: any) {
        const adding = kidsPlaceOf(recipe) === 'none';
        const warnings = adding ? kidsWarnings(Array.isArray(recipe.ingredients) ? recipe.ingredients.map((item: any) => ({ name: String(item?.name || '') })) : []) : [];
        if (warnings.length > 0 && !await confirmAction({
            title: 'Ajouter à la page Enfants ?',
            message: `« ${recipe.name} » contient ${warnings.join(' et ')}.`,
            confirmLabel: 'Ajouter',
        })) return;
        setSavingKidsId(recipe.id);
        const patch = kidsPlacePatch(adding ? 'both' : 'none');
        const { error } = await supabaseAdmin.from('recipes').update(patch).eq('id', recipe.id);
        setSavingKidsId(null);
        if (error) {
            console.error('Kids page update failed:', error);
            notify(isKidsColumnMissing(error) ? 'Appliquez d’abord la migration 19 dans Supabase.' : 'La recette n’a pas pu être modifiée.', 'error');
            return;
        }
        setRecipes(prev => prev.map(r => (r.id === recipe.id ? { ...r, ...patch } : r)));
        notify(adding ? `« ${recipe.name} » est dans la page Enfants.` : `« ${recipe.name} » n’est plus dans la page Enfants.`);
    }

    function toggleSelected(id: string) {
        setSelectedIds(prev => {
            const next = new Set(prev);
            if (!next.delete(id)) next.add(id);
            return next;
        });
    }

    // Affiche ou masque une ou plusieurs recettes dans l’app
    async function setVisibility(targets: { id: string; name: string; is_visible?: boolean }[], visible: boolean) {
        const changed = targets.filter(r => isVisible(r) !== visible);
        if (changed.length === 0) {
            setSelectedIds(new Set());
            notify(visible ? 'Ces recettes sont déjà affichées.' : 'Ces recettes sont déjà masquées.');
            return;
        }
        if (!visible && changed.length > 1 && !await confirmAction({
            title: `Masquer ${changed.length} recettes ?`,
            message: 'Elles disparaîtront de l’app, y compris des favoris et des sections. Vous pourrez les réafficher à tout moment.',
            confirmLabel: 'Masquer',
        })) return;

        const ids = changed.map(r => r.id);
        setSavingVisibility(new Set(ids));
        const { data, error } = await supabaseAdmin.from('recipes').update({ is_visible: visible }).in('id', ids).select('id');
        setSavingVisibility(new Set());
        if (error) {
            console.error('Visibility update failed:', error);
            notify(error.message?.includes('is_visible') ? 'Appliquez d’abord la migration 20 dans Supabase.' : 'La visibilité n’a pas pu être modifiée.', 'error');
            return;
        }
        const done = new Set((data || []).map(row => row.id));
        setRecipes(prev => prev.map(r => (done.has(r.id) ? { ...r, is_visible: visible } : r)));
        if (done.size < ids.length) {
            notify(`${done.size} recettes modifiées sur ${ids.length}. Actualisez la page.`, 'error');
            return;
        }
        if (targets.length > 1) setSelectedIds(new Set());
        notify(changed.length === 1
            ? `« ${changed[0].name} » est ${visible ? 'affichée dans' : 'masquée de'} l’app.`
            : `${changed.length} recettes ${visible ? 'affichées dans' : 'masquées de'} l’app.`);
    }

    const hasActiveFilters = searchTerm || filterCategory || filterDifficulty || filterKids || filterVisibility;

    // Styles CSS réutilisables dans le code
    const inputStyle: React.CSSProperties = {
        height: '42px', borderRadius: '12px',
        border: '1px solid var(--border)', fontSize: '13px', fontWeight: 500,
        color: 'var(--text-main)', backgroundColor: 'var(--surface-hover)',
        padding: '0 14px', outline: 'none', transition: 'border-color 0.2s',
    };

    const cardStyle: React.CSSProperties = {
        background: 'var(--surface)', borderRadius: '20px',
        border: '1px solid var(--border)', boxShadow: 'var(--shadow-soft)',
    };

    // --- RENDU VISUEL (HTML) ---
    return (
        <div style={{ width: '100%', boxSizing: 'border-box' }}>

            {/* En-tête de la page */}
            <div className="flex-responsive" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '18px', gap: '12px' }}>
                <div>
                    <p className="page-lede">Les plats publiés dans l’app, leurs fiches et leurs photos.</p>
                </div>
                {/* Boutons d'action */}
                <div style={{ display: 'flex', gap: '8px', alignItems: 'center', flexWrap: 'wrap' }}>
                    <button
                        onClick={fetchRecipes}
                        className="dash-icon-circle"
                        style={{ width: '36px', height: '36px' }}
                        title="Actualiser"
                        aria-label="Actualiser"
                    >
                        <RefreshCw size={15} className={loading ? 'spinning' : ''} />
                    </button>
                    <button
                        onClick={handleSeedDemo}
                        disabled={seeding}
                        className="btn btn-secondary"
                        title="Importer les recettes de démonstration dans Supabase"
                    >
                        <Database size={14} /> {seeding ? 'Import…' : 'Importer la démo'}
                    </button>
                    <button
                        onClick={() => setShowBatch(true)}
                        className="btn btn-secondary"
                    >
                        <Layers size={15} /> Générer en lot
                    </button>
                    <button
                        onClick={() => setShowAIWizard(true)}
                        className="btn btn-outline-primary"
                    >
                        <Sparkles size={16} /> Générer avec l’IA
                    </button>
                </div>
            </div>

            {/* Barre de statistiques (Chiffres clés) */}
            <div className="grid-responsive-stats">
                {[
                    { label: 'Total recettes', value: recipes.length, icon: ChefHat, color: 'var(--text-secondary)', bg: 'var(--fill)' },
                    { label: 'Résultats', value: filteredRecipes.length, icon: Search, color: 'var(--text-secondary)', bg: 'var(--fill)' },
                    { label: 'Catégories', value: [...new Set(recipes.map(r => r.category).filter(Boolean))].length, icon: Filter, color: 'var(--text-secondary)', bg: 'var(--fill)' },
                    { label: 'Régions', value: [...new Set(recipes.map(r => r.region).filter(Boolean))].length, icon: MapPin, color: 'var(--text-secondary)', bg: 'var(--fill)' },
                ].map(stat => {
                    const Icon = stat.icon;
                    return (
                        <div key={stat.label} className="stat-tile">
                            <span className="stat-tile-label"><Icon size={15} />{stat.label}</span>
                            <span className="stat-tile-value">{stat.value}</span>
                        </div>
                    );
                })}
            </div>

            {/* Barre de filtres (Recherche et Sélecteurs) */}
            <div className="flex-responsive" style={{ ...cardStyle, padding: '16px 20px', marginBottom: '20px', display: 'flex', gap: '12px', alignItems: 'center', flexWrap: 'wrap' }}>
                <div style={{ flex: '1 1 100%', minWidth: '220px', position: 'relative', display: 'flex', alignItems: 'center' }}>
                    <Search size={16} color="var(--text-faint)" style={{ position: 'absolute', left: '13px' }} />
                    <input
                        type="text"
                        placeholder="Rechercher par nom ou région..."
                        value={searchTerm}
                        onChange={e => setSearchTerm(e.target.value)}
                        style={{ ...inputStyle, width: '100%', paddingLeft: '38px' }}
                    />
                </div>

                <AdminSelect
                    ariaLabel="Filtrer par catégorie"
                    value={filterCategory}
                    onChange={setFilterCategory}
                    options={[
                        { value: '', label: 'Toutes les catégories' },
                        ...CATEGORIES.map(category => ({ value: category.value, label: category.label })),
                    ]}
                    style={{ flex: '1 1 auto', minWidth: '160px' }}
                />

                <AdminSelect
                    ariaLabel="Filtrer par difficulté"
                    value={filterDifficulty}
                    onChange={setFilterDifficulty}
                    options={[
                        { value: '', label: 'Toute difficulté' },
                        { value: 'Facile', label: 'Facile' },
                        { value: 'Moyen', label: 'Moyen' },
                        { value: 'Difficile', label: 'Difficile' },
                    ]}
                    style={{ flex: '1 1 auto', minWidth: '140px' }}
                />

                <AdminSelect
                    ariaLabel="Filtrer par page Enfants"
                    value={filterKids}
                    onChange={setFilterKids}
                    options={[
                        { value: '', label: 'Enfants et adultes' },
                        { value: 'in', label: 'Dans la page Enfants' },
                        { value: 'only', label: 'Seulement dans la page Enfants' },
                        { value: 'none', label: 'Hors de la page Enfants' },
                    ]}
                    style={{ flex: '1 1 auto', minWidth: '170px' }}
                />

                <AdminSelect
                    ariaLabel="Filtrer par visibilité"
                    value={filterVisibility}
                    onChange={setFilterVisibility}
                    options={[
                        { value: '', label: 'Affichées et masquées' },
                        { value: 'visible', label: 'Affichées dans l’app' },
                        { value: 'hidden', label: 'Masquées de l’app' },
                    ]}
                    style={{ flex: '1 1 auto', minWidth: '170px' }}
                />

                {hasActiveFilters && (
                    <button
                        onClick={() => { setSearchTerm(''); setFilterCategory(''); setFilterDifficulty(''); setFilterKids(''); setFilterVisibility(''); }}
                        style={{
                            display: 'inline-flex', alignItems: 'center', gap: '6px',
                            padding: '0 14px', height: '42px', borderRadius: '12px',
                            background: 'var(--danger-soft)', border: 'none', cursor: 'pointer',
                            fontSize: '12px', fontWeight: 600, color: 'var(--danger)',
                        }}
                    >
                        <X size={14} /> Effacer
                    </button>
                )}
            </div>

            {/* Actions sur les recettes cochées */}
            {selected.length > 0 && (
                <div className="recipe-batch" role="region" aria-label="Actions sur la sélection">
                    <strong aria-live="polite">{selected.length} recette{selected.length > 1 ? 's' : ''} sélectionnée{selected.length > 1 ? 's' : ''}</strong>
                    {!allSelected && (
                        <button type="button" className="recipe-batch-link" onClick={() => setSelectedIds(new Set(filteredRecipes.map(r => r.id)))}>
                            Tout sélectionner ({filteredRecipes.length})
                        </button>
                    )}
                    <span className="recipe-batch-space" />
                    <button type="button" className="btn btn-secondary" disabled={savingVisibility.size > 0} onClick={() => setVisibility(selected, true)}>
                        <Eye size={15} /> Afficher
                    </button>
                    <button type="button" className="btn btn-secondary" disabled={savingVisibility.size > 0} onClick={() => setVisibility(selected, false)}>
                        <EyeOff size={15} /> Masquer
                    </button>
                    <button type="button" className="row-action" title="Annuler la sélection" aria-label="Annuler la sélection" onClick={() => setSelectedIds(new Set())}>
                        <X size={16} />
                    </button>
                </div>
            )}

            {/* Tableau des recettes */}
            <div className="table-mobile-card" style={{ ...cardStyle, width: '100%', overflowX: 'auto', boxSizing: 'border-box' }}>
                {loading ? (
                    // On affiche des barres de chargement (shimmer) si c'est en cours
                    <div style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                        {[1, 2, 3, 4, 5].map(i => (
                            <div key={i} style={{
                                height: '72px', borderRadius: '14px',
                                background: 'linear-gradient(90deg, var(--fill) 0%, var(--border) 50%, var(--fill) 100%)',
                                backgroundSize: '200% 100%', animation: 'shimmer 1.5s infinite',
                            }} />
                        ))}
                    </div>
                ) : filteredRecipes.length === 0 ? (
                    // Si rien ne correspond à la recherche
                    <div style={{ textAlign: 'center', padding: '64px 24px' }}>
                        <div style={{ width: '60px', height: '60px', background: 'var(--surface-muted)', borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 14px' }}>
                            <ChefHat size={28} color="var(--text-muted)" />
                        </div>
                        <p style={{ margin: 0, fontSize: '16px', fontWeight: 600, color: 'var(--text-main)' }}>Aucune recette trouvée</p>
                        <p style={{ margin: '6px 0 0', fontSize: '13px', color: 'var(--text-muted)' }}>Modifiez vos filtres ou ajoutez une nouvelle recette.</p>
                    </div>
                ) : (
                    <>
                        {/* En-tête du tableau (noms des colonnes) */}
                        <div className="table-header-hidden" style={{
                            display: 'grid',
                            gridTemplateColumns: GRID_COLUMNS,
                            gap: '0 12px',
                            padding: '12px 20px',
                            background: 'var(--surface-hover)',
                            borderRadius: '20px 20px 0 0',
                            borderBottom: '1px solid var(--border)',
                        }}>
                            <input
                                type="checkbox"
                                className="recipe-check"
                                aria-label="Sélectionner toutes les recettes de la liste"
                                checked={allSelected}
                                ref={el => { if (el) el.indeterminate = selected.length > 0 && !allSelected; }}
                                onChange={() => setSelectedIds(allSelected ? new Set() : new Set(filteredRecipes.map(r => r.id)))}
                            />
                            {['Image', 'Nom', 'Région', 'Catégorie', 'Difficulté', 'Page Enfants', 'Dans l’app', 'Actions'].map(h => (
                                <span key={h} style={{ fontSize: '12px', fontWeight: 600, color: 'var(--text-muted)' }}>{h}</span>
                            ))}
                        </div>

                        {/* Liste des lignes (Une ligne par recette) */}
                        <>
                            {filteredRecipes.map((recipe, idx) => {
                                const catMeta = getCategoryMeta(recipe.category);
                                const diffMeta = DIFFICULTY_META[recipe.difficulty] || { color: 'var(--text-muted)', bg: 'var(--surface-muted)' };
                                const isDeleting = deletingId === recipe.id;

                                return (
                                    <div
                                        key={recipe.id}
                                        className="recipe-mobile-row"
                                        style={{
                                            display: 'grid',
                                            gridTemplateColumns: GRID_COLUMNS,
                                            gap: '0 12px',
                                            alignItems: 'center',
                                            padding: '10px 20px',
                                            borderBottom: idx < filteredRecipes.length - 1 ? '1px solid var(--border)' : 'none',
                                            transition: 'background 0.15s',
                                            opacity: isDeleting ? 0.4 : 1,
                                        }}
                                        onMouseEnter={e => (e.currentTarget.style.background = 'var(--surface-hover)')}
                                        onMouseLeave={e => (e.currentTarget.style.background = 'transparent')}
                                    >
                                        <input
                                            type="checkbox"
                                            className="recipe-check"
                                            aria-label={`Sélectionner ${recipe.name}`}
                                            checked={selectedIds.has(recipe.id)}
                                            onChange={() => toggleSelected(recipe.id)}
                                        />

                                        {/* Colonne 1 : Image du plat */}
                                        <div style={{ opacity: isVisible(recipe) ? 1 : 0.45, width: '48px', height: '48px', borderRadius: '12px', overflow: 'hidden', background: 'var(--surface-muted)', flexShrink: 0 }}>
                                            {recipe.image ? (
                                                <img
                                                    src={recipe.image}
                                                    alt={recipe.name}
                                                    style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                                                    onError={e => { e.currentTarget.style.display = 'none'; }}
                                                />
                                            ) : (
                                                <div style={{ width: '100%', height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                                    <ChefHat size={18} color="var(--text-muted)" />
                                                </div>
                                            )}
                                        </div>

                                        {/* Colonne 2 : Nom et Temps de préparation */}
                                        <div style={{ minWidth: 0 }}>
                                            <p style={{ margin: 0, fontSize: '14px', fontWeight: 600, color: 'var(--text-main)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                                                {recipe.name}
                                            </p>
                                            {recipe.prep_time && (
                                                <div style={{ display: 'flex', alignItems: 'center', gap: '4px', marginTop: '3px' }}>
                                                    <Clock size={11} color="var(--text-muted)" />
                                                    <span style={{ fontSize: '12px', color: 'var(--text-muted)', fontWeight: 500 }}>{recipe.prep_time}</span>
                                                </div>
                                            )}
                                        </div>

                                        {/* Colonne 3 : Région d'origine */}
                                        <div style={{ minWidth: 0, display: 'flex', alignItems: 'center', gap: '5px', color: 'var(--text-secondary)', fontSize: '12px', fontWeight: 500 }}>
                                            {recipe.region ? (
                                                <>
                                                    <MapPin size={12} color="var(--text-muted)" style={{ flexShrink: 0 }} />
                                                    <span style={{ minWidth: 0, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }} title={recipe.region}>
                                                        {recipe.region}
                                                    </span>
                                                </>
                                            ) : '—'}
                                        </div>

                                        {/* Colonne 4 : Badge de Catégorie */}
                                        <div style={{ minWidth: 0 }}>
                                            <span
                                                title={catMeta.label || recipe.category || '—'}
                                                style={{
                                                    display: 'inline-block', fontSize: '12px', fontWeight: 600,
                                                    color: 'var(--text-secondary)', background: 'var(--surface-muted)',
                                                    border: '1px solid var(--border)',
                                                    borderRadius: '999px', padding: '4px 10px',
                                                    whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis',
                                                    maxWidth: '100%', boxSizing: 'border-box',
                                                }}
                                            >
                                                {catMeta.label || recipe.category || '—'}
                                            </span>
                                        </div>

                                        {/* Colonne 5 : Badge de Difficulté */}
                                        <div>
                                            {recipe.difficulty ? (
                                                <span style={{
                                                    display: 'inline-block', fontSize: '12px', fontWeight: 600,
                                                    color: diffMeta.color, background: diffMeta.bg,
                                                    borderRadius: '999px', padding: '4px 10px',
                                                }}>
                                                    {recipe.difficulty}
                                                </span>
                                            ) : (
                                                <span style={{ color: 'var(--text-muted)', fontSize: '13px' }}>—</span>
                                            )}
                                        </div>

                                        {/* Colonne 6 : Page Enfants */}
                                        <div>
                                            <button
                                                type="button"
                                                className={`kids-toggle${kidsPlaceOf(recipe) === 'none' ? '' : ' is-on'}`}
                                                aria-pressed={kidsPlaceOf(recipe) !== 'none'}
                                                aria-label={`Page Enfants : ${recipe.name}`}
                                                title={kidsPlaceOf(recipe) === 'none' ? 'Ajouter à la page Enfants' : 'Retirer de la page Enfants'}
                                                disabled={savingKidsId === recipe.id}
                                                onClick={() => toggleKids(recipe)}
                                            >
                                                {{ none: 'Ajouter', both: 'Affichée', only: 'Seulement' }[kidsPlaceOf(recipe)]}
                                            </button>
                                        </div>

                                        {/* Colonne 7 : Visibilité dans l’app */}
                                        <div>
                                            <button
                                                type="button"
                                                className={`kids-toggle recipe-visibility${isVisible(recipe) ? ' is-on' : ''}`}
                                                aria-pressed={isVisible(recipe)}
                                                aria-label={`Afficher dans l’app : ${recipe.name}`}
                                                title={isVisible(recipe) ? 'Masquer de l’app' : 'Afficher dans l’app'}
                                                disabled={savingVisibility.has(recipe.id)}
                                                onClick={() => setVisibility([recipe], !isVisible(recipe))}
                                            >
                                                {isVisible(recipe) ? <Eye size={14} /> : <EyeOff size={14} />}
                                                {isVisible(recipe) ? 'Visible' : 'Masquée'}
                                            </button>
                                        </div>

                                        {/* Colonne 8 : Boutons Modifier / Supprimer */}
                                        <div className="row-actions">
                                            <Link to={`/recipes/edit/${recipe.id}`} className="row-action" title="Modifier" aria-label={`Modifier ${recipe.name}`}>
                                                <Edit2 size={16} />
                                            </Link>
                                            <button
                                                onClick={() => handleDelete(recipe.id)}
                                                disabled={isDeleting}
                                                className="row-action is-danger"
                                                title="Supprimer"
                                                aria-label={`Supprimer ${recipe.name}`}
                                            >
                                                <Trash2 size={16} />
                                            </button>
                                        </div>
                                    </div>
                                );
                            })}
                        </>

                        {/* Bas du tableau : Compteur de résultats */}
                        <div style={{ padding: '12px 20px', borderTop: '1px solid var(--border)', background: 'var(--surface-hover)', borderRadius: '0 0 20px 20px' }}>
                            <p style={{ margin: 0, fontSize: '12px', color: 'var(--text-muted)', fontWeight: 600 }}>
                                {filteredRecipes.length} recette{filteredRecipes.length !== 1 ? 's' : ''} affichée{filteredRecipes.length !== 1 ? 's' : ''}
                                {recipes.length !== filteredRecipes.length && ` sur ${recipes.length}`}
                            </p>
                        </div>
                    </>
                )}
            </div>

            {/* Styles d'animation CSS */}
            <style>{`
                @keyframes shimmer {
                    0%   { background-position: -200% 0; }
                    100% { background-position:  200% 0; }
                }
                @keyframes spin {
                    from { transform: rotate(0deg); }
                    to   { transform: rotate(360deg); }
                }
            `}</style>

            {/* Fenêtre surgissante (Modal) de l'assistant IA */}
            {showAIWizard && (
                <RecipeAIWizard
                    onClose={() => setShowAIWizard(false)}
                    onSaved={() => { fetchRecipes(); }}
                />
            )}
            {showBatch && (
                <RecipeBatchWizard
                    onClose={() => setShowBatch(false)}
                    onSaved={() => { fetchRecipes(); }}
                />
            )}
        </div>
    );
}
