import { useState } from 'react';
import type { ReactNode } from 'react';
import type {
    TitleAccentStyle, TitleFontFamily, TitleFontWeight, TitleStyleConfig, TitleTextAlign, TitleTextTransform,
} from '../lib/titleSectionStyle';
import { DEFAULT_TITLE_STYLE } from '../lib/titleSectionStyle';
import { AdminSelect } from './AdminSelect';
import { Field, TextInput, Toggle } from './SectionContentEditor';

interface TitleStyleEditorProps {
    title: string;
    value: TitleStyleConfig;
    onChange: (next: TitleStyleConfig) => void;
}

const WEIGHTS: Record<TitleFontWeight, string> = {
    '400': 'Normal', '500': 'Moyen', '600': 'Semi-gras', '700': 'Gras', '800': 'Extra-gras', '900': 'Noir',
};
const FAMILIES: Record<TitleFontFamily, string> = {
    default: 'Police de l’app', sans: 'Sans empattement', serif: 'Avec empattements', mono: 'Chasse fixe',
};
const ACCENTS: Record<TitleAccentStyle, string> = { none: 'Aucun', left: 'Barre à gauche', bottom: 'Trait dessous', badge: 'Pastille' };
const CASES: Record<TitleTextTransform, string> = {
    none: 'Comme saisi', uppercase: 'MAJUSCULES', lowercase: 'minuscules', capitalize: 'Chaque Mot',
};
const ALIGNS: [TitleTextAlign, string][] = [['left', 'Gauche'], ['center', 'Centre'], ['right', 'Droite']];

function Choice<T extends string>({ label, value, options, onChange }: { label: string; value: T; options: Record<T, string>; onChange: (v: T) => void }) {
    return (
        <AdminSelect
            ariaLabel={label}
            value={value}
            onChange={v => onChange(v as T)}
            options={(Object.keys(options) as T[]).map(key => ({ value: key, label: options[key] }))}
        />
    );
}

function Range({ value, min, max, step = 1, onChange }: { value: number; min: number; max: number; step?: number; onChange: (v: number) => void }) {
    return (
        <span className="ce-range">
            <input type="range" min={min} max={max} step={step} value={value} onChange={e => onChange(Number(e.target.value))} />
            <output>{value}</output>
        </span>
    );
}

/** Couleur, ou vide pour suivre le thème de l’app. */
function ColorField({ label, value, fallback, onChange }: { label: string; value: string; fallback: string; onChange: (v: string) => void }): ReactNode {
    return (
        <div className="ce-field">
            <span className="ce-label">{label}</span>
            <span className="ce-color">
                <input type="color" aria-label={label} value={value || fallback} onChange={e => onChange(e.target.value.toUpperCase())} />
                <button type="button" aria-pressed={!value} className={`ce-chip ce-swatch-auto ${value ? '' : 'is-active'}`} onClick={() => onChange('')}>Auto</button>
            </span>
        </div>
    );
}

