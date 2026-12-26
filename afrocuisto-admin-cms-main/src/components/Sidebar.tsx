import React, { useEffect, useState } from 'react';
import { Link, NavLink, useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  Bell,
  BookText,
  Bug,
  ChevronLeft,
  ChevronRight,
  Database,
  Eye,
  Globe,
  LayoutDashboard,
  Layers,
  LayoutGrid,
  LogOut,
  MessageSquare,
  Settings,
  Share2,
  ShieldCheck,
  Smartphone,
  Sparkles,
  UserCheck,
  TrendingUp,
  Users,
  Zap,
} from './SolarIcons';
import { SITE_PAGES } from '../lib/sitePages';
import { supabaseAdmin } from '../lib/supabase';
import { canOpen, exceptAdmins, roleLabel, useMe } from '../lib/adminAccounts';
import logoAdmin from '../assets/logo_mark_white.svg';
import './sidebar.css';

interface SidebarProps {
  isCollapsed: boolean;
  setIsCollapsed: (val: boolean) => void;
  isMobileOpen?: boolean;
  onLogout: () => void;
}

interface SidebarCounts {
  recipes: number;
  suggestions: number;
  bugs: number;
  users: number;
}

interface NavItemConfig {
  to: string;
  label: string;
  icon: React.FC<{ size?: number | string }>;
  badgeKey?: keyof SidebarCounts;
  badgeTone?: 'neutral' | 'amber' | 'red';
  /** Sous-menu, déplié quand une de ses pages est ouverte. */
  children?: NavItemConfig[];
}

interface NavGroupConfig {
  label: string;
  items: NavItemConfig[];
}

const SITE_ICONS = [LayoutDashboard, Eye, Zap, TrendingUp];

const NAV_GROUPS: NavGroupConfig[] = [
  {
    label: 'Pilotage',
    items: [
      { to: '/dashboard', label: 'Tableau de bord', icon: LayoutDashboard },
      { to: '/recipes', label: 'Recettes', icon: BookText, badgeKey: 'recipes', badgeTone: 'neutral' },
      { to: '/sections', label: 'Sections d’accueil', icon: LayoutGrid },
      { to: '/app-pages', label: 'Pages de l’app', icon: Layers },
      { to: '/contributions', label: 'Suggestions', icon: Sparkles, badgeKey: 'suggestions', badgeTone: 'amber' },
    ],
  },
  {
    label: 'Audience',
    items: [
      { to: '/site', label: 'Site web', icon: Globe, children: SITE_PAGES.map((page, index) => ({ ...page, icon: SITE_ICONS[index] })) },
      { to: '/waitlist', label: 'Inscrits Play Store', icon: UserCheck },
    ],
  },
  {
    label: 'Communauté et app',
    items: [
      { to: '/users', label: 'Utilisateurs de l’app', icon: Users, badgeKey: 'users', badgeTone: 'neutral' },
      { to: '/community', label: 'Communauté', icon: Share2 },
      { to: '/feedback', label: 'Avis', icon: MessageSquare },
      { to: '/bugs', label: 'Bugs', icon: Bug, badgeKey: 'bugs', badgeTone: 'red' },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/releases', label: 'Mises à jour', icon: Smartphone },
      { to: '/backups', label: 'Sauvegardes', icon: Database },
    ],
  },
];

/** Toujours visibles, sous la partie qui défile. */
const FOOTER_LINKS: NavItemConfig[] = [
  { to: '/admin-users', label: 'Utilisateurs admin', icon: ShieldCheck },
  { to: '/settings', label: 'Réglages', icon: Settings },
];

