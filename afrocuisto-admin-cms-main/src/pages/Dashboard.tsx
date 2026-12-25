import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { supabaseAdmin } from '../lib/supabase';
import { exceptAdmins, useMe } from '../lib/adminAccounts';
import {
  ArrowUpRight,
  ChevronRight,
  RefreshCw,
  Search,
} from '../components/SolarIcons';
import { DASHBOARD_EASE } from '../components/dashboard/DashboardPrimitives';
import { KpiBento } from '../components/dashboard/KpiBento';
import './dashboard.css';

interface DashboardStats {
  recipes: number;
  sections: number;
  users: number;
  contributions: number;
  openBugs: number;
}

type TableFilter = 'all' | 'recipe' | 'suggestion' | 'bug';

interface StudioRow {
  id: string;
  kind: Exclude<TableFilter, 'all'>;
  title: string;
  subtitle: string;
  metric: string;
  statusLabel: string;
  statusNote: string;
  statusColor: string;
  detail: string;
  date: string;
  to: string;
  thumb?: string | null;
  initials: string;
  avatarBg: string;
  avatarColor: string;
}

const AVATAR_TONES = [
  { bg: 'var(--fill)', color: 'var(--text-secondary)' },
];

function getInitials(text: string): string {
  const parts = text.trim().split(/\s+/);
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
  return text.slice(0, 2).toUpperCase();
}

