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
  LayoutDashboard,
  LayoutGrid,
  LogOut,
  MessageSquare,
  Settings,
  Share2,
  Smartphone,
  Sparkles,
  UserCheck,
  Users,
} from './SolarIcons';
import { supabaseAdmin } from '../lib/supabase';
import logoAdmin from '../assets/logo_admin.png';
import './sidebar.css';

interface SidebarProps {
  isCollapsed: boolean;
  setIsCollapsed: (val: boolean) => void;
  isMobileOpen?: boolean;
  onLogout: () => void;
  userEmail?: string;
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
}

interface NavGroupConfig {
  label: string;
  items: NavItemConfig[];
}

const NAV_GROUPS: NavGroupConfig[] = [
  {
    label: 'Pilotage',
    items: [
      { to: '/dashboard', label: 'Tableau de bord', icon: LayoutDashboard },
      { to: '/recipes', label: 'Recettes', icon: BookText, badgeKey: 'recipes', badgeTone: 'neutral' },
      { to: '/sections', label: 'Sections accueil', icon: LayoutGrid },
      { to: '/contributions', label: 'Suggestions', icon: Sparkles, badgeKey: 'suggestions', badgeTone: 'amber' },
    ],
  },
  {
    label: 'Communauté & App',
    items: [
      { to: '/users', label: 'Utilisateurs', icon: Users, badgeKey: 'users', badgeTone: 'neutral' },
      { to: '/community', label: 'Communauté', icon: Share2 },
      { to: '/feedback', label: 'Avis & Notes', icon: MessageSquare },
      { to: '/bugs', label: 'Rapports Bugs', icon: Bug, badgeKey: 'bugs', badgeTone: 'red' },
      { to: '/beta-testers', label: 'Waitlist Bêta', icon: UserCheck },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/releases', label: 'Releases OTA', icon: Smartphone },
      { to: '/backups', label: 'Sauvegardes', icon: Database },
    ],
  },
];

export function Sidebar({
  isCollapsed,
  setIsCollapsed,
  isMobileOpen,
  onLogout,
  userEmail,
}: SidebarProps) {
  const location = useLocation();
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
          supabaseAdmin
            .from('bug_reports')
            .select('*', { count: 'exact', head: true })
            .in('status', ['Nouveau', 'En cours', 'open', 'in_progress']),
          supabaseAdmin.from('profiles').select('*', { count: 'exact', head: true }),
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
  }, [location.pathname]);

  const rawName = (userEmail || 'Admin').split('@')[0].split('.')[0];
  const displayName = rawName.charAt(0).toUpperCase() + rawName.slice(1);
  const initials = displayName.slice(0, 2).toUpperCase();

  const totalOverview = Math.max(counts.recipes + counts.suggestions + counts.bugs, 1);
  const pctRecipes = Math.max(12, Math.round((counts.recipes / totalOverview) * 100));
  const pctSuggestions = Math.max(8, Math.round((counts.suggestions / totalOverview) * 100));
  const pctBugs = Math.max(6, Math.round((counts.bugs / totalOverview) * 100));

  const renderNavLink = (item: NavItemConfig) => {
    const Icon = item.icon;
    const isCurrent =
      location.pathname === item.to ||
      location.pathname.startsWith(`${item.to}/`);
    const badgeVal = item.badgeKey ? counts[item.badgeKey] : 0;
    const showBadge = Boolean(item.badgeKey && badgeVal > 0);

    return (
      <NavLink
        key={item.to}
        to={item.to}
        className={`sb-link ${isCurrent ? 'is-active' : ''}`}
      >
        {isCurrent && (
          <motion.span
            layoutId="sbActivePill"
            className="sb-active-pill"
            transition={{ type: 'spring', stiffness: 460, damping: 34 }}
          />
        )}

        <span className="sb-link-icon">
          <Icon size={16} />
        </span>
        <span className="sb-link-label">{item.label}</span>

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
  };

  return (
    <aside
      className={`sb-aside ${isCollapsed ? 'is-collapsed' : ''} ${isMobileOpen ? 'mobile-open' : ''}`}
      aria-label="Navigation principale"
    >
      {/* Top Brand + Collapse */}
      <div className="sb-header">
        <Link to="/dashboard" className="sb-brand-link">
          <img src={logoAdmin} alt="AfroCuisto" className="sb-logo-img" />
          {!isCollapsed && (
            <div className="sb-brand-text">
              <span className="sb-brand-name">
                Afro<span>Cuisto</span>
              </span>
              <span className="sb-brand-sub">Studio CMS</span>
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
          {isCollapsed ? <ChevronRight size={13} /> : <ChevronLeft size={14} />}
        </button>
      </div>

      {/* Navigation Groups */}
      <nav className="sb-nav">
        {NAV_GROUPS.map((group) => (
          <div key={group.label} className="sb-group">
            <span className="sb-group-title">{group.label}</span>
            {group.items.map(renderNavLink)}
          </div>
        ))}
      </nav>

      {/* Bottom Mini Summary Card */}
      <div className="sb-mini-summary">
        <div className="sb-mini-top">
          <span>Aperçu studio</span>
          <span>temps réel</span>
        </div>
        <div className="sb-mini-metric">
          <span className="sb-mini-num">{counts.recipes}</span>
          <span className="sb-mini-unit">recettes actives</span>
        </div>
        <div className="sb-mini-bar" aria-hidden="true">
          <span
            className="sb-mini-seg"
            style={{ width: `${pctRecipes}%`, background: '#6b0103' }}
          />
          <span
            className="sb-mini-seg"
            style={{ width: `${pctSuggestions}%`, background: '#ff9f43' }}
          />
          <span
            className="sb-mini-seg"
            style={{ width: `${pctBugs}%`, background: '#10b981' }}
          />
        </div>
        <div className="sb-mini-legend">
          <div className="sb-mini-row">
            <span className="sb-mini-row-left">
              <span className="sb-mini-dot" style={{ background: '#6b0103' }} />
              Recettes
            </span>
            <span className="sb-mini-row-val">{counts.recipes}</span>
          </div>
          <div className="sb-mini-row">
            <span className="sb-mini-row-left">
              <span className="sb-mini-dot" style={{ background: '#ff9f43' }} />
              Suggestions
            </span>
            <span className="sb-mini-row-val">{counts.suggestions}</span>
          </div>
          <div className="sb-mini-row">
            <span className="sb-mini-row-left">
              <span className="sb-mini-dot" style={{ background: '#10b981' }} />
              Bugs ouverts
            </span>
            <span className="sb-mini-row-val">{counts.bugs}</span>
          </div>
        </div>
      </div>

      {/* Settings + Profile Footer */}
      <div className="sb-bottom">
        {renderNavLink({ to: '/settings', label: 'Paramètres IA', icon: Settings })}

        <div className="sb-user-card">
          <div className="sb-avatar" title={userEmail || 'Administrateur'}>
            {initials}
          </div>
          {!isCollapsed && (
            <>
              <div className="sb-user-meta">
                <span className="sb-user-role">{displayName} Admin</span>
                <span className="sb-user-email">
                  {userEmail || 'afrocuisto@gmail.com'}
                </span>
              </div>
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
