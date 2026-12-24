import { useState } from 'react';
import { BookOpen, Check, ExternalLink, Globe, Loader2, Plus, X } from '../SolarIcons';
import { MAX_LINKS, parseLink, type FoundSource } from '../../lib/recipeResearch';

interface Props {
    dish: string;
    region: string;
    found: FoundSource[];
    searching: boolean;
    searchFailed: boolean;
    picked: string[];
    links: string[];
    pasted: string;
    onPicked: (ids: string[]) => void;
    onLinks: (links: string[]) => void;
    onPasted: (text: string) => void;
    onRetry: () => void;
}

export function SourcesPanel({ dish, region, found, searching, searchFailed, picked, links, pasted, onPicked, onLinks, onPasted, onRetry }: Props) {
    const [link, setLink] = useState('');
    const [linkError, setLinkError] = useState('');
    const [pasting, setPasting] = useState(!!pasted);

    const addLink = () => {
        const url = parseLink(link);
        if (!url) { setLinkError('Collez une adresse complète, par exemple https://site.com/recette.'); return; }
        if (/(^|\.)(youtube\.com|youtu\.be|tiktok\.com|facebook\.com|instagram\.com)$/.test(new URL(url).hostname)) {
            setLinkError('Les vidéos et réseaux sociaux ne peuvent pas être lus. Collez plutôt le texte de la recette.');
            return;
        }
        if (!links.includes(url)) onLinks([...links, url]);
        setLink('');
        setLinkError('');
    };
    const google = `https://www.google.com/search?q=${encodeURIComponent(['recette', dish, region].filter(Boolean).join(' '))}`;

    return (
        <section className="sm-panel">
            <div className="sm-panel-head">
                <div>
                    <h3>Sources</h3>
                    <p>La recette est écrite à partir de ces pages, pas de mémoire. Une vraie recette détaillée donne le meilleur résultat.</p>
                </div>
                {searching && <span className="ra-status"><Loader2 size={14} className="animate-spin" /> Recherche…</span>}
            </div>

            {found.length > 0 && (
                <ul className="ra-sources">
                    {found.map(source => {
                        const on = picked.includes(source.id);
                        return (
                            <li key={source.id} className={on ? 'is-on' : undefined}>
                                <label>
                                    <input type="checkbox" checked={on} onChange={() => onPicked(on ? picked.filter(id => id !== source.id) : [...picked, source.id])} />
                                    <span className="ra-check" aria-hidden="true">{on && <Check size={13} />}</span>
                                    <span className="ra-source-text"><strong>{source.title}</strong><small>{source.site}</small></span>
                                </label>
                                <a className="btn-icon" href={source.url} target="_blank" rel="noreferrer" aria-label={`Ouvrir ${source.title}`}><ExternalLink size={15} /></a>
                            </li>
                        );
                    })}
                </ul>
            )}
            {!searching && searchFailed && (
                <p className="ra-note">Wikipédia et Wikibooks ne répondent pas. <button type="button" onClick={onRetry}>Réessayer</button></p>
            )}
            {!searching && !searchFailed && found.length === 0 && (
                <p className="ra-note">{dish.trim().length > 2
                    ? 'Aucune page libre trouvée pour ce plat. Ajoutez un lien ou collez une recette.'
                    : 'Écrivez le nom du plat : les pages Wikipédia et Wikibooks apparaîtront ici.'}</p>
            )}

            {links.length > 0 && (
                <ul className="ra-sources">
                    {links.map(url => (
                        <li key={url} className="is-on">
                            <span className="ra-link"><Globe size={16} /><span className="ra-source-text"><strong>{new URL(url).hostname.replace(/^www\./, '')}</strong><small>{url}</small></span></span>
                            <button type="button" className="btn-icon" onClick={() => onLinks(links.filter(l => l !== url))} aria-label={`Retirer ${url}`}><X size={15} /></button>
                        </li>
                    ))}
                </ul>
            )}

            {links.length < MAX_LINKS && (
                <div className="ce-field">
                    <label className="ce-label" htmlFor="ra-link">Lien d’une recette</label>
                    <div className="ra-add">
                        <input
                            id="ra-link"
                            className="form-control"
                            inputMode="url"
                            value={link}
                            placeholder="https://…"
                            onChange={e => { setLink(e.target.value); setLinkError(''); }}
                            onKeyDown={e => { if (e.key === 'Enter') { e.preventDefault(); addLink(); } }}
                        />
                        <button type="button" className="btn btn-secondary" onClick={addLink} disabled={!link.trim()}><Plus size={15} /> Ajouter</button>
                    </div>
                    {linkError && <p className="sm-error" role="alert">{linkError}</p>}
                </div>
            )}

            {pasting ? (
                <div className="ce-field">
                    <label className="ce-label" htmlFor="ra-paste">Texte de la recette</label>
                    <textarea id="ra-paste" className="form-control" rows={6} value={pasted} onChange={e => onPasted(e.target.value)} placeholder="Collez ici une recette de famille, d’un livre ou d’un message." />
                </div>
            ) : null}
            <div className="ra-actions">
                {!pasting && <button type="button" className="btn btn-secondary" onClick={() => setPasting(true)}><BookOpen size={15} /> Coller une recette</button>}
                {dish.trim() && <a className="btn btn-secondary" href={google} target="_blank" rel="noreferrer"><ExternalLink size={15} /> Chercher sur Google</a>}
            </div>
        </section>
    );
}
