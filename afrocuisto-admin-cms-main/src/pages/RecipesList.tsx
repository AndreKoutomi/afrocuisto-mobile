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
import { supabase, supabaseAdmin } from '../lib/supabase'; // Client pour communiquer avec la base de données
import { Plus, Edit2, Trash2, Search, RefreshCw, ChefHat, Clock, MapPin, Filter, X, Sparkles, Database } from '../components/SolarIcons'; // Collection d'icônes
import { Link, useSearchParams } from 'react-router-dom'; // Outils de navigation
import { RecipeAIWizard } from '../components/RecipeAIWizard';
import { AdminSelect } from '../components/AdminSelect';
import { seedDemoRecipesAndSections } from '../lib/seedRecipes';

// Définition des catégories avec leurs couleurs pour l'affichage
const CATEGORIES = [
    { value: "Pâtes et Céréales (Wɔ̌)", label: "Pâtes & Céréales", color: '#d97706', bg: '#fef3c7' },
    { value: "Sauces (Nùsúnnú)", label: "Sauces", color: '#059669', bg: '#d1fae5' },
    { value: "Plats de Résistance & Ragoûts", label: "Plats de résistance", color: '#dc2626', bg: '#fee2e2' },
    { value: "Protéines & Grillades", label: "Grillades", color: '#7c3aed', bg: '#ede9fe' },
    { value: "Street Food & Snacks (Amuse-bouche)", label: "Street Food", color: '#0891b2', bg: '#e0f2fe' },
    { value: "Boissons & Douceurs", label: "Boissons", color: '#db2777', bg: '#fce7f3' },
    { value: "Condiments & Accompagnements", label: "Condiments", color: '#65a30d', bg: '#ecfccb' },
];

// Styles pour les badges de difficulté
const DIFFICULTY_META: Record<string, { color: string; bg: string }> = {
    'Facile': { color: '#059669', bg: '#d1fae5' },
    'Moyen': { color: '#d97706', bg: '#fef3c7' },
    'Difficile': { color: '#dc2626', bg: '#fee2e2' },
};

