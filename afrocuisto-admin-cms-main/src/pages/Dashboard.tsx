import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { supabaseAdmin } from '../lib/supabase';
import {
  ArrowUpRight,
  ChevronRight,
  RefreshCw,
  Search,
} from '../components/SolarIcons';
import {
  AnimatedAreaChart,
  AnimatedCounter,
  AnimatedDualWaveGraphic,
  AnimatedHistogramGraphic,
  AnimatedLayoutGraphic,
  AnimatedRadarGraphic,
  DASHBOARD_EASE,
  SpotlightCard,
} from '../components/dashboard/DashboardPrimitives';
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

interface CategoryShare {
  name: string;
  count: number;
  pct: number;
  color: string;
}

const DIST_COLORS = ['#fb5607', '#ff9f43', '#10b981', '#94a3b8'];

const AVATAR_TONES = [
  { bg: 'rgba(251, 86, 7, 0.13)', color: '#fb5607' },
  { bg: 'rgba(16, 185, 129, 0.13)', color: '#059669' },
  { bg: 'rgba(245, 158, 11, 0.14)', color: '#d97706' },
  { bg: 'rgba(59, 130, 246, 0.13)', color: '#2563eb' },
];

function getInitials(text: string): string {
  const parts = text.trim().split(/\s+/);
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
  return text.slice(0, 2).toUpperCase();
}

