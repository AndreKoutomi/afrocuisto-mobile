import {
    GalleryHorizontal, LayoutGrid, Flame, CalendarDays,
    Globe, Sparkles, Trophy, AlignJustify, Tag, Heart, Clock, ListOrdered
} from '../components/SolarIcons';

export interface AppSectionTypeSpec {
    value: string;
    label: string;
    description: string;
    icon: any;
    color: string;
    bg: string;
}

/**
 * Types de sections correspondant exactement aux composants de HomeScreen.kt & HomeShowcaseSections.kt
 */
export const APP_SECTION_TYPES: AppSectionTypeSpec[] = [
    {
        value: 'carousel_hero',
        label: 'Carrousel principal',
        description: 'Les grandes photos qui défilent en haut de l’accueil.',
        icon: GalleryHorizontal,
        color: '#6b0103',
        bg: 'rgba(107, 1, 3, 0.12)',
    },
    {
        value: 'popular_grid',
        label: 'Grille de recettes',
        description: 'Une sélection de recettes en cartes, sur deux colonnes.',
        icon: LayoutGrid,
        color: '#10b981',
        bg: 'rgba(16, 185, 129, 0.12)',
    },
    {
        value: 'express_horizontal',
        label: 'Recettes express',
        description: 'Une rangée à faire défiler, les plus rapides d’abord.',
        icon: Flame,
        color: '#3b82f6',
        bg: 'rgba(59, 130, 246, 0.12)',
    },
    {
        value: 'category_circles',
        label: 'Catégories en images',
        description: 'Des raccourcis ronds vers les catégories, illustrés par un plat.',
        icon: Tag,
        color: '#6b0103',
        bg: 'rgba(107, 1, 3, 0.12)',
    },
    {
        value: 'smart_collections',
        label: 'Envies du moment',
        description: 'Des sélections automatiques : vite prêt, sans stress, peu d’ingrédients…',
        icon: Heart,
        color: '#db2777',
        bg: 'rgba(219, 39, 119, 0.12)',
    },
    {
        value: 'time_picker',
        label: 'Selon le temps disponible',
        description: 'On choisit une durée, l’app montre les plats qui tiennent dedans.',
        icon: Clock,
        color: '#0891b2',
        bg: 'rgba(8, 145, 178, 0.12)',
    },
    {
        value: 'top_ranked',
        label: 'Classement',
        description: 'La liste numérotée des meilleurs plats.',
        icon: ListOrdered,
        color: '#8b5cf6',
        bg: 'rgba(139, 92, 246, 0.12)',
    },
    {
        value: 'daily_menu',
        label: 'Menu du jour',
        description: 'Une idée de repas par onglet : déjeuner, dîner, convivial.',
        icon: CalendarDays,
        color: '#f59e0b',
        bg: 'rgba(245, 158, 11, 0.12)',
    },
    {
        value: 'terroir_atlas',
        label: 'Voyage par terroirs',
        description: 'Des cartes par pays ou région, qui ouvrent leurs recettes.',
        icon: Globe,
        color: '#0891b2',
        bg: 'rgba(8, 145, 178, 0.12)',
    },
    {
        value: 'chef_secrets',
        label: 'Secrets du chef',
        description: 'Des cartes d’astuces et de gestes à ouvrir.',
        icon: Sparkles,
        color: '#8b5cf6',
        bg: 'rgba(139, 92, 246, 0.12)',
    },
    {
        value: 'weekly_challenge',
        label: 'Défi de la semaine',
        description: 'Un plat à relever, avec la progression de la communauté.',
        icon: Trophy,
        color: '#ec4899',
        bg: 'rgba(236, 72, 153, 0.12)',
    },
    {
        value: 'categories',
        label: 'Catégories de la page Recettes',
        description: 'Ajoute vos propres catégories à la page Recettes.',
        icon: LayoutGrid,
        color: '#6b0103',
        bg: 'rgba(107, 1, 3, 0.12)',
    },
    {
        value: 'title',
        label: 'Titre libre',
        description: 'Un titre et un sous-titre entre deux sections.',
        icon: AlignJustify,
        color: '#6366f1',
        bg: 'rgba(99, 102, 241, 0.12)',
    },
    {
        value: 'kids_banner',
        label: 'Bannière enfants',
        description: 'Une bannière colorée qui ouvre la page Enfants.',
        icon: Sparkles,
        color: '#f59e0b',
        bg: 'rgba(245, 158, 11, 0.12)',
    },
];

export function getAppSectionTypeMeta(type: string): AppSectionTypeSpec {
    return (
        APP_SECTION_TYPES.find((t) => t.value === type) || {
            value: type,
            label: type || 'Section App',
            description: 'Ancien type : l’app l’affiche en grille de recettes.',
            icon: AlignJustify,
            color: '#6b7280',
            bg: 'rgba(107, 114, 128, 0.12)',
        }
    );
}
