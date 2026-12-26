/**
 * Génération en lot : une liste de plats, chacun passe par le même travail que « Générer avec l’IA »
 * (sources réelles, rédaction, relecture), puis il est enregistré sans relecture humaine.
 * Par défaut les recettes sont masquées dans l’app : on les relit et on leur donne une photo avant de les montrer.
 */
import { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Link } from 'react-router-dom';
import { Check, Layers, Loader2, RotateCcw, X } from './SolarIcons';
import { aiService } from '../lib/ai';
import { confirmAction } from '../lib/dialogs';
import { supabaseAdmin } from '../lib/supabase';
import { countChecks, findSources, plain, toRecipeFields } from '../lib/recipeResearch';
import { Field, TextArea } from './SectionContentEditor';
import { useModalFocus } from './useModalFocus';
import './content-editor.css';
import './sections/section-modal.css';
import './recipe-ai/recipe-ai.css';

interface Props {
    onClose: () => void;
    onSaved?: () => void;
}

type Status = 'waiting' | 'running' | 'added' | 'skipped' | 'failed';
interface Item {
    key: string;
    dish: string;
    region: string;
    notes: string;
    status: Status;
    detail: string;
    id?: string;
    checks?: number;
}
interface Known { id: string; name: string; names: string[] }

/** Deux plats en même temps : assez pour avancer, sans surcharger le service d’IA. */
const PARALLEL = 2;

/** « Nom ; Pays ; précisions », une ligne par plat. Accepte aussi « Nom (Pays) » et « Nom — Pays ». */
function parseDishes(text: string) {
    const seen = new Set<string>();
    return text.split(/\r?\n/).flatMap(line => {
        const clean = line.replace(/^\s*(\d+[.)-]|[-*•])\s*/, '').trim();
        if (!clean) return [];
        const [first = '', second = '', ...rest] = clean.split(/\s*[;|\t]\s*|\s+[—–]\s+/);
        let dish = first, region = second;
        const inParens = !region && dish.match(/^(.*?)\s*\(([^)]+)\)\s*$/);
        if (inParens) [dish, region] = [inParens[1], inParens[2]];
        dish = dish.trim();
        if (!dish || seen.has(plain(dish))) return [];
        seen.add(plain(dish));
        return [{ dish, region: region.trim(), notes: rest.join(' ; ').trim() }];
    });
}

/** Le nom et chaque nom local de l’alias (« Agidi, Kpanbou », « Agoun (Bénin) / Iyan (Nigeria) »). */
const namesOf = (name: string, alias?: string | null) =>
    [name, ...(alias || '').split(/[,/;]| ou /)].map(n => plain(n.replace(/\([^)]*\)/g, ''))).filter(n => n.length > 2);

let lastId = 0;
/** Même forme que les autres recettes (rec_ + horodatage), sans doublon quand deux plats finissent ensemble. */
const newRecipeId = () => { lastId = Math.max(Date.now(), lastId + 1); return `rec_${lastId}`; };

