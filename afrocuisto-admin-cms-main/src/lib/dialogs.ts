/**
 * Confirmations et messages de l’admin, à la place de window.confirm et window.alert.
 * DialogHost (monté une fois dans App) les affiche.
 */

export interface DialogOptions {
    title: string;
    message?: string;
    /** Texte à copier, par exemple une commande SQL. */
    code?: string;
    confirmLabel?: string;
    cancelLabel?: string;
    /** Action qui supprime ou perd quelque chose. */
    danger?: boolean;
}

export interface DialogRequest extends DialogOptions {
    id: number;
    kind: 'confirm' | 'info';
    resolve: (accepted: boolean) => void;
}

export type ToastTone = 'success' | 'error' | 'info';
export interface Toast { id: number; tone: ToastTone; text: string }

export interface DialogState { dialogs: DialogRequest[]; toasts: Toast[] }

let state: DialogState = { dialogs: [], toasts: [] };
let nextId = 1;
const listeners = new Set<() => void>();
const update = (patch: Partial<DialogState>) => {
    state = { ...state, ...patch };
    listeners.forEach(listener => listener());
};

export const dialogStore = {
    subscribe(listener: () => void) {
        listeners.add(listener);
        return () => { listeners.delete(listener); };
    },
    get: () => state,
};

const open = (kind: DialogRequest['kind'], options: DialogOptions) => new Promise<boolean>(resolve => {
    update({ dialogs: [...state.dialogs, { ...options, id: nextId++, kind, resolve }] });
});

export const confirmAction = (options: DialogOptions) => open('confirm', options);
export const showInfo = async (options: DialogOptions) => { await open('info', options); };

export function closeDialog(id: number, accepted: boolean) {
    const dialog = state.dialogs.find(d => d.id === id);
    if (!dialog) return;
    update({ dialogs: state.dialogs.filter(d => d.id !== id) });
    dialog.resolve(accepted);
}

export function notify(text: string, tone: ToastTone = 'success') {
    // Le même message deux fois de suite n’en montre qu’un.
    const toast = { id: nextId++, tone, text };
    update({ toasts: [...state.toasts.filter(t => t.text !== text), toast].slice(-4) });
}

export const dismissToast = (id: number) => update({ toasts: state.toasts.filter(t => t.id !== id) });