// Fonction utilitaire pour trouver le style d'une catégorie
function getCategoryMeta(cat: string) {
    return CATEGORIES.find(c => c.value === cat) || { label: cat, color: '#6b7280', bg: '#f3f4f6' };
}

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
    const [showAIWizard, setShowAIWizard] = useState(false); // Est-ce qu'on montre l'assistant IA ?
    const [seeding, setSeeding] = useState(false);

    async function handleSeedDemo() {
        if (!window.confirm('Importer les 6 recettes de démonstration et les sections initiales dans Supabase ?')) return;
        setSeeding(true);
        try {
            await seedDemoRecipesAndSections();
            await fetchRecipes();
            alert('Recettes et sections de démonstration importées avec succès !');
        } catch (err: any) {
            alert('Erreur lors de l’import : ' + (err?.message || err));
        } finally {
            setSeeding(false);
        }
    }

    // Fonction pour charger les recettes depuis Supabase
    async function fetchRecipes() {
        try {
            setLoading(true);
            const { data, error } = await supabase.from('recipes').select('*').order('name');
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
            return matchSearch && matchCat && matchDiff;
        });
    }, [recipes, searchTerm, filterCategory, filterDifficulty]);

    // Fonction de suppression d'une recette
    async function handleDelete(id: string) {
        if (!window.confirm('Supprimer cette recette ?')) return;
        setDeletingId(id);
        try {
            const { error } = await supabaseAdmin.from('recipes').delete().eq('id', id);
            if (error) throw error;
            // On retire la recette de l'écran sans tout recharger
            setRecipes(prev => prev.filter(r => r.id !== id));
        } catch (err) {
            console.error('Failed to delete:', err);
            alert('Erreur lors de la suppression.');
        } finally {
            setDeletingId(null);
        }
    }

    const hasActiveFilters = searchTerm || filterCategory || filterDifficulty;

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
                    <p style={{ margin: 0, color: 'var(--text-muted)', fontSize: '13.5px', fontWeight: 500 }}>
                        Gérez les plats, fiches techniques et spécialités culinaires
                    </p>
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
                        style={{
                            borderRadius: '999px', padding: '8px 15px',
                            fontSize: '12.5px', height: '36px',
                        }}
                        title="Importer les recettes de démonstration dans Supabase"
                    >
                        <Database size={14} /> {seeding ? 'Import...' : 'Importer démo'}
                    </button>
                    <button
                        onClick={() => setShowAIWizard(true)}
                        style={{
                            display: 'inline-flex', alignItems: 'center', gap: '7px',
                            background: 'var(--primary)',
                            color: '#fff', border: 'none',
                            borderRadius: '999px', padding: '8px 16px',
                            height: '36px',
                            fontSize: '12.5px', fontWeight: 700, cursor: 'pointer',
                            boxShadow: 'var(--shadow-primary)',
                        }}
                    >
                        <Sparkles size={15} /> Générer par IA
                    </button>
                </div>
            </div>

            {/* Barre de statistiques (Chiffres clés) */}
            <div className="grid-responsive-stats">
                {[
                    { label: 'Total recettes', value: recipes.length, icon: ChefHat, color: '#e87424', bg: 'rgba(232, 116, 36, 0.12)' },
                    { label: 'Résultats', value: filteredRecipes.length, icon: Search, color: '#6f7c2b', bg: 'rgba(111, 124, 43, 0.12)' },
                    { label: 'Catégories', value: [...new Set(recipes.map(r => r.category).filter(Boolean))].length, icon: Filter, color: '#e89b24', bg: 'rgba(232, 155, 36, 0.14)' },
                    { label: 'Régions', value: [...new Set(recipes.map(r => r.region).filter(Boolean))].length, icon: MapPin, color: 'var(--text-secondary)', bg: 'var(--surface-muted)' },
                ].map(stat => {
                    const Icon = stat.icon;
                    return (
                        <div key={stat.label} style={{ ...cardStyle, padding: '15px 18px', display: 'flex', alignItems: 'center', gap: '12px' }}>
                            <div style={{ width: '38px', height: '38px', borderRadius: '11px', background: stat.bg, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                                <Icon size={17} color={stat.color} />
                            </div>
                            <div>
                                <p style={{ margin: 0, fontSize: '21px', fontWeight: 800, color: 'var(--text-main)', lineHeight: 1 }}>{stat.value}</p>
                                <p style={{ margin: '4px 0 0', fontSize: '11px', color: 'var(--text-muted)', fontWeight: 600 }}>{stat.label}</p>
                            </div>
                        </div>
                    );
                })}
            </div>

            {/* Barre de filtres (Recherche et Sélecteurs) */}
            <div className="flex-responsive" style={{ ...cardStyle, padding: '16px 20px', marginBottom: '20px', display: 'flex', gap: '12px', alignItems: 'center', flexWrap: 'wrap' }}>
                <div style={{ flex: '1 1 100%', minWidth: '220px', position: 'relative', display: 'flex', alignItems: 'center' }}>
                    <Search size={16} color="#9ca3af" style={{ position: 'absolute', left: '13px' }} />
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

                {hasActiveFilters && (
                    <button
                        onClick={() => { setSearchTerm(''); setFilterCategory(''); setFilterDifficulty(''); }}
                        style={{
                            display: 'inline-flex', alignItems: 'center', gap: '6px',
                            padding: '0 14px', height: '42px', borderRadius: '12px',
                            background: '#fee2e2', border: 'none', cursor: 'pointer',
                            fontSize: '12px', fontWeight: 700, color: '#ef4444',
                        }}
                    >
                        <X size={14} /> Effacer
                    </button>
                )}
            </div>

            {/* Tableau des recettes */}
            <div className="table-mobile-card" style={{ ...cardStyle, width: '100%', overflowX: 'auto', boxSizing: 'border-box' }}>
                {loading ? (
                    // On affiche des barres de chargement (shimmer) si c'est en cours
                    <div style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                        {[1, 2, 3, 4, 5].map(i => (
                            <div key={i} style={{
                                height: '72px', borderRadius: '14px',
                                background: 'linear-gradient(90deg, #f3f4f6 0%, #e5e7eb 50%, #f3f4f6 100%)',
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
                        <p style={{ margin: 0, fontSize: '16px', fontWeight: 800, color: 'var(--text-main)' }}>Aucune recette trouvée</p>
                        <p style={{ margin: '6px 0 0', fontSize: '13px', color: 'var(--text-muted)' }}>Modifiez vos filtres ou ajoutez une nouvelle recette.</p>
                    </div>
                ) : (
                    <>
                        {/* En-tête du tableau (noms des colonnes) */}
                        <div className="table-header-hidden" style={{
                            display: 'grid',
                            gridTemplateColumns: '56px minmax(170px, 1.05fr) minmax(170px, 1fr) 185px 100px 96px',
                            gap: '0 12px',
                            padding: '12px 20px',
                            background: 'var(--surface-hover)',
                            borderRadius: '20px 20px 0 0',
                            borderBottom: '1px solid var(--border)',
                        }}>
                            {['Image', 'Nom', 'Région', 'Catégorie', 'Difficulté', 'Actions'].map(h => (
                                <span key={h} style={{ fontSize: '10px', fontWeight: 800, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.5px' }}>{h}</span>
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
                                            gridTemplateColumns: '56px minmax(170px, 1.05fr) minmax(170px, 1fr) 185px 100px 96px',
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
                                        {/* Colonne 1 : Image du plat */}
                                        <div style={{ width: '48px', height: '48px', borderRadius: '12px', overflow: 'hidden', background: 'var(--surface-muted)', flexShrink: 0 }}>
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
                                            <p style={{ margin: 0, fontSize: '14px', fontWeight: 700, color: 'var(--text-main)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                                                {recipe.name}
                                            </p>
                                            {recipe.prep_time && (
                                                <div style={{ display: 'flex', alignItems: 'center', gap: '4px', marginTop: '3px' }}>
                                                    <Clock size={11} color="var(--text-muted)" />
                                                    <span style={{ fontSize: '11px', color: 'var(--text-muted)', fontWeight: 500 }}>{recipe.prep_time}</span>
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
                                                    display: 'inline-block', fontSize: '10.5px', fontWeight: 700,
                                                    color: 'var(--text-secondary)', background: 'var(--surface-muted)',
                                                    border: '1px solid var(--border)',
                                                    borderRadius: '999px', padding: '4px 10px',
                                                    whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis',
                                                    maxWidth: '180px',
                                                }}
                                            >
                                                {catMeta.label || recipe.category || '—'}
                                            </span>
                                        </div>

                                        {/* Colonne 5 : Badge de Difficulté */}
                                        <div>
                                            {recipe.difficulty ? (
                                                <span style={{
                                                    display: 'inline-block', fontSize: '10.5px', fontWeight: 700,
                                                    color: diffMeta.color, background: diffMeta.bg,
                                                    borderRadius: '999px', padding: '4px 10px',
                                                }}>
                                                    {recipe.difficulty}
                                                </span>
                                            ) : (
                                                <span style={{ color: 'var(--text-muted)', fontSize: '13px' }}>—</span>
                                            )}
                                        </div>

                                        {/* Colonne 6 : Boutons Modifier / Supprimer */}
                                        <div style={{ display: 'flex', gap: '6px' }}>
                                            <Link
                                                to={`/recipes/edit/${recipe.id}`}
                                                style={{
                                                    width: '34px', height: '34px', borderRadius: '10px',
                                                    background: 'var(--surface-hover)', border: '1px solid var(--border)',
                                                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                    color: 'var(--text-secondary)', textDecoration: 'none', transition: 'all 0.15s',
                                                }}
                                                onMouseEnter={e => { (e.currentTarget as HTMLElement).style.background = 'var(--surface-muted)'; }}
                                                onMouseLeave={e => { (e.currentTarget as HTMLElement).style.background = 'var(--surface-hover)'; }}
                                            >
                                                <Edit2 size={14} />
                                            </Link>
                                            <button
                                                onClick={() => handleDelete(recipe.id)}
                                                disabled={isDeleting}
                                                style={{
                                                    width: '34px', height: '34px', borderRadius: '10px',
                                                    background: 'rgba(217, 72, 59, 0.12)', border: '1px solid rgba(217, 72, 59, 0.25)',
                                                    cursor: 'pointer', color: 'var(--danger)',
                                                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                                                    transition: 'all 0.15s',
                                                }}
                                                onMouseEnter={e => { (e.currentTarget as HTMLElement).style.background = 'rgba(217, 72, 59, 0.22)'; }}
                                                onMouseLeave={e => { (e.currentTarget as HTMLElement).style.background = 'rgba(217, 72, 59, 0.12)'; }}
                                            >
                                                <Trash2 size={14} />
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
        </div>
    );
}
