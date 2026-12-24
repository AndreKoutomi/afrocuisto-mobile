import { useEffect, useId, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Check, ChevronDown, Search } from './SolarIcons';

export interface AdminSelectOption {
    value: string;
    label: string;
}

interface AdminSelectProps {
    ariaLabel: string;
    value: string;
    options: AdminSelectOption[];
    onChange: (value: string) => void;
    style?: React.CSSProperties;
    triggerStyle?: React.CSSProperties;
}

/** Au-delà, la liste s’ouvre avec un champ de recherche. */
const SEARCH_FROM = 10;
const plain = (text: string) => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

export function AdminSelect({ ariaLabel, value, options, onChange, style, triggerStyle }: AdminSelectProps) {
    const generatedId = useId();
    const [isOpen, setIsOpen] = useState(false);
    const [activeIndex, setActiveIndex] = useState(() => Math.max(0, options.findIndex(option => option.value === value)));
    const [query, setQuery] = useState('');
    const searchable = options.length > SEARCH_FROM;
    const shown = query ? options.filter(option => plain(option.label).includes(plain(query.trim()))) : options;
    const [menuPosition, setMenuPosition] = useState<React.CSSProperties | null>(null);
    const rootRef = useRef<HTMLDivElement>(null);
    const triggerRef = useRef<HTMLButtonElement>(null);
    const menuRef = useRef<HTMLDivElement>(null);
    const searchRef = useRef<HTMLInputElement>(null);
    const selectedOption = options.find(option => option.value === value) || options[0] || { value: '', label: 'Sélectionner...' };

    useEffect(() => {
        const handleOutsideClick = (event: MouseEvent) => {
            const target = event.target as Node;
            if (!rootRef.current?.contains(target) && !menuRef.current?.contains(target)) setIsOpen(false);
        };
        document.addEventListener('mousedown', handleOutsideClick);
        return () => document.removeEventListener('mousedown', handleOutsideClick);
    }, []);

    useEffect(() => {
        if (!isOpen) {
            setMenuPosition(null);
            return;
        }

        const updateMenuPosition = () => {
            const rect = triggerRef.current?.getBoundingClientRect();
            if (!rect) return;

            const menuHeight = Math.min(300, options.length * 38 + 14 + (searchable ? 46 : 0));
            const spaceBelow = window.innerHeight - rect.bottom;
            const openAbove = spaceBelow < menuHeight + 12 && rect.top > spaceBelow;
            setMenuPosition({
                position: 'fixed',
                ...(openAbove ? { bottom: window.innerHeight - rect.top + 6 } : { top: rect.bottom + 6 }),
                left: Math.max(8, Math.min(rect.left, window.innerWidth - Math.max(rect.width, 180) - 8)),
                width: Math.max(rect.width, 180),
                maxHeight: Math.min(300, (openAbove ? rect.top : spaceBelow) - 14),
                zIndex: 1200,
            });
        };

        updateMenuPosition();
        window.addEventListener('resize', updateMenuPosition);
        window.addEventListener('scroll', updateMenuPosition, true);
        return () => {
            window.removeEventListener('resize', updateMenuPosition);
            window.removeEventListener('scroll', updateMenuPosition, true);
        };
    }, [isOpen, options.length, searchable]);

    const ready = isOpen && !!menuPosition;
    useEffect(() => {
        if (ready) searchRef.current?.focus({ preventScroll: true });
    }, [ready]);

    // L’option active reste visible, à l’ouverture comme au clavier.
    useEffect(() => {
        if (ready) menuRef.current?.querySelector('.admin-select-option.is-active')?.scrollIntoView({ block: 'nearest' });
    }, [ready, activeIndex, query]);

    const open = () => {
        setQuery('');
        setActiveIndex(Math.max(0, options.findIndex(option => option.value === value)));
        setIsOpen(true);
    };

    const close = () => {
        setIsOpen(false);
        if (searchable) triggerRef.current?.focus();
    };

    const chooseOption = (index: number) => {
        if (!shown[index]) return;
        onChange(shown[index].value);
        close();
    };

    const handleKeyDown = (event: React.KeyboardEvent<HTMLElement>) => {
        const typing = event.target === searchRef.current;
        if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
            event.preventDefault();
            if (!isOpen) {
                open();
                return;
            }
            const direction = event.key === 'ArrowDown' ? 1 : -1;
            if (shown.length) setActiveIndex(index => (index + direction + shown.length) % shown.length);
        } else if (event.key === 'Home' && isOpen && !typing) {
            event.preventDefault();
            setActiveIndex(0);
        } else if (event.key === 'End' && isOpen && !typing) {
            event.preventDefault();
            setActiveIndex(shown.length - 1);
        } else if ((event.key === 'Enter' || (event.key === ' ' && !typing)) && isOpen) {
            event.preventDefault();
            chooseOption(activeIndex);
        } else if (event.key === 'Escape' && isOpen) {
            event.preventDefault();
            close();
        } else if (event.key === 'Tab' && isOpen) {
            close();
        }
    };

    return (
        <div ref={rootRef} className={`admin-select${isOpen ? ' is-open' : ''}`} style={style}>
            <button
                ref={triggerRef}
                type="button"
                className="admin-select-trigger"
                style={triggerStyle}
                role="combobox"
                aria-label={ariaLabel}
                aria-haspopup="listbox"
                aria-expanded={isOpen}
                aria-controls={`${generatedId}-options`}
                aria-activedescendant={isOpen ? `${generatedId}-option-${activeIndex}` : undefined}
                onClick={() => {
                    if (isOpen) close(); else open();
                }}
                onKeyDown={handleKeyDown}
            >
                <span className={!value ? 'admin-select-placeholder' : undefined}>{selectedOption.label}</span>
                <ChevronDown size={16} className="admin-select-chevron" aria-hidden="true" />
            </button>
            {isOpen && menuPosition && createPortal(
                <div ref={menuRef} id={`${generatedId}-options`} className="admin-select-menu" style={menuPosition} role="listbox" aria-label={ariaLabel}>
                    {searchable && (
                        <label className="admin-select-search">
                            <Search size={15} />
                            <input
                                ref={searchRef}
                                type="text"
                                value={query}
                                placeholder="Rechercher"
                                aria-label="Rechercher dans la liste"
                                aria-controls={`${generatedId}-options`}
                                aria-activedescendant={shown.length ? `${generatedId}-option-${activeIndex}` : undefined}
                                onChange={event => { setQuery(event.target.value); setActiveIndex(0); }}
                                onKeyDown={handleKeyDown}
                            />
                        </label>
                    )}
                    {!shown.length && <p className="admin-select-none">Aucun résultat</p>}
                    {shown.map((option, index) => (
                        <button
                            key={option.value || 'empty-option'}
                            id={`${generatedId}-option-${index}`}
                            type="button"
                            tabIndex={-1}
                            role="option"
                            aria-selected={value === option.value}
                            className={`admin-select-option${activeIndex === index ? ' is-active' : ''}${value === option.value ? ' is-selected' : ''}`}
                            onMouseEnter={() => setActiveIndex(index)}
                            onMouseDown={event => event.preventDefault()}
                            onClick={() => chooseOption(index)}
                        >
                            <span>{option.label}</span>
                            {value === option.value && <Check size={16} />}
                        </button>
                    ))}
                </div>,
                document.body,
            )}
        </div>
    );
}
