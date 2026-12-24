import { useEffect, useRef } from 'react';

const FOCUSABLE = 'button:not(:disabled), [href], input:not(:disabled), select:not(:disabled), textarea:not(:disabled), summary, [tabindex]:not([tabindex="-1"])';

/** Fenêtre modale : le clavier reste dedans, Échap ferme, et le focus revient d’où il venait. */
export function useModalFocus(onEscape: () => void) {
    const dialogRef = useRef<HTMLDivElement>(null);
    const escapeRef = useRef(onEscape);
    useEffect(() => { escapeRef.current = onEscape; });

    useEffect(() => {
        const previous = document.activeElement as HTMLElement | null;
        const overflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';
        dialogRef.current?.focus();
        const onKey = (e: KeyboardEvent) => {
            if (e.defaultPrevented) return;
            if (e.key === 'Escape') escapeRef.current();
            if (e.key !== 'Tab' || !dialogRef.current) return;
            const nodes = [...dialogRef.current.querySelectorAll<HTMLElement>(FOCUSABLE)].filter(n => n.offsetParent !== null);
            const first = nodes[0];
            const last = nodes[nodes.length - 1];
            const active = document.activeElement;
            const outside = !dialogRef.current.contains(active);
            if (e.shiftKey && (active === first || active === dialogRef.current || outside)) { e.preventDefault(); last?.focus(); }
            else if (!e.shiftKey && (active === last || outside)) { e.preventDefault(); first?.focus(); }
        };
        window.addEventListener('keydown', onKey);
        return () => {
            window.removeEventListener('keydown', onKey);
            document.body.style.overflow = overflow;
            previous?.focus?.();
        };
    }, []);

    return dialogRef;
}