export function RecipeBatchWizard({ onClose, onSaved }: Props) {
    const [text, setText] = useState('');
    const [visible, setVisible] = useState(false);
    const [items, setItems] = useState<Item[]>([]);
    const [running, setRunning] = useState(false);
    const [known, setKnown] = useState<Known[]>([]);
    const [loaded, setLoaded] = useState(false);
    const [error, setError] = useState('');
    const stopRef = useRef<AbortController | null>(null);
    const knownRef = useRef<Known[]>([]);

    const started = items.length > 0;
    const parsed = useMemo(() => parseDishes(text), [text]);
    const twinOf = (dish: string, list = known) => list.find(k => k.names.includes(plain(dish)));
    const fresh = parsed.filter(p => !twinOf(p.dish));
    const count = (status: Status) => items.filter(i => i.status === status).length;
    const done = items.filter(i => i.status !== 'waiting' && i.status !== 'running').length;

    const close = async () => {
        if (running && !await confirmAction({
            title: 'Arrêter la génération en lot ?',
            message: 'Les recettes déjà ajoutées restent dans le catalogue. Les plats en cours sont abandonnés.',
            confirmLabel: 'Arrêter', cancelLabel: 'Continuer',
        })) return;
        stopRef.current?.abort();
        onClose();
    };
    const dialogRef = useModalFocus(close);

    useEffect(() => {
        dialogRef.current?.querySelector<HTMLTextAreaElement>('textarea')?.focus();
        supabaseAdmin.from('recipes').select('id, name, alias').then(({ data }) => {
            const list = (data || []).map(r => ({ id: r.id, name: r.name, names: namesOf(r.name, r.alias) }));
            knownRef.current = list;
            setKnown(list);
            setLoaded(true);
        });
        return () => stopRef.current?.abort();
    }, [dialogRef]);

    // Fermer l’onglet arrête tout : on prévient tant que des plats restent à faire.
    useEffect(() => {
        if (!running) return;
        const warn = (e: BeforeUnloadEvent) => { e.preventDefault(); };
        window.addEventListener('beforeunload', warn);
        return () => window.removeEventListener('beforeunload', warn);
    }, [running]);

    const update = (key: string, patch: Partial<Item>) => setItems(prev => prev.map(i => (i.key === key ? { ...i, ...patch } : i)));

    async function makeOne(item: Item, signal: AbortSignal) {
        const before = twinOf(item.dish, knownRef.current);
        if (before) { update(item.key, { status: 'skipped', detail: `Déjà au catalogue : ${before.name}`, id: before.id }); return; }
        update(item.key, { status: 'running', detail: 'Recherche des sources' });

        const found = await findSources(item.dish, signal).catch(() => []);
        const sources = found.filter(s => s.match).slice(0, 3);
        const request = { dish: item.dish, region: item.region, notes: item.notes, mode: 'complete' as const, detail: 'detailed' as const };
        const onStage = (stage: 'write' | 'review') => update(item.key, { detail: stage === 'write' ? 'Rédaction de la fiche' : 'Contrôle de chaque ingrédient et étape' });

        let draft;
        let fromMemory = sources.length === 0;
        try {
            draft = await aiService.writeRecipe(request, sources, onStage, signal);
        } catch (err) {
            // Une page qui décrit le plat sans donner sa recette ne suffit pas : on réessaie de mémoire, tout sera « à vérifier ».
            if (signal.aborted || sources.length === 0) throw err;
            fromMemory = true;
            draft = await aiService.writeRecipe(request, [], onStage, signal);
        }
        signal.throwIfAborted();

        const fields = toRecipeFields(draft);
        if (!fields.name || !fields.category || fields.ingredients.length === 0 || fields.steps.length === 0) {
            throw new Error('Fiche incomplète : il manque la catégorie, les ingrédients ou les étapes.');
        }
        // L’IA a pu donner au plat un nom déjà présent (« Pounded yam » devenu « Igname pilée »).
        const after = twinOf(fields.name, knownRef.current);
        if (after) { update(item.key, { status: 'skipped', detail: `Déjà au catalogue : ${after.name}`, id: after.id }); return; }

        const id = newRecipeId();
        const { ingredients, steps, prep_steps: _prep, cook_steps: _cook, ...columns } = fields;
        void _prep; void _cook;
        const { error: failed } = await supabaseAdmin.from('recipes').insert([{ id, origine_humaine: '', ...columns, ingredients, steps, is_visible: visible }]);
        if (failed) throw new Error(`Enregistrement impossible : ${failed.message}`);

        knownRef.current = [...knownRef.current, { id, name: fields.name, names: namesOf(fields.name, fields.alias) }];
        const checks = countChecks(draft);
        update(item.key, {
            status: 'added', id, checks,
            detail: `${fromMemory ? 'Écrite sans source' : `${draft.sources.length} source${draft.sources.length > 1 ? 's' : ''}`} · ${checks ? `${checks} élément${checks > 1 ? 's' : ''} à vérifier` : 'rien à vérifier'}`,
        });
    }

    async function run(list: Item[]) {
        const controller = new AbortController();
        stopRef.current = controller;
        setRunning(true);
        setError('');
        const queue = [...list];
        const worker = async () => {
            while (queue.length && !controller.signal.aborted) {
                const item = queue.shift()!;
                try {
                    await makeOne(item, controller.signal);
                } catch (err) {
                    if (controller.signal.aborted) { update(item.key, { status: 'waiting', detail: 'Arrêté' }); break; }
                    update(item.key, { status: 'failed', detail: (err as Error).message || 'La génération a échoué.' });
                }
            }
        };
        await Promise.all(Array.from({ length: PARALLEL }, worker));
        setRunning(false);
        onSaved?.();
    }

    const start = () => {
        if (fresh.length === 0) { setError('Tous ces plats sont déjà dans le catalogue.'); return; }
        const list = parsed.map((p, n) => ({ ...p, key: `${n}-${p.dish}`, status: 'waiting' as Status, detail: '' }));
        setItems(list);
        run(list);
    };
    const resume = () => run(items.filter(i => i.status === 'waiting' || i.status === 'failed'));
    const left = count('waiting') + count('failed');

    return createPortal(
        <div className="modal-overlay sm-overlay" onMouseDown={e => { if (e.target === e.currentTarget) close(); }}>
            <div ref={dialogRef} className="modal-content sm-dialog ra-dialog" role="dialog" aria-modal="true" aria-labelledby="recipe-batch-title" tabIndex={-1}>
                <header className="sm-head">
                    <span className="sm-head-icon"><Layers size={20} /></span>
                    <div className="sm-head-text">
                        <h2 id="recipe-batch-title">Générer en lot</h2>
                        <p>{started ? `${done} sur ${items.length} · ${count('added')} ajoutée${count('added') > 1 ? 's' : ''}` : 'Plusieurs plats à la suite, avec la même méthode que la génération unique.'}</p>
                    </div>
                    <button type="button" className="btn-icon" onClick={close} aria-label="Fermer"><X size={18} /></button>
                </header>

                <div className="sm-body">
                    {!started && (
                        <form id="recipe-batch-form" onSubmit={e => { e.preventDefault(); start(); }} noValidate>
                            <section className="sm-panel">
                                <Field label="Plats, un par ligne" wide>
                                    <TextArea value={text} rows={10} placeholder={'Ndolé ; Cameroun\nThiéboudienne ; Sénégal\nKoshari ; Égypte ; la version du Caire'} onChange={setText} />
                                </Field>
                                <p className="ra-note">Écrivez « Nom ; Pays », et des précisions après un second point-virgule si besoin.</p>
                                {parsed.length > 0 && (
                                    <p className="ra-note">
                                        {fresh.length} plat{fresh.length > 1 ? 's' : ''} à générer
                                        {parsed.length > fresh.length && <> · {parsed.length - fresh.length} déjà au catalogue, ignoré{parsed.length - fresh.length > 1 ? 's' : ''} : {parsed.filter(p => twinOf(p.dish)).map(p => p.dish).join(', ')}</>}
                                    </p>
                                )}
                            </section>
                            <section className="sm-panel">
                                <div className="ra-option" role="group" aria-label="Dans l’app">
                                    <div>
                                        <strong>Dans l’app</strong>
                                        <small>{visible ? 'Visibles dès leur ajout, sans photo ni relecture.' : 'Masquées : affichez-les une fois relues et munies d’une photo.'}</small>
                                    </div>
                                    <div className="segmented">
                                        <button type="button" aria-pressed={!visible} className={`segmented-item ${!visible ? 'is-active' : ''}`} onClick={() => setVisible(false)}>Masquées</button>
                                        <button type="button" aria-pressed={visible} className={`segmented-item ${visible ? 'is-active' : ''}`} onClick={() => setVisible(true)}>Visibles</button>
                                    </div>
                                </div>
                                <p className="ra-note">Les informations que les sources ne donnent pas sont complétées par l’IA. Gardez cet onglet ouvert pendant la génération.</p>
                            </section>
                        </form>
                    )}

                    {started && (
                        <>
                            <div className="rb-bar" role="progressbar" aria-valuemin={0} aria-valuemax={items.length} aria-valuenow={done} aria-label="Avancement">
                                <span style={{ width: `${(done / items.length) * 100}%` }} />
                            </div>
                            <ol className="rb-list">
                                {items.map(item => (
                                    <li key={item.key} className={`rb-item is-${item.status}`}>
                                        <span className="rb-icon" aria-hidden="true">
                                            {item.status === 'running' ? <Loader2 size={14} className="animate-spin" /> : item.status === 'added' ? <Check size={14} /> : item.status === 'failed' ? <X size={14} /> : null}
                                        </span>
                                        <div>
                                            <strong>{item.dish}{item.region && <small> · {item.region}</small>}</strong>
                                            <p>{item.status === 'waiting' && !item.detail ? 'En attente' : item.detail}</p>
                                        </div>
                                        {item.id && <Link to={`/recipes/edit/${item.id}`} target="_blank" rel="noreferrer">Ouvrir</Link>}
                                    </li>
                                ))}
                            </ol>
                        </>
                    )}
                </div>

                <footer className="sm-foot">
                    {error && <p className="sm-error" role="alert">{error}</p>}
                    {!running && started && (
                        <p className="ra-status" role="status">
                            {count('added')} ajoutée{count('added') > 1 ? 's' : ''}{!visible && count('added') ? ', masquée' + (count('added') > 1 ? 's' : '') : ''} · {count('skipped')} ignorée{count('skipped') > 1 ? 's' : ''} · {count('failed')} en échec
                        </p>
                    )}
                    <div className="sm-foot-actions">
                        {!started && <>
                            <button type="button" className="btn btn-secondary" onClick={close}>Annuler</button>
                            <button type="submit" form="recipe-batch-form" className="btn btn-primary" disabled={fresh.length === 0 || !loaded}>
                                <Layers size={16} /> Générer {fresh.length || ''} recette{fresh.length > 1 ? 's' : ''}
                            </button>
                        </>}
                        {running && <button type="button" className="btn btn-secondary" onClick={() => stopRef.current?.abort()}>Arrêter</button>}
                        {!running && started && <>
                            {left > 0 && <button type="button" className="btn btn-secondary" onClick={resume}><RotateCcw size={15} /> Reprendre les {left} restant{left > 1 ? 's' : ''}</button>}
                            <button type="button" className="btn btn-primary" onClick={onClose}>Terminer</button>
                        </>}
                    </div>
                </footer>
            </div>
        </div>,
        document.body,
    );
}
