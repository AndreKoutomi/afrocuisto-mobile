import type { KidsBannerConfig } from '../../lib/kidsBanner';
import { DEFAULT_KIDS_BANNER } from '../../lib/kidsBanner';
import { Field, TextInput, Toggle } from '../SectionContentEditor';
import { ImageField } from './ImageField';

export function KidsBannerEditor({ title, value, onChange }: {
    title: string; value: KidsBannerConfig; onChange: (next: KidsBannerConfig) => void;
}) {
    const set = (patch: Partial<KidsBannerConfig>) => onChange({ ...value, ...patch });
    const color = /^#[0-9a-f]{6}$/i.test(value.backgroundColor) ? value.backgroundColor : DEFAULT_KIDS_BANNER.backgroundColor;
    return (
        <section className="sm-panel">
            <header className="sm-panel-head">
                <div>
                    <h3>Bannière</h3>
                    <p>Elle ouvre la page Enfants, qui montre les plats ajoutés depuis Recettes, dans la colonne « Page Enfants ».</p>
                </div>
            </header>
            <Toggle
                checked={value.isOpen}
                onChange={isOpen => set({ isOpen })}
                label="Page Enfants ouverte"
                hint={value.isOpen ? 'Toucher la bannière ouvre la page.' : 'La bannière affiche « Bientôt » et ne s’ouvre pas.'}
            />
            <div
                className="sm-kids"
                aria-hidden="true"
                style={{
                    backgroundColor: color,
                    backgroundImage: value.imageUrl
                        ? `linear-gradient(90deg, ${color} 0%, ${color}E6 38%, transparent 75%), url(${JSON.stringify(value.imageUrl)})`
                        : undefined,
                }}
            >
                {value.badge && <span className="sm-kids-badge">{value.badge}</span>}
                <strong>{title || 'Coin des Petits Chefs'}</strong>
                <span>{value.subtitle || DEFAULT_KIDS_BANNER.subtitle}</span>
                <span className="sm-kids-cta">{value.isOpen ? value.buttonLabel || 'Ouvrir' : 'Bientôt'}</span>
            </div>
            <div className="ce-grid">
                <Field label="Sous-titre" wide><TextInput value={value.subtitle} placeholder={DEFAULT_KIDS_BANNER.subtitle} onChange={subtitle => set({ subtitle })} /></Field>
                <Field label="Étiquette"><TextInput value={value.badge} placeholder="ENFANTS" onChange={badge => set({ badge })} /></Field>
                <Field label="Texte du bouton"><TextInput value={value.buttonLabel} placeholder="Ouvrir" onChange={buttonLabel => set({ buttonLabel })} /></Field>
                <Field label="Couleur de fond">
                    <span className="ce-color">
                        <input type="color" value={color} onChange={e => set({ backgroundColor: e.target.value })} />
                        <TextInput value={value.backgroundColor} placeholder="#F5A800" onChange={backgroundColor => set({ backgroundColor })} />
                    </span>
                </Field>
                <ImageField label="Image" hint="Vide : la photo de la première recette enfants." prefix="kids_banner" value={value.imageUrl} onChange={imageUrl => set({ imageUrl })} />
            </div>
        </section>
    );
}