export function Dashboard() {
  const [stats, setStats] = useState<DashboardStats>({
    recipes: 0,
    sections: 0,
    users: 0,
    contributions: 0,
    openBugs: 0,
  });
  const [rows, setRows] = useState<StudioRow[]>([]);
  const [categories, setCategories] = useState<CategoryShare[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [filter, setFilter] = useState<TableFilter>('all');
  const [search, setSearch] = useState('');
  const [sparkPoints, setSparkPoints] = useState<number[]>([2, 3, 4, 5, 6, 7, 8]);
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
        supabaseAdmin.from('profiles').select('*', { count: 'exact', head: true }),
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

      const catMap = new Map<string, number>();
      for (const r of recipesList) {
        const key = (r.category || 'Autres').trim() || 'Autres';
        catMap.set(key, (catMap.get(key) || 0) + 1);
      }
      const totalRec = Math.max(recipesList.length, 1);
      const shares = Array.from(catMap.entries())
        .sort((a, b) => b[1] - a[1])
        .slice(0, 4)
        .map(([name, count], idx) => ({
          name,
          count,
          pct: Math.max(8, Math.round((count / totalRec) * 100)),
          color: DIST_COLORS[idx % DIST_COLORS.length],
        }));
      setCategories(shares);

      if (recipesList.length > 0) {
        const chrono = [...recipesList].sort(
          (a, b) => new Date(a.created_at).getTime() - new Date(b.created_at).getTime()
        );
        const buckets = 7;
        const step = Math.max(1, Math.ceil(chrono.length / buckets));
        const pts: number[] = [];
        for (let i = 0; i < buckets; i++) {
          pts.push(Math.min(chrono.length, (i + 1) * step));
        }
        setSparkPoints(pts);
      }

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
          statusColor: isNew ? '#10b981' : '#fb5607',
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
          statusColor: '#f59e0b',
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
          statusColor: '#ef4444',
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
  }, []);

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

  const kpis = [
    {
      label: 'Recettes',
      value: stats.recipes,
      note: 'publiées',
      dot: '#fb5607',
      to: '/recipes',
      graphic: <AnimatedAreaChart points={sparkPoints} color="#fb5607" />,
    },
    {
      label: 'Sections actives',
      value: stats.sections,
      note: 'accueil',
      dot: '#10b981',
      to: '/sections',
      graphic: <AnimatedLayoutGraphic color="#10b981" />,
    },
    {
      label: 'Utilisateurs',
      value: stats.users,
      note: 'inscrits',
      dot: '#f59e0b',
      to: '/users',
      graphic: <AnimatedHistogramGraphic color="#f59e0b" />,
    },
    {
      label: 'Suggestions',
      value: stats.contributions,
      note: 'en attente',
      dot: '#fb5607',
      to: '/contributions',
      graphic: <AnimatedDualWaveGraphic color="#fb5607" />,
    },
    {
      label: 'Bugs ouverts',
      value: stats.openBugs,
      note: stats.openBugs > 0 ? 'à traiter' : 'système sain',
      dot: stats.openBugs > 0 ? '#ef4444' : '#10b981',
      to: '/bugs',
      graphic: <AnimatedRadarGraphic hasAlert={stats.openBugs > 0} />,
    },
  ];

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
      {/* ── 1. Top 5-Card Animated Graphics KPI Strip ─────────────────────── */}
      <div className="dash-kpi-strip">
        {kpis.map((kpi, idx) => (
          <motion.div
            key={kpi.label}
            style={{ height: '100%' }}
            initial={{ opacity: 0, y: 16, scale: 0.97 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            transition={{ duration: 0.45, delay: idx * 0.05, ease: DASHBOARD_EASE }}
          >
            <SpotlightCard
              className="dash-kpi-card"
              accentColor="rgba(120, 113, 108, 0.09)"
              style={{ padding: 0, borderRadius: 18, height: '100%' }}
            >
              <Link
                to={kpi.to}
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  justifyContent: 'space-between',
                  height: '100%',
                  gap: 12,
                  padding: '18px 20px 16px',
                  textDecoration: 'none',
                  color: 'inherit',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 6, whiteSpace: 'nowrap' }}>
                  <span className="dash-kpi-label">{kpi.label}</span>
                  <span className="dash-kpi-note">
                    <span className="dash-dot" style={{ background: kpi.dot }} />
                    {kpi.note}
                  </span>
                </div>

                <div className="dash-kpi-bottom">
                  <span className="dash-kpi-num">
                    <AnimatedCounter value={kpi.value} loading={loading} />
                  </span>
                </div>

                <div style={{ marginTop: 2 }}>{kpi.graphic}</div>
              </Link>
            </SpotlightCard>
          </motion.div>
        ))}
      </div>

      {/* ── 2. Full-Width Catalogue & Activity + Distribution ─────────────── */}
      <div className="dash-left-col">
        <section className="dash-card">
          <div className="dash-card-head">
            <div className="dash-card-title-row">
              <h2 className="dash-card-title">Activité & Catalogue</h2>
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
                        <td style={{ fontWeight: 600 }}>{row.metric}</td>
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
                        <td style={{ fontWeight: 600 }}>{row.detail}</td>
                        <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                          <div style={{ fontWeight: 600 }}>
                            {new Date(row.date).toLocaleDateString('fr-FR', {
                              day: 'numeric',
                              month: 'short',
                            })}
                          </div>
                          <div style={{ fontSize: '10.5px', color: 'var(--text-muted)' }}>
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

        {/* Bottom Segmented Distribution Bar */}
        <section className="dash-dist-card">
          <div className="dash-dist-head">
            <span>Répartition du catalogue</span>
            <span style={{ color: 'var(--text-muted)', fontFamily: 'var(--font-mono)', fontSize: '11px' }}>
              {stats.recipes} recettes
            </span>
          </div>

          <div className="dash-dist-track">
            {categories.map((cat, idx) => (
              <motion.div
                key={cat.name}
                className="dash-dist-seg"
                style={{ width: `${cat.pct}%`, background: cat.color }}
                initial={{ scaleX: 0 }}
                animate={{ scaleX: 1 }}
                transition={{ duration: 0.7, delay: 0.1 + idx * 0.08, ease: DASHBOARD_EASE }}
                title={`${cat.name}: ${cat.count}`}
              />
            ))}
          </div>

          <div className="dash-dist-legend">
            <div className="dash-dist-items">
              {categories.map((cat) => (
                <span key={cat.name} className="dash-dist-item">
                  <span className="dash-dot" style={{ background: cat.color }} />
                  {cat.name} {cat.count}
                </span>
              ))}
            </div>
            <span>Données synchronisées Supabase</span>
          </div>
        </section>
      </div>
    </motion.div>
  );
}
