import { useState, useEffect } from 'react';
import { supabase, supabaseAdmin } from '../lib/supabase';
import { AdminSelect } from '../components/AdminSelect';
import { useNavigate, useParams, Link } from 'react-router-dom';
import { ArrowLeft, Save, Search, Utensils, CheckCircle2, ImagePlus, X } from '../components/SolarIcons';
import { APP_SECTION_TYPES, getAppSectionTypeMeta } from '../lib/sectionTypes';
import { TitleStyleEditor } from '../components/TitleStyleEditor';
import {
    DEFAULT_TITLE_STYLE,
    decodeTitleStyleItems,
    encodeTitleStyleItem,
} from '../lib/titleSectionStyle';
import type { TitleStyleConfig } from '../lib/titleSectionStyle';
import {
    DEFAULT_KIDS_BANNER,
    decodeKidsBannerItems,
    encodeKidsBannerItem,
} from '../lib/kidsBanner';
import type { KidsBannerConfig } from '../lib/kidsBanner';

interface RecipeSummary {
    id: string;
    name: string;
    category: string;
    image: string;
    region: string;
    prep_time: string;
}

export function SectionForm() {
    const { id } = useParams();
    const navigate = useNavigate();

    const [title, setTitle] = useState('');
    const [sectionType, setSectionType] = useState(APP_SECTION_TYPES[0].value);
    const [orderIndex, setOrderIndex] = useState(0);
    const [isActive, setIsActive] = useState(true);
    const [itemIds, setItemIds] = useState<string[]>([]);
    const [titleStyle, setTitleStyle] = useState<TitleStyleConfig>({ ...DEFAULT_TITLE_STYLE });
    const [kidsBanner, setKidsBanner] = useState<KidsBannerConfig>({ ...DEFAULT_KIDS_BANNER });
    const [uploadingBannerImage, setUploadingBannerImage] = useState(false);

    const [recipes, setRecipes] = useState<RecipeSummary[]>([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [loading, setLoading] = useState(false);
    const [initialLoading, setInitialLoading] = useState(true);

    useEffect(() => {
        async function fetchData() {
            try {
                const { data: recipeData } = await supabaseAdmin
                    .from('recipes')
                    .select('id, name, category, image, region, prep_time')
                    .order('name');
                if (recipeData) setRecipes(recipeData);

                if (id) {
                    const { data: sectionData, error } = await supabaseAdmin
                        .from('home_sections')
                        .select('*')
                        .eq('id', id)
                        .single();
                    if (sectionData && !error) {
                        setTitle(sectionData.title || '');
                        setSectionType(sectionData.section_type || 'recipes');
                        setOrderIndex(sectionData.order_index ?? 0);
                        setIsActive(sectionData.is_active ?? true);
                        setItemIds(sectionData.item_ids || []);
                        if (sectionData.section_type === 'title') {
                            setTitleStyle(decodeTitleStyleItems(sectionData.item_ids));
                        } else if (sectionData.section_type === 'kids_banner') {
                            setKidsBanner(decodeKidsBannerItems(sectionData.item_ids));
                        }
                    }
                }
            } catch (err) {
                console.error('Erreur chargement section:', err);
            } finally {
                setInitialLoading(false);
            }
        }
        fetchData();
    }, [id]);

    const toggleRecipe = (recipeId: string) => {
        setItemIds(prev =>
            prev.includes(recipeId) ? prev.filter(x => x !== recipeId) : [...prev, recipeId]
        );
    };

    const handleKidsBannerImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const ext = (file.name.split('.').pop() || 'jpg').toLowerCase();
        const filePath = `kids_banner_${Date.now()}_${Math.random().toString(36).slice(2, 8)}.${ext}`;
        setUploadingBannerImage(true);
        try {
            const { error: uploadError } = await supabaseAdmin.storage
                .from('recipe-images')
                .upload(filePath, file, { contentType: file.type || 'image/jpeg' });
            if (uploadError) throw uploadError;
            const { data } = supabase.storage.from('recipe-images').getPublicUrl(filePath);
            setKidsBanner(prev => ({ ...prev, imageUrl: data.publicUrl }));
        } catch (err) {
            console.error('Upload banner image error:', err);
            alert("Erreur lors du téléchargement de l'image.");
        } finally {
            setUploadingBannerImage(false);
            e.target.value = '';
        }
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!title.trim()) {
            alert('Le titre de la section est requis.');
            return;
        }
        setLoading(true);
        try {
            const payload = {
                title: title.trim(),
                section_type: sectionType,
                item_ids: sectionType === 'title'
                    ? encodeTitleStyleItem(titleStyle)
                    : sectionType === 'kids_banner'
                        ? encodeKidsBannerItem(kidsBanner)
                        : itemIds,
                order_index: Number(orderIndex) || 0,
                is_active: isActive,
            };

            if (id) {
                const { error } = await supabaseAdmin.from('home_sections').update(payload).eq('id', id);
                if (error) throw error;
            } else {
                const { error } = await supabaseAdmin.from('home_sections').insert([payload]);
                if (error) throw error;
            }
            navigate('/sections');
        } catch (err: any) {
            alert('Erreur lors de l’enregistrement : ' + err.message);
        } finally {
            setLoading(false);
        }
    };

    const filteredRecipes = recipes.filter(r =>
        !searchTerm ||
        r.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
        (r.region || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
        (r.category || '').toLowerCase().includes(searchTerm.toLowerCase())
    );

    if (initialLoading) {
        return <div style={{ padding: '40px', textAlign: 'center', color: '#9ca3af' }}>Chargement...</div>;
    }

    return (
        <div style={{ maxWidth: '960px', margin: '0 auto' }}>
            <Link
                to="/sections"
                style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', color: '#6b7280', fontWeight: 700, fontSize: '13px', textDecoration: 'none', marginBottom: '20px' }}
            >
                <ArrowLeft size={16} /> Retour aux sections
            </Link>

            <form onSubmit={handleSubmit} className="card" style={{ padding: '28px', borderRadius: '22px' }}>
                <h2 style={{ margin: '0 0 24px', fontSize: '20px', fontWeight: 800, color: '#111827' }}>
                    {id ? 'Modifier la Section' : 'Nouvelle Section d’Accueil'}
                </h2>

                <div className="grid-2-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '18px', marginBottom: '20px' }}>
                    <div>
                        <label style={{ display: 'block', fontSize: '12px', fontWeight: 800, color: '#374151', marginBottom: '6px' }}>
                            Titre de la section *
                        </label>
                        <input
                            type="text"
                            required
                            placeholder="Ex: Plats populaires du Bénin"
                            value={title}
                            onChange={e => setTitle(e.target.value)}
                            style={{ width: '100%', padding: '12px 14px', borderRadius: '12px', border: '1.5px solid #e5e7eb', fontSize: '14px', outline: 'none', boxSizing: 'border-box' }}
                        />
                    </div>

                    <div>
                        <label style={{ display: 'block', fontSize: '12px', fontWeight: 800, color: '#374151', marginBottom: '6px' }}>
                            Type d’affichage
                        </label>
                        <AdminSelect
                            ariaLabel="Type d’affichage"
                            value={sectionType}
                            onChange={setSectionType}
                            options={APP_SECTION_TYPES.map(type => ({ value: type.value, label: type.label }))}
                            style={{ width: '100%' }}
                            triggerStyle={{ height: '46px' }}
                        />
                        <p style={{ margin: '6px 0 0', fontSize: '11.5px', color: 'var(--text-muted)' }}>
                            {getAppSectionTypeMeta(sectionType).description}
                        </p>
                    </div>

                    <div>
                        <label style={{ display: 'block', fontSize: '12px', fontWeight: 800, color: '#374151', marginBottom: '6px' }}>
                            Ordre d’affichage
                        </label>
                        <input
                            type="number"
                            min={0}
                            value={orderIndex}
                            onChange={e => setOrderIndex(Number(e.target.value))}
                            style={{ width: '100%', padding: '12px 14px', borderRadius: '12px', border: '1.5px solid #e5e7eb', fontSize: '14px', outline: 'none', boxSizing: 'border-box' }}
                        />
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px', paddingTop: '24px' }}>
                        <input
                            id="is_active_section"
                            type="checkbox"
                            checked={isActive}
                            onChange={e => setIsActive(e.target.checked)}
                            style={{ width: '18px', height: '18px', accentColor: 'var(--primary)' }}
                        />
                        <label htmlFor="is_active_section" style={{ fontSize: '14px', fontWeight: 700, color: '#111827', cursor: 'pointer' }}>
                            Section active (visible dans l’app)
                        </label>
                    </div>
                </div>

                {sectionType === 'title' && (
                    <TitleStyleEditor
                        title={title}
                        value={titleStyle}
                        onChange={setTitleStyle}
                    />
                )}

                {sectionType === 'kids_banner' && (
                    <div style={{ marginTop: '24px', borderTop: '1px solid #f0f0f0', paddingTop: '20px', display: 'flex', flexDirection: 'column', gap: '16px' }}>
                        <div>
                            <h3 style={{ margin: 0, fontSize: '15px', fontWeight: 800, color: '#111827' }}>
                                Configuration de la Bannière Enfants
                            </h3>
                            <p style={{ margin: '4px 0 0', fontSize: '12px', color: '#6b7280' }}>
                                Le titre de la section est le titre de la bannière. Les recettes affichées sont celles marquées « Recette Enfants » dans la fiche recette.
                            </p>
                        </div>

                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '14px' }}>
                            <div>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#374151', marginBottom: '6px' }}>Badge</label>
                                <input
                                    type="text"
                                    value={kidsBanner.badge}
                                    onChange={e => setKidsBanner(prev => ({ ...prev, badge: e.target.value }))}
                                    placeholder="ENFANTS"
                                    style={{ width: '100%', padding: '10px 12px', borderRadius: '10px', border: '1px solid #e5e7eb', fontSize: '13px', boxSizing: 'border-box' }}
                                />
                            </div>
                            <div>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#374151', marginBottom: '6px' }}>Libellé du bouton</label>
                                <input
                                    type="text"
                                    value={kidsBanner.buttonLabel}
                                    onChange={e => setKidsBanner(prev => ({ ...prev, buttonLabel: e.target.value }))}
                                    placeholder="Ouvrir"
                                    style={{ width: '100%', padding: '10px 12px', borderRadius: '10px', border: '1px solid #e5e7eb', fontSize: '13px', boxSizing: 'border-box' }}
                                />
                            </div>
                            <div>
                                <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#374151', marginBottom: '6px' }}>Couleur de fond</label>
                                <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <input
                                        type="color"
                                        value={kidsBanner.backgroundColor || '#F5A800'}
                                        onChange={e => setKidsBanner(prev => ({ ...prev, backgroundColor: e.target.value }))}
                                        style={{ width: '42px', height: '38px', borderRadius: '8px', border: '1px solid #e5e7eb', padding: '2px', cursor: 'pointer', background: '#fff' }}
                                    />
                                    <input
                                        type="text"
                                        value={kidsBanner.backgroundColor}
                                        onChange={e => setKidsBanner(prev => ({ ...prev, backgroundColor: e.target.value }))}
                                        placeholder="#F5A800"
                                        style={{ flex: 1, padding: '10px 12px', borderRadius: '10px', border: '1px solid #e5e7eb', fontSize: '13px', boxSizing: 'border-box' }}
                                    />
                                </div>
                            </div>
                        </div>

                        <div>
                            <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#374151', marginBottom: '6px' }}>Sous-titre</label>
                            <input
                                type="text"
                                value={kidsBanner.subtitle}
                                onChange={e => setKidsBanner(prev => ({ ...prev, subtitle: e.target.value }))}
                                placeholder="Des recettes faciles et amusantes pour les petits chefs"
                                style={{ width: '100%', padding: '10px 12px', borderRadius: '10px', border: '1px solid #e5e7eb', fontSize: '13px', boxSizing: 'border-box' }}
                            />
                        </div>

                        <div>
                            <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#374151', marginBottom: '6px' }}>Image de la bannière (optionnel)</label>
                            {kidsBanner.imageUrl ? (
                                <div style={{ position: 'relative', display: 'inline-block', borderRadius: '14px', overflow: 'hidden', border: '1px solid #e5e7eb' }}>
                                    <img
                                        src={kidsBanner.imageUrl}
                                        alt="Aperçu bannière"
                                        style={{ width: '240px', height: '120px', objectFit: 'cover', display: 'block' }}
                                    />
                                    <button
                                        type="button"
                                        onClick={() => setKidsBanner(prev => ({ ...prev, imageUrl: '' }))}
                                        title="Retirer l'image"
                                        style={{
                                            position: 'absolute',
                                            top: '8px',
                                            right: '8px',
                                            width: '28px',
                                            height: '28px',
                                            borderRadius: '999px',
                                            border: 'none',
                                            background: 'rgba(17, 24, 39, 0.78)',
                                            color: '#fff',
                                            display: 'flex',
                                            alignItems: 'center',
                                            justifyContent: 'center',
                                            cursor: 'pointer',
                                        }}
                                    >
                                        <X size={14} />
                                    </button>
                                </div>
                            ) : (
                                <label style={{
                                    display: 'flex',
                                    flexDirection: 'column',
                                    alignItems: 'center',
                                    justifyContent: 'center',
                                    gap: '8px',
                                    padding: '22px 16px',
                                    background: '#fafafa',
                                    border: '2px dashed #e5e7eb',
                                    borderRadius: '14px',
                                    cursor: 'pointer',
                                }}>
                                    <input
                                        type="file"
                                        accept="image/*"
                                        onChange={handleKidsBannerImageUpload}
                                        style={{ display: 'none' }}
                                    />
                                    {uploadingBannerImage ? (
                                        <span style={{ fontSize: '13px', fontWeight: 600, color: '#6b7280' }}>Téléchargement...</span>
                                    ) : (
                                        <>
                                            <div style={{ width: '40px', height: '40px', borderRadius: '12px', background: '#f3f4f6', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                                <ImagePlus size={20} color="#9ca3af" />
                                            </div>
                                            <div style={{ textAlign: 'center' }}>
                                                <div style={{ fontSize: '13px', fontWeight: 700, color: '#374151' }}>Cliquer pour uploader une image</div>
                                                <div style={{ fontSize: '11px', color: '#9ca3af', marginTop: '2px' }}>JPG, PNG, WEBP</div>
                                            </div>
                                        </>
                                    )}
                                </label>
                            )}
                        </div>

                        <div>
                            <div style={{ fontSize: '12px', fontWeight: 700, color: '#6b7280', marginBottom: '8px' }}>Aperçu en direct</div>
                            <div
                                style={{
                                    position: 'relative',
                                    width: '100%',
                                    height: '150px',
                                    borderRadius: '20px',
                                    overflow: 'hidden',
                                    backgroundColor: kidsBanner.backgroundColor || '#F5A800',
                                    backgroundImage: kidsBanner.imageUrl
                                        ? `linear-gradient(90deg, ${kidsBanner.backgroundColor || '#F5A800'} 0%, ${(kidsBanner.backgroundColor || '#F5A800')}E6 38%, transparent 75%), url(${kidsBanner.imageUrl})`
                                        : `linear-gradient(90deg, ${kidsBanner.backgroundColor || '#F5A800'} 0%, ${(kidsBanner.backgroundColor || '#F5A800')}CC 100%)`,
                                    backgroundSize: 'cover',
                                    backgroundPosition: 'center',
                                    padding: '18px',
                                    boxSizing: 'border-box',
                                    display: 'flex',
                                    flexDirection: 'column',
                                    justifyContent: 'space-between',
                                }}
                            >
                                <div>
                                    {kidsBanner.badge && (
                                        <span style={{ display: 'inline-block', padding: '3px 9px', borderRadius: '999px', background: 'rgba(255,255,255,0.24)', color: '#fff', fontSize: '10px', fontWeight: 800, letterSpacing: '0.8px', marginBottom: '6px' }}>
                                            {kidsBanner.badge}
                                        </span>
                                    )}
                                    <div style={{ color: '#fff', fontSize: '20px', fontWeight: 800, lineHeight: 1.15 }}>
                                        {title || 'Coin des Petits Chefs'}
                                    </div>
                                    <div style={{ color: 'rgba(255,255,255,0.92)', fontSize: '13px', marginTop: '4px', maxWidth: '240px' }}>
                                        {kidsBanner.subtitle || DEFAULT_KIDS_BANNER.subtitle}
                                    </div>
                                </div>
                                <div>
                                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px', padding: '7px 14px', borderRadius: '999px', background: '#fff', color: '#1e1e2d', fontSize: '12px', fontWeight: 800 }}>
                                        {kidsBanner.buttonLabel || 'Ouvrir'} ›
                                    </span>
                                </div>
                            </div>
                        </div>
                    </div>
                )}

                {sectionType !== 'title' && sectionType !== 'kids_banner' && (
                <div style={{ marginTop: '24px', borderTop: '1px solid #f0f0f0', paddingTop: '20px' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px', flexWrap: 'wrap', gap: '10px' }}>
                        <div>
                            <h3 style={{ margin: 0, fontSize: '15px', fontWeight: 800, color: '#111827' }}>
                                Recettes incluses ({itemIds.length} sélectionnée{itemIds.length > 1 ? 's' : ''})
                            </h3>
                            <p style={{ margin: '2px 0 0', fontSize: '12px', color: '#6b7280' }}>
                                Sélectionnez les recettes à afficher dans cette section.
                            </p>
                        </div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', background: '#f9fafb', padding: '8px 14px', borderRadius: '12px', border: '1px solid #e5e7eb' }}>
                            <Search size={15} color="#9ca3af" />
                            <input
                                type="text"
                                placeholder="Filtrer les recettes..."
                                value={searchTerm}
                                onChange={e => setSearchTerm(e.target.value)}
                                style={{ border: 'none', background: 'transparent', outline: 'none', fontSize: '13px', width: '180px' }}
                            />
                        </div>
                    </div>

                    {filteredRecipes.length === 0 ? (
                        <div style={{ padding: '32px', textAlign: 'center', background: '#f9fafb', borderRadius: '14px', color: '#9ca3af', fontSize: '13px' }}>
                            <Utensils size={24} style={{ margin: '0 auto 8px', opacity: 0.5 }} />
                            Aucune recette trouvée dans le catalogue.
                        </div>
                    ) : (
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(220px, 1fr))', gap: '10px', maxHeight: '380px', overflowY: 'auto', padding: '4px' }}>
                            {filteredRecipes.map(recipe => {
                                const selected = itemIds.includes(recipe.id);
                                return (
                                    <div
                                        key={recipe.id}
                                        onClick={() => toggleRecipe(recipe.id)}
                                        style={{
                                            display: 'flex',
                                            alignItems: 'center',
                                            gap: '10px',
                                            padding: '10px',
                                            borderRadius: '14px',
                                            border: selected ? '2px solid var(--primary)' : '1px solid #e5e7eb',
                                            background: selected ? '#fff7ed' : '#fff',
                                            cursor: 'pointer',
                                            transition: 'all 0.15s',
                                        }}
                                    >
                                        {recipe.image ? (
                                            <img src={recipe.image} alt={recipe.name} style={{ width: '44px', height: '44px', borderRadius: '10px', objectFit: 'cover', flexShrink: 0 }} />
                                        ) : (
                                            <div style={{ width: '44px', height: '44px', borderRadius: '10px', background: '#f3f4f6', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                                                <Utensils size={16} color="#9ca3af" />
                                            </div>
                                        )}
                                        <div style={{ flex: 1, minWidth: 0 }}>
                                            <div style={{ fontSize: '13px', fontWeight: 700, color: '#111827', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                                                {recipe.name}
                                            </div>
                                            <div style={{ fontSize: '11px', color: '#6b7280', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                                                {recipe.region || recipe.category || recipe.id}
                                            </div>
                                        </div>
                                        {selected && <CheckCircle2 size={18} color="var(--primary)" style={{ flexShrink: 0 }} />}
                                    </div>
                                );
                            })}
                        </div>
                    )}
                </div>
                )}

                <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '12px', marginTop: '28px' }}>
                    <Link
                        to="/sections"
                        style={{ padding: '12px 20px', borderRadius: '12px', background: '#f3f4f6', color: '#374151', fontWeight: 700, fontSize: '13px', textDecoration: 'none' }}
                    >
                        Annuler
                    </Link>
                    <button
                        type="submit"
                        disabled={loading}
                        style={{ display: 'flex', alignItems: 'center', gap: '8px', padding: '12px 24px', borderRadius: '12px', border: 'none', background: 'var(--primary)', color: '#fff', fontWeight: 700, fontSize: '13px', cursor: 'pointer' }}
                    >
                        <Save size={16} /> {loading ? 'Enregistrement...' : 'Enregistrer la section'}
                    </button>
                </div>
            </form>
        </div>
    );
}
