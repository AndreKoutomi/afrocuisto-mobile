export interface KidsBannerConfig {
    /** Fermée : la bannière reste sur l’accueil, affiche « Bientôt » et ne s’ouvre pas. */
    isOpen: boolean;
    subtitle: string;
    buttonLabel: string;
    imageUrl: string;
    backgroundColor: string;
    badge: string;
}

export const KIDS_BANNER_PREFIX = '__kids_banner__:';

export const DEFAULT_KIDS_BANNER: KidsBannerConfig = {
    isOpen: true,
    subtitle: 'Des recettes faciles et amusantes pour les petits chefs',
    buttonLabel: 'Ouvrir',
    imageUrl: '',
    backgroundColor: '#F5A800',
    badge: 'ENFANTS',
};

export function encodeKidsBannerItem(config: KidsBannerConfig): string[] {
    return [KIDS_BANNER_PREFIX + JSON.stringify(config)];
}

export function decodeKidsBannerItems(items?: string[] | null): KidsBannerConfig {
    const raw = items?.find((item) => typeof item === 'string' && item.startsWith(KIDS_BANNER_PREFIX));
    if (!raw) return { ...DEFAULT_KIDS_BANNER };
    try {
        const parsed = JSON.parse(raw.slice(KIDS_BANNER_PREFIX.length));
        return {
            ...DEFAULT_KIDS_BANNER,
            ...(parsed && typeof parsed === 'object' ? parsed : {}),
        };
    } catch {
        return { ...DEFAULT_KIDS_BANNER };
    }
}