export function TitleStyleEditor({ title, value, onChange }: TitleStyleEditorProps) {
    const [previewDark, setPreviewDark] = useState(false);
    const set = (patch: Partial<TitleStyleConfig>) => onChange({ ...value, ...patch });

    const previewText = title.trim() || 'Votre titre';
    const previewFontFamily =
        value.fontFamily === 'serif'
            ? 'Georgia, Cambria, "Times New Roman", serif'
            : value.fontFamily === 'mono'
              ? 'ui-monospace, SFMono-Regular, Menlo, monospace'
              : 'inherit';
    const textDecorations =
        [value.underline ? 'underline' : '', value.strikethrough ? 'line-through' : ''].filter(Boolean).join(' ') || 'none';

    return (
        <section className="ce-panel">
            <header className="sm-panel-head">
                <div>
                    <h3>Apparence</h3>
                    <p>Aperçu du rendu dans l’app.</p>
                </div>
                <div className="segmented" role="group" aria-label="Thème de l’aperçu">
                    <button type="button" aria-pressed={!previewDark} className={`segmented-item ${previewDark ? '' : 'is-active'}`} onClick={() => setPreviewDark(false)}>Clair</button>
                    <button type="button" aria-pressed={previewDark} className={`segmented-item ${previewDark ? 'is-active' : ''}`} onClick={() => setPreviewDark(true)}>Sombre</button>
                </div>
            </header>

            <div className={`ce-title-stage ${previewDark ? 'is-dark' : ''}`}>
                <div
                    style={{
                        paddingTop: `${value.paddingTop}px`,
                        paddingBottom: `${value.paddingBottom}px`,
                        paddingLeft: `${value.paddingHorizontal}px`,
                        paddingRight: `${value.paddingHorizontal}px`,
                        background: previewDark
                            ? (value.darkBackgroundColor || (value.backgroundColor === '#FFFFFF' || value.backgroundColor === '#F8FAFC' || value.backgroundColor === '#FFF7ED' ? '#1E293B' : value.backgroundColor) || 'transparent')
                            : (value.backgroundColor || 'transparent'),
                        borderRadius: (previewDark ? (value.darkBackgroundColor || value.backgroundColor) : value.backgroundColor) ? `${value.borderRadius}px` : undefined,
                        display: 'flex',
                        flexDirection: 'column',
                        alignItems:
                            value.textAlign === 'center'
                                ? 'center'
                                : value.textAlign === 'right'
                                  ? 'flex-end'
                                  : 'flex-start',
                    }}
                >
                    <div
                        style={{
                            display: 'flex',
                            alignItems: 'center',
                            gap: '10px',
                            width: value.accentStyle === 'left' || value.accentStyle === 'bottom' ? '100%' : undefined,
                            justifyContent:
                                value.textAlign === 'center'
                                    ? 'center'
                                    : value.textAlign === 'right'
                                      ? 'flex-end'
                                      : 'flex-start',
                        }}
                    >
                        {value.accentStyle === 'left' && (
                            <span style={{ width: '4px', height: `${Math.max(18, value.fontSize)}px`, borderRadius: '99px', background: value.accentColor || '#6b0103', flexShrink: 0 }} />
                        )}
                        <div
                            style={{
                                fontSize: `${value.fontSize}px`,
                                fontWeight: Number(value.fontWeight),
                                fontFamily: previewFontFamily,
                                fontStyle: value.italic ? 'italic' : 'normal',
                                textDecoration: textDecorations,
                                textTransform: value.textTransform,
                                letterSpacing: `${value.letterSpacing}px`,
                                lineHeight: value.lineHeightMultiplier,
                                textAlign: value.textAlign,
                                color: previewDark
                                    ? (value.darkTextColor || (!value.textColor || value.textColor === '#111827' ? '#F8FAFC' : value.textColor))
                                    : (value.textColor || '#111827'),
                                ...(value.accentStyle === 'badge'
                                    ? {
                                          background: `${value.accentColor || '#6b0103'}1F`,
                                          padding: '5px 14px',
                                          borderRadius: '999px',
                                          border: `1px solid ${value.accentColor || '#6b0103'}55`,
                                      }
                                    : {}),
                            }}
                        >
                            {previewText}
                        </div>
                    </div>
                    {value.accentStyle === 'bottom' && (
                        <div style={{ width: '48px', height: '3.5px', borderRadius: '99px', background: value.accentColor || '#6b0103', marginTop: '6px' }} />
                    )}
                    {value.subtitle.trim() && (
                        <div
                            style={{
                                marginTop: `${value.subtitleSpacingTop}px`,
                                fontSize: `${value.subtitleFontSize}px`,
                                fontWeight: Number(value.subtitleFontWeight),
                                fontFamily:
                                    value.subtitleFontFamily === 'serif'
                                        ? 'Georgia, Cambria, "Times New Roman", serif'
                                        : value.subtitleFontFamily === 'mono'
                                          ? 'ui-monospace, SFMono-Regular, Menlo, monospace'
                                          : 'inherit',
                                fontStyle: value.subtitleItalic ? 'italic' : 'normal',
                                textDecoration:
                                    [
                                        value.subtitleUnderline ? 'underline' : '',
                                        value.subtitleStrikethrough ? 'line-through' : '',
                                    ]
                                        .filter(Boolean)
                                        .join(' ') || 'none',
                                textTransform: value.subtitleTextTransform,
                                letterSpacing: `${value.subtitleLetterSpacing}px`,
                                lineHeight: value.subtitleLineHeightMultiplier,
                                color: previewDark
                                    ? (value.darkSubtitleTextColor || (!value.subtitleTextColor || value.subtitleTextColor === '#6B7280' ? '#94A3B8' : value.subtitleTextColor))
                                    : (value.subtitleTextColor || '#6b7280'),
                                textAlign: value.textAlign,
                                width: '100%',
                            }}
                        >
                            {value.subtitle}
                        </div>
                    )}
                </div>
            </div>

            <div className="ce-grid">
                <Field label="Sous-titre" wide><TextInput value={value.subtitle} placeholder="Facultatif" onChange={subtitle => set({ subtitle })} /></Field>
                <Field label="Taille"><Range min={12} max={36} value={value.fontSize} onChange={fontSize => set({ fontSize })} /></Field>
                <Field label="Épaisseur"><Choice label="Épaisseur" value={value.fontWeight} options={WEIGHTS} onChange={fontWeight => set({ fontWeight })} /></Field>
                <div className="ce-field">
                    <span className="ce-label">Alignement</span>
                    <div className="ce-chips">
                        {ALIGNS.map(([align, label]) => (
                            <button key={align} type="button" aria-pressed={value.textAlign === align} className={`ce-chip ${value.textAlign === align ? 'is-active' : ''}`} onClick={() => set({ textAlign: align })}>{label}</button>
                        ))}
                    </div>
                </div>
                <Field label="Décor"><Choice label="Décor" value={value.accentStyle} options={ACCENTS} onChange={accentStyle => set({ accentStyle })} /></Field>
                <ColorField label="Couleur du titre" value={value.textColor} fallback="#111827" onChange={textColor => set({ textColor })} />
                {value.accentStyle !== 'none' && (
                    <Field label="Couleur du décor">
                        <span className="ce-color"><input type="color" value={value.accentColor || '#6b0103'} onChange={e => set({ accentColor: e.target.value.toUpperCase() })} /></span>
                    </Field>
                )}
            </div>

            <details className="ce-item">
                <summary><span className="ce-item-title">Réglages avancés</span></summary>
                <div className="ce-grid">
                    <Field label="Police"><Choice label="Police" value={value.fontFamily} options={FAMILIES} onChange={fontFamily => set({ fontFamily })} /></Field>
                    <Field label="Casse"><Choice label="Casse" value={value.textTransform} options={CASES} onChange={textTransform => set({ textTransform })} /></Field>
                    <Toggle checked={value.italic} label="Italique" onChange={italic => set({ italic })} />
                    <Toggle checked={value.underline} label="Souligné" onChange={underline => set({ underline })} />
                    <Field label="Taille du sous-titre"><Range min={10} max={24} step={0.5} value={value.subtitleFontSize} onChange={subtitleFontSize => set({ subtitleFontSize })} /></Field>
                    <Field label="Espace entre les lettres"><Range min={-1} max={6} step={0.5} value={value.letterSpacing} onChange={letterSpacing => set({ letterSpacing })} /></Field>
                    <Field label="Marge au-dessus"><Range min={0} max={32} value={value.paddingTop} onChange={paddingTop => set({ paddingTop })} /></Field>
                    <Field label="Marge en dessous"><Range min={0} max={32} value={value.paddingBottom} onChange={paddingBottom => set({ paddingBottom })} /></Field>
                    <ColorField label="Couleur du sous-titre" value={value.subtitleTextColor} fallback="#6B7280" onChange={subtitleTextColor => set({ subtitleTextColor })} />
                    <ColorField label="Fond" value={value.backgroundColor} fallback="#FFF7ED" onChange={backgroundColor => set({ backgroundColor })} />
                    <ColorField label="Titre en mode sombre" value={value.darkTextColor || ''} fallback="#F8FAFC" onChange={darkTextColor => set({ darkTextColor })} />
                    <ColorField label="Sous-titre en mode sombre" value={value.darkSubtitleTextColor || ''} fallback="#94A3B8" onChange={darkSubtitleTextColor => set({ darkSubtitleTextColor })} />
                    <ColorField label="Fond en mode sombre" value={value.darkBackgroundColor || ''} fallback="#1E293B" onChange={darkBackgroundColor => set({ darkBackgroundColor })} />
                    {value.backgroundColor && (
                        <Field label="Arrondi du fond"><Range min={0} max={28} value={value.borderRadius} onChange={borderRadius => set({ borderRadius })} /></Field>
                    )}
                    <div className="sm-wide">
                        <button type="button" className="btn btn-secondary" onClick={() => onChange({ ...DEFAULT_TITLE_STYLE, subtitle: value.subtitle })}>Rétablir l’apparence d’origine</button>
                    </div>
                </div>
            </details>
        </section>
    );
}
