import { useEffect, useRef, useSyncExternalStore } from 'react';
import { createPortal } from 'react-dom';
import { closeDialog, dialogStore, dismissToast, notify } from '../lib/dialogs';
import type { DialogRequest, Toast } from '../lib/dialogs';
import { AlertCircle, CheckCircle2, Info, Trash2, X } from './SolarIcons';
import './dialogs.css';

function Dialog({ dialog }: { dialog: DialogRequest }) {
    const ref = useRef<HTMLDivElement>(null);
    const { id, kind, danger } = dialog;

    useEffect(() => {
        const previous = document.activeElement as HTMLElement | null;
        // Le premier bouton est le plus sûr : Entrée ne doit pas confirmer par réflexe.
        ref.current?.querySelector<HTMLElement>('button')?.focus();
        // En capture : la modale placée dessous ne doit pas voir ces touches.
        const onKey = (e: KeyboardEvent) => {
            if (e.key !== 'Escape' && e.key !== 'Tab') return;
            e.preventDefault();
            e.stopImmediatePropagation();
            if (e.key === 'Escape') { closeDialog(id, false); return; }
            const buttons = [...ref.current!.querySelectorAll<HTMLElement>('button')];
            const at = buttons.indexOf(document.activeElement as HTMLElement);
            buttons[(at + (e.shiftKey ? -1 : 1) + buttons.length) % buttons.length]?.focus();
        };
        window.addEventListener('keydown', onKey, true);
        return () => {
            window.removeEventListener('keydown', onKey, true);
            if (previous?.isConnected) previous.focus();
        };
    }, [id]);

    const Icon = danger ? Trash2 : kind === 'confirm' ? AlertCircle : Info;
    return (
        <div className="modal-overlay dlg-overlay" onMouseDown={e => { if (e.target === e.currentTarget) closeDialog(id, false); }}>
            <div ref={ref} className="modal-content dlg" role="alertdialog" aria-modal="true" aria-labelledby={`dlg-t-${id}`} aria-describedby={dialog.message ? `dlg-m-${id}` : undefined}>
                <span className={`dlg-icon ${danger ? 'is-danger' : ''}`}><Icon size={22} /></span>
                <h2 id={`dlg-t-${id}`}>{dialog.title}</h2>
                {dialog.message && <p id={`dlg-m-${id}`}>{dialog.message}</p>}
                {dialog.code && <pre>{dialog.code}</pre>}
                <div className="dlg-actions">
                    {kind === 'confirm' && (
                        <button type="button" data-cancel className="btn btn-secondary" onClick={() => closeDialog(id, false)}>{dialog.cancelLabel || 'Annuler'}</button>
                    )}
                    <button type="button" data-accept className={`btn ${danger ? 'dlg-danger' : 'btn-primary'}`} onClick={() => closeDialog(id, true)}>
                        {dialog.confirmLabel || (kind === 'info' ? 'Compris' : 'Confirmer')}
                    </button>
                </div>
            </div>
        </div>
    );
}

function ToastItem({ toast }: { toast: Toast }) {
    useEffect(() => {
        const timer = setTimeout(() => dismissToast(toast.id), toast.tone === 'error' ? 9000 : 4500);
        return () => clearTimeout(timer);
    }, [toast.id, toast.tone]);
    const Icon = toast.tone === 'success' ? CheckCircle2 : toast.tone === 'error' ? AlertCircle : Info;
    return (
        <div className={`toast is-${toast.tone}`} role={toast.tone === 'error' ? 'alert' : 'status'}>
            <Icon size={19} />
            <span>{toast.text}</span>
            <button type="button" className="btn-icon" onClick={() => dismissToast(toast.id)} aria-label="Fermer le message"><X size={15} /></button>
        </div>
    );
}

type Control = HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement;

/** Nom d’un champ, même quand son libellé est seulement placé au-dessus de lui. */
function fieldName(field: Control): string {
    let label = field.labels?.[0]?.textContent || field.getAttribute('aria-label');
    for (let box = field.parentElement, i = 0; !label && box && i < 3; box = box.parentElement, i++) {
        if (box.querySelectorAll('input, textarea, select').length > 1) break;
        label = box.querySelector('label')?.textContent ?? null;
    }
    return (label || '').replace(/\*/g, '').trim();
}

/** Remplace les bulles « Veuillez renseigner ce champ » du navigateur. */
function useFieldWarnings() {
    useEffect(() => {
        let handled = false;
        const onInvalid = (event: Event) => {
            event.preventDefault();
            const field = event.target as Control;
            field.setAttribute('aria-invalid', 'true');
            field.addEventListener('input', () => field.removeAttribute('aria-invalid'), { once: true });
            // Le navigateur signale tous les champs d’un coup : on parle du premier.
            if (handled) return;
            handled = true;
            setTimeout(() => { handled = false; }, 0);
            field.focus();
            const name = fieldName(field);
            const text = field.validity.valueMissing
                ? (name ? `Remplissez le champ « ${name} ».` : 'Un champ obligatoire est vide.')
                : (name ? `${name} : ${field.validationMessage}` : field.validationMessage);
            notify(text, 'error');
        };
        document.addEventListener('invalid', onInvalid, true);
        return () => document.removeEventListener('invalid', onInvalid, true);
    }, []);
}

export function DialogHost() {
    const { dialogs, toasts } = useSyncExternalStore(dialogStore.subscribe, dialogStore.get);
    useFieldWarnings();
    const current = dialogs[0];
    return createPortal(
        <>
            {current && <Dialog key={current.id} dialog={current} />}
            <div className="toasts">{toasts.map(t => <ToastItem key={t.id} toast={t} />)}</div>
        </>,
        document.body,
    );
}