export function Sidebar({
  isCollapsed,
  setIsCollapsed,
  isMobileOpen,
  onLogout,
}: SidebarProps) {
  const location = useLocation();
  const { me } = useMe();
  const isEditor = me.role === 'editor';
  const [counts, setCounts] = useState<SidebarCounts>({
    recipes: 0,
    suggestions: 0,
    bugs: 0,
    users: 0,
  });

  useEffect(() => {
    let cancelled = false;
    async function loadBadges() {
      try {
        const [recipesRes, suggestionsRes, bugsRes, usersRes] = await Promise.all([
          supabaseAdmin.from('recipes').select('*', { count: 'exact', head: true }),
          supabaseAdmin.from('dish_suggestions').select('*', { count: 'exact', head: true }),
          isEditor ? { count: 0 } : supabaseAdmin
            .from('bug_reports')
            .select('*', { count: 'exact', head: true })
            .in('status', ['Nouveau', 'En cours', 'open', 'in_progress']),
          isEditor ? { count: 0 } : supabaseAdmin
            .from('profiles')
            .select('*', { count: 'exact', head: true })
            .not('id', 'in', exceptAdmins(me)),
        ]);

        if (!cancelled) {
          setCounts({
            recipes: recipesRes.count ?? 0,
            suggestions: suggestionsRes.count ?? 0,
            bugs: bugsRes.count ?? 0,
            users: usersRes.count ?? 0,
          });
        }
      } catch {
        // Silent fallback
      }
    }
    loadBadges();
    return () => {
      cancelled = true;
    };
  }, [location.pathname, me, isEditor]);

  const displayName = me.name || me.email.split('@')[0];
  const initials = displayName.slice(0, 2).toUpperCase();

  const renderNavLink = (item: NavItemConfig, isChild = false): React.ReactNode => {
    const Icon = item.icon;
    const isInside = location.pathname === item.to || location.pathname.startsWith(`${item.to}/`);
    // Quand le sous-menu est ouvert, c’est la page affichée qui est marquée, pas son titre.
    const isCurrent = !item.children && (isChild ? location.pathname.replace(/\/$/, '') === item.to : isInside);
    const badgeVal = item.badgeKey ? counts[item.badgeKey] : 0;
    const showBadge = Boolean(item.badgeKey && badgeVal > 0);

    const link = (
      <NavLink
        key={item.to}
        to={item.to}
        end={isChild}
        className={`sb-link ${isCurrent ? 'is-active' : ''}`}
      >
        {isCurrent && (
          <motion.span
            layoutId="sbActivePill"
            className="sb-active-pill"
            transition={{ type: 'spring', stiffness: 520, damping: 40 }}
          />
        )}

        <span className="sb-link-icon">
          <Icon size={17} />
        </span>
        <span className="sb-link-label">{item.label}</span>
        {item.children && <span className={`sb-chevron ${isInside ? 'is-open' : ''}`}><ChevronRight size={14} /></span>}

        {showBadge && (
          <span
            className={`sb-pill-badge ${
              item.badgeTone === 'red'
                ? 'is-red'
                : item.badgeTone === 'amber'
                  ? 'is-amber'
                  : ''
            }`}
          >
            {badgeVal}
          </span>
        )}

        <span className="sb-tooltip">
          {item.label}
          {showBadge ? ` · ${badgeVal}` : ''}
        </span>
      </NavLink>
    );
    if (!item.children) return link;
    return (
      <React.Fragment key={item.to}>
        {link}
        {isInside && <div className="sb-submenu">{item.children.map((child) => renderNavLink(child, true))}</div>}
      </React.Fragment>
    );
  };

  return (
    <aside
      className={`sb-aside ${isCollapsed ? 'is-collapsed' : ''} ${isMobileOpen ? 'mobile-open' : ''}`}
      aria-label="Navigation principale"
    >
      {/* Top Brand + Collapse */}
      <div className="sb-header">
        <Link to="/dashboard" className="sb-brand-link">
          <img src={logoAdmin} alt="Kokot" className="sb-logo-img" />
          {!isCollapsed && (
            <div className="sb-brand-text">
              <span className="sb-brand-name">Kokot</span>
              <span className="sb-brand-sub">Studio</span>
            </div>
          )}
        </Link>

        <button
          type="button"
          className="sb-collapse-btn"
          onClick={() => setIsCollapsed(!isCollapsed)}
          title={isCollapsed ? 'Déplier la barre latérale' : 'Réduire la barre latérale'}
          aria-label={isCollapsed ? 'Déplier la barre latérale' : 'Réduire la barre latérale'}
        >
          {isCollapsed ? <ChevronRight size={13} /> : <ChevronLeft size={15} />}
        </button>
      </div>

      {/* Navigation Groups */}
      <nav className="sb-nav">
        {NAV_GROUPS.map((group) => ({ ...group, items: group.items.filter((item) => canOpen(me.role, item.to)) }))
          .filter((group) => group.items.length > 0)
          .map((group) => (
          <div key={group.label} className="sb-group">
            <span className="sb-group-title">{group.label}</span>
            {group.items.map((item) => renderNavLink(item))}
          </div>
        ))}
      </nav>

      {/* What needs attention */}
      {!isCollapsed && (
        <div className="sb-todo" aria-label="À traiter">
          <span className="sb-todo-title">À traiter</span>
          <div className="sb-todo-grid">
            {!isEditor && (
              <Link to="/bugs" className={`sb-todo-tile ${counts.bugs > 0 ? 'is-alert' : ''}`}>
                <strong>{counts.bugs}</strong>
                <span>bug{counts.bugs > 1 ? 's' : ''}</span>
              </Link>
            )}
            <Link to="/contributions" className="sb-todo-tile">
              <strong>{counts.suggestions}</strong>
              <span>suggestion{counts.suggestions > 1 ? 's' : ''}</span>
            </Link>
          </div>
        </div>
      )}

      {/* Settings + Profile Footer */}
      <div className="sb-bottom">
        {FOOTER_LINKS.filter((item) => canOpen(me.role, item.to)).map((item) => renderNavLink(item))}

        <div className="sb-user-card">
          <Link to="/account" className="sb-avatar" title="Mon compte" aria-label="Mon compte">
            {initials}
          </Link>
          {!isCollapsed && (
            <>
              <Link to="/account" className="sb-user-meta">
                <span className="sb-user-role">{displayName}</span>
                <span className="sb-user-email">{roleLabel(me.role)}</span>
              </Link>
              <button
                type="button"
                onClick={onLogout}
                className="sb-logout-icon-btn"
                title="Déconnexion"
                aria-label="Déconnexion"
              >
                <LogOut size={15} />
              </button>
            </>
          )}
        </div>
      </div>
    </aside>
  );
}