export function Dashboard() {
  const { me } = useMe();
  const [stats, setStats] = useState<DashboardStats>({
    recipes: 0,
    sections: 0,
    users: 0,
    contributions: 0,
    openBugs: 0,
  });
  const [rows, setRows] = useState<StudioRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [filter, setFilter] = useState<TableFilter>('all');
  const [search, setSearch] = useState('');
  const [selectedRowKey, setSelectedRowKey] = useState<string>('');

  const fetchData = useCallback(async (isRefresh = false) => {
    if (isRefresh) setRefreshing(true);
    try {
      const [
        recipesCountRes,
        sectionsCountRes,
        usersCountRes,
        suggestionsCountRes,
        bugsCountRes,
        recipesDataRes,
        suggestionsDataRes,
        bugsDataRes,
      ] = await Promise.all([
        supabaseAdmin.from('recipes').select('*', { count: 'exact', head: true }),
        supabaseAdmin.from('home_sections').select('*', { count: 'exact', head: true }).eq('is_active', true),
        supabaseAdmin.from('profiles').select('*', { count: 'exact', head: true }).not('id', 'in', exceptAdmins(me)),
        supabaseAdmin.from('dish_suggestions').select('*', { count: 'exact', head: true }),
        supabaseAdmin
          .from('bug_reports')
          .select('*', { count: 'exact', head: true })
          .in('status', ['Nouveau', 'En cours', 'open', 'in_progress']),
        supabaseAdmin
          .from('recipes')
          .select('id, name, category, region, difficulty, image, created_at, updated_at')
          .order('updated_at', { ascending: false })
          .limit(100),
        supabaseAdmin
          .from('dish_suggestions')
          .select('id, dish_name, region, status, created_at')
          .order('created_at', { ascending: false })
          .limit(6),
        supabaseAdmin
          .from('bug_reports')
          .select('id, title, status, severity, created_at')
          .order('created_at', { ascending: false })
          .limit(6),
      ]);

      setStats({
        recipes: recipesCountRes.count || 0,
        sections: sectionsCountRes.count || 0,
        users: usersCountRes.count || 0,
        contributions: suggestionsCountRes.count || 0,
        openBugs: bugsCountRes.count || 0,
      });

      const recipesList = (recipesDataRes.data || []) as Array<{
        id: string;
        name: string;
        category?: string | null;
        region?: string | null;
        difficulty?: string | null;
        image?: string | null;
        created_at: string;
        updated_at: string;
      }>;

      const recipeRows: StudioRow[] = recipesList.slice(0, 10).map((r, i) => {
        const isNew = Math.abs(new Date(r.updated_at).getTime() - new Date(r.created_at).getTime()) < 2000;
        const tone = AVATAR_TONES[i % AVATAR_TONES.length];
        return {
          id: r.id,
          kind: 'recipe',
          title: r.name,
          subtitle: r.region || 'Cuisine africaine',
          metric: r.difficulty || 'Moyen',
          statusLabel: isNew ? 'Nouvelle recette' : 'Fiche mise à jour',
          statusNote: r.category || 'Catalogue',
          statusColor: isNew ? 'var(--success)' : 'var(--primary)',
          detail: r.category || 'Plat',
          date: r.updated_at,
          to: `/recipes/edit/${r.id}`,
          thumb: r.image,
          initials: getInitials(r.name),
          avatarBg: tone.bg,
          avatarColor: tone.color,
        };
      });

      const sugList = (suggestionsDataRes.data || []) as Array<{
        id: string;
        dish_name: string;
        region?: string | null;
        status?: string | null;
        created_at: string;
      }>;
      const sugRows: StudioRow[] = sugList.map((s, i) => {
        const tone = AVATAR_TONES[(i + 1) % AVATAR_TONES.length];
        return {
          id: s.id,
          kind: 'suggestion',
          title: s.dish_name,
          subtitle: s.region || 'Communauté mobile',
          metric: 'Suggestion',
          statusLabel: 'À examiner',
          statusNote: s.status || 'En attente',
          statusColor: 'var(--warning)',
          detail: 'Idée plat',
          date: s.created_at,
          to: '/contributions',
          initials: getInitials(s.dish_name),
          avatarBg: tone.bg,
          avatarColor: tone.color,
        };
      });

      const bugList = (bugsDataRes.data || []) as Array<{
        id: string;
        title?: string | null;
        status?: string | null;
        severity?: string | null;
        created_at: string;
      }>;
      const bugRows: StudioRow[] = bugList.map((b, i) => {
        const tone = AVATAR_TONES[(i + 2) % AVATAR_TONES.length];
        return {
          id: b.id,
          kind: 'bug',
          title: b.title || 'Signalement mobile',
          subtitle: b.severity ? `Priorité ${b.severity}` : 'Application Android',
          metric: 'Bug',
          statusLabel: b.status || 'Ouvert',
          statusNote: 'Support technique',
          statusColor: 'var(--danger)',
          detail: 'Triage',
          date: b.created_at,
          to: '/bugs',
          initials: 'BG',
          avatarBg: tone.bg,
          avatarColor: tone.color,
        };
      });

      const combined = [...recipeRows, ...sugRows, ...bugRows].sort(
        (a, b) => new Date(b.date).getTime() - new Date(a.date).getTime()
      );

      setRows(combined);
      if (combined.length > 0) {
        setSelectedRowKey((prev) => prev || `${combined[0].kind}-${combined[0].id}`);
      }
    } catch (err) {
      console.error('Error loading dashboard:', err);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [me]);

  useEffect(() => {
    fetchData(false);
  }, [fetchData]);

  const filteredRows = useMemo(() => {
    const q = search.trim().toLowerCase();
    return rows
      .filter((r) => filter === 'all' || r.kind === filter)
      .filter(
        (r) =>
          !q ||
          r.title.toLowerCase().includes(q) ||
          r.subtitle.toLowerCase().includes(q) ||
          r.detail.toLowerCase().includes(q)
      )
      .slice(0, 8);
  }, [rows, filter, search]);

  const selectedRow = useMemo(() => {
    return (
      filteredRows.find((r) => `${r.kind}-${r.id}` === selectedRowKey) ||
      filteredRows[0] ||
      null
    );
  }, [filteredRows, selectedRowKey]);


  const filterTabs: Array<{ id: TableFilter; label: string; count?: number }> = [
    { id: 'all', label: 'Tout', count: rows.length },
    { id: 'recipe', label: 'Recettes', count: stats.recipes },
    { id: 'suggestion', label: 'Suggestions', count: stats.contributions },
    { id: 'bug', label: 'Bugs', count: stats.openBugs },
  ];

  return (
    <motion.div
      className="dash-root"
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.45, ease: DASHBOARD_EASE }}
    >
      <header className="dash-greeting">
        <div>
          <p className="dash-greeting-date">{new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })}</p>
          <h2 className="dash-greeting-title">{new Date().getHours() < 18 ? 'Bonjour' : 'Bonsoir'}, voici Kokot aujourd’hui.</h2>
        </div>
        <p className="dash-greeting-summary">
          {stats.openBugs > 0 ? `${stats.openBugs} bug${stats.openBugs > 1 ? 's' : ''} à traiter` : 'Aucun bug ouvert'}
          {' · '}
          {stats.contributions} suggestion{stats.contributions > 1 ? 's' : ''} reçue{stats.contributions > 1 ? 's' : ''}
        </p>
      </header>

      <KpiBento />

      {/* ── 2. Full-Width Catalogue & Activity + Distribution ─────────────── */}
      <div className="dash-left-col">
        <section className="dash-card">
          <div className="dash-card-head">
            <div className="dash-card-title-row">
              <h2 className="dash-card-title">Activité récente</h2>
              <span className="dash-card-count">{stats.recipes}</span>
            </div>

            <div className="dash-head-actions">
              <button
                type="button"
                className="dash-icon-circle"
                onClick={() => fetchData(true)}
                title="Actualiser"
                aria-label="Actualiser"
              >
                <RefreshCw size={14} className={refreshing ? 'spinning' : ''} />
              </button>
              <Link
                to="/recipes"
                className="dash-icon-circle"
                title="Ouvrir le catalogue complet"
              >
                <ArrowUpRight size={14} />
              </Link>
            </div>
          </div>

          <div className="dash-toolbar">
            <div className="dash-pill-tabs" role="tablist">
              {filterTabs.map((t) => {
                const isActive = filter === t.id;
                return (
                  <button
                    key={t.id}
                    type="button"
                    role="tab"
                    aria-selected={isActive}
                    className={`dash-pill-tab ${isActive ? 'is-active' : ''}`}
                    onClick={() => setFilter(t.id)}
                  >
                    {isActive && (
                      <motion.span
                        layoutId="dashTableTabBg"
                        className="dash-pill-tab-bg"
                        transition={{ type: 'spring', stiffness: 450, damping: 32 }}
                      />
                    )}
                    {t.label}
                    {typeof t.count === 'number' && ` ${t.count}`}
                  </button>
                );
              })}
            </div>

            <div className="dash-search-box">
              <Search size={13} color="var(--text-muted)" />
              <input
                type="text"
                placeholder="Rechercher un plat ou sujet..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
          </div>

          <div className="dash-table-wrap">
            <table className="dash-table">
              <thead>
                <tr>
                  <th>Élément</th>
                  <th>Type</th>
                  <th>Statut & suivi</th>
                  <th>Catégorie</th>
                  <th style={{ textAlign: 'right' }}>Mise à jour</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  [0, 1, 2, 3, 4].map((i) => (
                    <tr key={i}>
                      <td colSpan={5} style={{ padding: '10px 0' }}>
                        <div className="dash-skeleton-row" style={{ height: 38, marginBottom: 0 }} />
                      </td>
                    </tr>
                  ))
                ) : filteredRows.length === 0 ? (
                  <tr>
                    <td colSpan={5} style={{ textAlign: 'center', padding: '28px 12px', color: 'var(--text-muted)' }}>
                      Aucun élément correspondant à ce filtre.
                    </td>
                  </tr>
                ) : (
                  filteredRows.map((row) => {
                    const key = `${row.kind}-${row.id}`;
                    const isSelected = selectedRow && `${selectedRow.kind}-${selectedRow.id}` === key;
                    return (
                      <tr
                        key={key}
                        className={`dash-table-row ${isSelected ? 'is-selected' : ''}`}
                        onClick={() => setSelectedRowKey(key)}
                      >
                        <td>
                          <div className="dash-cell-entity">
                            {row.thumb ? (
                              <img
                                src={row.thumb}
                                alt={row.title}
                                className="dash-avatar-circle"
                              />
                            ) : (
                              <div
                                className="dash-avatar-circle"
                                style={{ background: row.avatarBg, color: row.avatarColor }}
                              >
                                {row.initials}
                              </div>
                            )}
                            <div>
                              <div className="dash-entity-name">{row.title}</div>
                              <div className="dash-entity-sub">{row.subtitle}</div>
                            </div>
                          </div>
                        </td>
                        <td style={{ color: 'var(--text-secondary)' }}>{row.metric}</td>
                        <td>
                          <div className="dash-status-main">
                            <span
                              className="dash-dot"
                              style={{ background: row.statusColor }}
                            />
                            <span>{row.statusLabel}</span>
                          </div>
                          <div className="dash-status-sub">{row.statusNote}</div>
                        </td>
                        <td style={{ color: 'var(--text-secondary)' }}>{row.detail}</td>
                        <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                          <div style={{ fontWeight: 500 }}>
                            {new Date(row.date).toLocaleDateString('fr-FR', {
                              day: 'numeric',
                              month: 'short',
                            })}
                          </div>
                          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
                            {new Date(row.date).toLocaleTimeString('fr-FR', {
                              hour: '2-digit',
                              minute: '2-digit',
                            })}
                          </div>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>

          <AnimatePresence mode="wait">
            {selectedRow && (
              <motion.div
                key={`${selectedRow.kind}-${selectedRow.id}`}
                className="dash-callout-bar"
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -6 }}
                transition={{ duration: 0.24, ease: DASHBOARD_EASE }}
              >
                <div className="dash-callout-left">
                  {selectedRow.thumb ? (
                    <img
                      src={selectedRow.thumb}
                      alt={selectedRow.title}
                      className="dash-avatar-circle"
                    />
                  ) : (
                    <div
                      className="dash-avatar-circle"
                      style={{ background: selectedRow.avatarBg, color: selectedRow.avatarColor }}
                    >
                      {selectedRow.initials}
                    </div>
                  )}
                  <div>
                    <div className="dash-entity-name">
                      {selectedRow.title} · {selectedRow.subtitle}
                    </div>
                    <div className="dash-entity-sub">
                      {selectedRow.statusLabel} — {selectedRow.detail}
                    </div>
                  </div>
                </div>

                <Link to={selectedRow.to} className="dash-callout-btn">
                  Ouvrir la fiche
                  <ChevronRight size={14} />
                </Link>
              </motion.div>
            )}
          </AnimatePresence>

          <div className="dash-table-footer">
            <span>
              Affichage de {filteredRows.length} sur {rows.length} événements récents
            </span>
            <Link to="/recipes">Voir tout le catalogue ›</Link>
          </div>
        </section>

      </div>
    </motion.div>
  );
}
