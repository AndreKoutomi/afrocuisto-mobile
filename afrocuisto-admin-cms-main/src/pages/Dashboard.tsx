import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AnimatePresence,
  motion,
  useMotionTemplate,
  useMotionValue,
  useSpring,
} from 'framer-motion';
import { supabaseAdmin } from '../lib/supabase';
import {
  Activity,
  ArrowUpRight,
  Bell,
  BookText,
  Bug,
  CheckCircle2,
  ChefHat,
  Edit,
  Flame,
  History,
  LayoutGrid,
  MessageSquare,
  PlusCircle,
  RefreshCw,
  Smartphone,
  Sparkles,
  TrendingUp,
  Users,
} from '../components/SolarIcons';
import {
  AnimatedCounter,
  AreaSparkline,
  DASHBOARD_EASE,
  RadialGauge,
  SpotlightCard,
  staggerContainer,
} from '../components/dashboard/DashboardPrimitives';
import './dashboard.css';

interface DashboardStats {
  recipes: number;
  sections: number;
  users: number;
  contributions: number;
  openBugs: number;
  releases: number;
}

interface FeaturedDish {
  id: string;
  name: string;
  image_url: string | null;
}

interface CategoryStat {
  name: string;
  count: number;
  percentage: number;
  color: string;
}

type ActivityCategory = 'all' | 'recipe' | 'suggestion' | 'bug';

interface ActivityItem {
  id: string;
  category: Exclude<ActivityCategory, 'all'>;
  title: string;
  desc: string;
  date: string;
  to: string;
  color: string;
  bg: string;
  thumb?: string | null;
  kind: 'recipe_new' | 'recipe_update' | 'suggestion' | 'bug';
}

const CATEGORY_PALETTE = [
  'linear-gradient(90deg, #fb5607 0%, #ff8c38 100%)',
  'linear-gradient(90deg, #7c3aed 0%, #a78bfa 100%)',
  'linear-gradient(90deg, #10b981 0%, #34d399 100%)',
  'linear-gradient(90deg, #f59e0b 0%, #fbbf24 100%)',
  'linear-gradient(90deg, #3b82f6 0%, #60a5fa 100%)',
];

function formatRelativeTime(isoDate: string): string {
  const diffMs = Date.now() - new Date(isoDate).getTime();
  const minutes = Math.max(0, Math.floor(diffMs / 60000));
  if (minutes < 1) return 'À l’instant';
  if (minutes < 60) return `Il y a ${minutes} min`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `Il y a ${hours} h`;
  const days = Math.floor(hours / 24);
  if (days === 1) return 'Hier';
  if (days < 7) return `Il y a ${days} j`;
  return new Date(isoDate).toLocaleDateString('fr-FR', {
    day: 'numeric',
    month: 'short',
  });
}

function getGreeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Bonjour';
  if (hour < 18) return 'Bon après-midi';
  return 'Bonsoir';
}

export function Dashboard() {
  const [stats, setStats] = useState<DashboardStats>({
    recipes: 0,
    sections: 0,
    users: 0,
    contributions: 0,
    openBugs: 0,
    releases: 0,
  });
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [activities, setActivities] = useState<ActivityItem[]>([]);
  const [filter, setFilter] = useState<ActivityCategory>('all');
  const [featuredDishes, setFeaturedDishes] = useState<FeaturedDish[]>([]);
  const [categories, setCategories] = useState<CategoryStat[]>([]);
  const [sparkPoints, setSparkPoints] = useState<number[]>([2, 4, 3, 6, 5, 8, 9]);
  const [latestRelease, setLatestRelease] = useState<string>('v1.1.0');
  const [latestSuggestionName, setLatestSuggestionName] = useState<string | null>(null);

  // Hero interactive cursor aura
  const heroRef = useRef<HTMLDivElement>(null);
  const heroX = useMotionValue(-400);
  const heroY = useMotionValue(-400);
  const smoothHeroX = useSpring(heroX, { stiffness: 180, damping: 28 });
  const smoothHeroY = useSpring(heroY, { stiffness: 180, damping: 28 });
  const heroGlow = useMotionTemplate`radial-gradient(420px circle at ${smoothHeroX}px ${smoothHeroY}px, rgba(251, 86, 7, 0.24), transparent 70%)`;

  const fetchData = useCallback(async (isManualRefresh = false) => {
    if (isManualRefresh) setRefreshing(true);
    try {
      const [
        recipesRes,
        sectionsRes,
        usersRes,
        suggestionsRes,
        bugsRes,
        releasesRes,
        allRecipesMetaRes,
        latestSuggestionsRes,
        latestBugsRes,
        latestReleaseRes,
      ] = await Promise.all([
        supabaseAdmin.from('recipes').select('*', { count: 'exact', head: true }),
        supabaseAdmin.from('home_sections').select('*', { count: 'exact', head: true }).eq('is_active', true),
        supabaseAdmin.from('profiles').select('*', { count: 'exact', head: true }),
        supabaseAdmin.from('dish_suggestions').select('*', { count: 'exact', head: true }),
        supabaseAdmin
          .from('bug_reports')
          .select('*', { count: 'exact', head: true })
          .in('status', ['Nouveau', 'En cours', 'open', 'in_progress']),
        supabaseAdmin.from('app_releases').select('*', { count: 'exact', head: true }),
        supabaseAdmin
          .from('recipes')
          .select('id, name, category, image_url, created_at, updated_at')
          .order('updated_at', { ascending: false })
          .limit(120),
        supabaseAdmin
          .from('dish_suggestions')
          .select('id, dish_name, created_at')
          .order('created_at', { ascending: false })
          .limit(6),
        supabaseAdmin
          .from('bug_reports')
          .select('id, title, status, created_at')
          .order('created_at', { ascending: false })
          .limit(4),
        supabaseAdmin
          .from('app_releases')
          .select('version_name, channel')
          .order('created_at', { ascending: false })
          .limit(1),
      ]);

      const totalRecipes = recipesRes.count || 0;

      setStats({
        recipes: totalRecipes,
        sections: sectionsRes.count || 0,
        users: usersRes.count || 0,
        contributions: suggestionsRes.count || 0,
        openBugs: bugsRes.count || 0,
        releases: releasesRes.count || 0,
      });

      const releaseRow = latestReleaseRes.data?.[0] as { version_name?: string; channel?: string } | undefined;
      if (releaseRow?.version_name) {
        setLatestRelease(
          releaseRow.version_name.startsWith('v') ? releaseRow.version_name : `v${releaseRow.version_name}`
        );
      }

      const recipesData = (allRecipesMetaRes.data || []) as Array<{
        id: string;
        name: string;
        category?: string | null;
        image_url?: string | null;
        created_at: string;
        updated_at: string;
      }>;

      setFeaturedDishes(
        recipesData
          .filter((r) => Boolean(r.image_url))
          .slice(0, 4)
          .map((r) => ({ id: r.id, name: r.name, image_url: r.image_url || null }))
      );

      // Compute top 5 categories
      const catCounts = new Map<string, number>();
      for (const r of recipesData) {
        const key = (r.category || 'Autres').trim() || 'Autres';
        catCounts.set(key, (catCounts.get(key) || 0) + 1);
      }
      const denom = Math.max(recipesData.length, 1);
      const sortedCats: CategoryStat[] = Array.from(catCounts.entries())
        .sort((a, b) => b[1] - a[1])
        .slice(0, 5)
        .map(([name, count], idx) => ({
          name,
          count,
          percentage: Math.round((count / denom) * 100),
          color: CATEGORY_PALETTE[idx % CATEGORY_PALETTE.length],
        }));
      setCategories(sortedCats);

      // Build 7-bucket cumulative curve from recent recipes
      if (recipesData.length > 0) {
        const sortedChrono = [...recipesData].sort(
          (a, b) => new Date(a.created_at).getTime() - new Date(b.created_at).getTime()
        );
        const buckets = 7;
        const step = Math.max(1, Math.floor(sortedChrono.length / buckets));
        const curve: number[] = [];
        for (let i = 0; i < buckets; i++) {
          const sliceEnd = i === buckets - 1 ? sortedChrono.length : Math.min(sortedChrono.length, (i + 1) * step);
          curve.push(sliceEnd);
        }
        setSparkPoints(curve);
      }

      const recipeActivities: ActivityItem[] = recipesData.slice(0, 6).map((r) => {
        const isNew = Math.abs(new Date(r.updated_at).getTime() - new Date(r.created_at).getTime()) < 2000;
        return {
          id: r.id,
          category: 'recipe',
          kind: isNew ? 'recipe_new' : 'recipe_update',
          title: r.name,
          desc: isNew ? 'Nouvelle recette publiée' : 'Fiche recette mise à jour',
          date: r.updated_at,
          to: `/recipes/edit/${r.id}`,
          color: isNew ? '#10b981' : '#3b82f6',
          bg: isNew ? 'rgba(16, 185, 129, 0.12)' : 'rgba(59, 130, 246, 0.12)',
          thumb: r.image_url,
        };
      });

      const suggestionsData = (latestSuggestionsRes.data || []) as Array<{
        id: string;
        dish_name: string;
        created_at: string;
      }>;
      setLatestSuggestionName(suggestionsData[0]?.dish_name || null);

      const suggestionActivities: ActivityItem[] = suggestionsData.map((s) => ({
        id: s.id,
        category: 'suggestion',
        kind: 'suggestion',
        title: s.dish_name,
        desc: 'Suggestion proposée par la communauté',
        date: s.created_at,
        to: '/contributions',
        color: '#fb5607',
        bg: 'rgba(251, 86, 7, 0.12)',
      }));

      const bugsData = (latestBugsRes.data || []) as Array<{
        id: string;
        title?: string | null;
        status?: string | null;
        created_at: string;
      }>;
      const bugActivities: ActivityItem[] = bugsData.map((b) => ({
        id: b.id,
        category: 'bug',
        kind: 'bug',
        title: b.title || 'Signalement utilisateur',
        desc: `Rapport de bug • ${b.status || 'Ouvert'}`,
        date: b.created_at,
        to: '/bugs',
        color: '#ef4444',
        bg: 'rgba(239, 68, 68, 0.12)',
      }));

      const merged = [...recipeActivities, ...suggestionActivities, ...bugActivities]
        .sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime())
        .slice(0, 12);

      setActivities(merged);
    } catch (err) {
      console.error('Error fetching dashboard data:', err);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchData(false);
  }, [fetchData]);

  const healthScore = useMemo(() => {
    if (loading) return 96;
    let score = 100;
    score -= Math.min(30, stats.openBugs * 6);
    if (stats.sections === 0) score -= 10;
    if (stats.recipes === 0) score -= 15;
    return Math.max(55, Math.min(100, score));
  }, [loading, stats.openBugs, stats.sections, stats.recipes]);

  const filteredActivities = useMemo(() => {
    if (filter === 'all') return activities.slice(0, 7);
    return activities.filter((a) => a.category === filter).slice(0, 7);
  }, [activities, filter]);

  const quickActions = [
    {
      label: 'Nouvelle Recette',
      desc: 'Créer ou générer avec Gemini IA',
      to: '/recipes/create',
      icon: BookText,
      color: '#fb5607',
      bg: 'rgba(251, 86, 7, 0.12)',
    },
    {
      label: 'Nouvelle Section',
      desc: 'Composer la vitrine mobile',
      to: '/sections/create',
      icon: LayoutGrid,
      color: '#7c3aed',
      bg: 'rgba(124, 58, 237, 0.12)',
    },
    {
      label: 'Release OTA',
      desc: 'Déployer une mise à jour APK',
      to: '/releases',
      icon: Smartphone,
      color: '#3b82f6',
      bg: 'rgba(59, 130, 246, 0.12)',
    },
    {
      label: 'Notification App',
      desc: 'Alerter toute la communauté',
      to: '/notifications',
      icon: Bell,
      color: '#10b981',
      bg: 'rgba(16, 185, 129, 0.12)',
    },
  ];

  const filterTabs: Array<{ id: ActivityCategory; label: string }> = [
    { id: 'all', label: 'Tout' },
    { id: 'recipe', label: 'Recettes' },
    { id: 'suggestion', label: 'Suggestions' },
    { id: 'bug', label: 'Bugs' },
  ];

  const todayLabel = new Date().toLocaleDateString('fr-FR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });

  const renderActivityIcon = (kind: ActivityItem['kind']) => {
    if (kind === 'recipe_new') return <PlusCircle size={17} />;
    if (kind === 'recipe_update') return <Edit size={17} />;
    if (kind === 'bug') return <Bug size={17} />;
    return <MessageSquare size={17} />;
  };

  return (
    <motion.div
      className="dash-root"
      variants={staggerContainer}
      initial="hidden"
      animate="show"
    >
      {/* ── 1. Hero Command Banner ─────────────────────────────────────────── */}
      <motion.section
        ref={heroRef}
        className="dash-hero"
        initial={{ opacity: 0, y: 18 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: DASHBOARD_EASE }}
        onMouseMove={(e) => {
          const rect = heroRef.current?.getBoundingClientRect();
          if (!rect) return;
          heroX.set(e.clientX - rect.left);
          heroY.set(e.clientY - rect.top);
        }}
        onMouseLeave={() => {
          heroX.set(-400);
          heroY.set(-400);
        }}
      >
        <div className="dash-hero-grid-bg" aria-hidden="true" />
        <motion.div
          className="dash-hero-mouse-glow"
          aria-hidden="true"
          style={{ background: heroGlow }}
        />

        <div className="dash-hero-content">
          <div className="dash-hero-left">
            <div className="dash-hero-pills">
              <span className="dash-live-pill">
                <span className="dash-live-dot" />
                Studio Live
              </span>
              <span className="dash-version-pill">
                <Smartphone size={12} />
                OTA {latestRelease}
              </span>
              <span className="dash-version-pill" style={{ textTransform: 'capitalize' }}>
                {todayLabel}
              </span>
            </div>

            <h2 className="dash-hero-title">
              {getGreeting()}, pilotez <span>AfroCuisto</span> en temps réel.
            </h2>
            <p className="dash-hero-subtitle">
              Vue consolidée de votre catalogue culinaire, de l’engagement communauté et de la santé de l’application mobile.
            </p>
          </div>

          <div className="dash-hero-right">
            <div className="dash-hero-gauge-card">
              <RadialGauge percentage={healthScore} size={78} strokeWidth={6} label="Santé" />
              <div className="dash-hero-gauge-meta">
                <span className="dash-hero-gauge-title">Indice Plateforme</span>
                <span className="dash-hero-gauge-sub">
                  {stats.openBugs === 0
                    ? 'Aucun incident critique'
                    : `${stats.openBugs} bug${stats.openBugs > 1 ? 's' : ''} à traiter`}
                </span>
              </div>
            </div>

            <div className="dash-hero-actions">
              <Link to="/recipes/create" className="dash-hero-cta">
                <Sparkles size={16} />
                Nouvelle Recette
              </Link>
              <motion.button
                type="button"
                className="dash-hero-refresh"
                onClick={() => fetchData(true)}
                aria-label="Actualiser les données"
                title="Actualiser"
                animate={{ rotate: refreshing ? 360 : 0 }}
                transition={{
                  duration: 0.75,
                  repeat: refreshing ? Infinity : 0,
                  ease: 'linear',
                }}
              >
                <RefreshCw size={17} />
              </motion.button>
            </div>
          </div>
        </div>
      </motion.section>

      {/* ── 2. Signature Asymmetric Bento KPI Grid ─────────────────────────── */}
      <div className="dash-bento-grid">
        {/* Flagship Card — Recettes publiées (5 cols) */}
        <SpotlightCard
          className="dash-col-5 dash-flagship-card"
          accentColor="rgba(251, 86, 7, 0.18)"
        >
          <Link to="/recipes" className="dash-card-link">
            <div className="dash-card-top">
              <div className="dash-card-eyebrow">
                <div
                  className="dash-icon-badge"
                  style={{ background: 'rgba(251, 86, 7, 0.14)', color: '#fb5607' }}
                >
                  <ChefHat size={20} />
                </div>
                <div>
                  <div className="dash-card-label">Recettes publiées</div>
                  <div className="dash-card-sub">Catalogue culinaire actif</div>
                </div>
              </div>
              <span className="dash-corner-arrow">
                <ArrowUpRight size={15} />
              </span>
            </div>

            <div className="dash-metric-row">
              <div>
                <AnimatedCounter value={stats.recipes} loading={loading} />
                <div style={{ marginTop: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
                  <span className="dash-status-chip healthy">
                    <TrendingUp size={12} />
                    Catalogue vivant
                  </span>
                </div>
              </div>

              {featuredDishes.length > 0 && (
                <div className="dash-thumb-stack" title="Dernières recettes illustrées">
                  {featuredDishes.map((dish) => (
                    <img
                      key={dish.id}
                      src={dish.image_url || ''}
                      alt={dish.name}
                      className="dash-thumb-item"
                      loading="lazy"
                    />
                  ))}
                </div>
              )}
            </div>

            <AreaSparkline points={sparkPoints} color="#fb5607" height={48} id="recipes" />
          </Link>
        </SpotlightCard>

        {/* Utilisateurs inscrits (4 cols) */}
        <SpotlightCard className="dash-col-4" accentColor="rgba(16, 185, 129, 0.16)">
          <Link to="/users" className="dash-card-link">
            <div className="dash-card-top">
              <div className="dash-card-eyebrow">
                <div
                  className="dash-icon-badge"
                  style={{ background: 'rgba(16, 185, 129, 0.14)', color: '#10b981' }}
                >
                  <Users size={20} />
                </div>
                <div>
                  <div className="dash-card-label">Utilisateurs inscrits</div>
                  <div className="dash-card-sub">Communauté AfroCuisto</div>
                </div>
              </div>
              <span className="dash-corner-arrow">
                <ArrowUpRight size={15} />
              </span>
            </div>

            <div className="dash-metric-row">
              <AnimatedCounter value={stats.users} loading={loading} />
              <div className="dash-segment-bars" aria-hidden="true">
                {[38, 56, 48, 72, 65, 88, 100].map((h, idx) => (
                  <span
                    key={idx}
                    className="dash-segment-bar"
                    style={{
                      height: `${h}%`,
                      transitionDelay: `${idx * 25}ms`,
                    }}
                  />
                ))}
              </div>
            </div>

            <span className="dash-status-chip healthy">
              <CheckCircle2 size={12} />
              Comptes synchronisés Supabase Auth
            </span>
          </Link>
        </SpotlightCard>

        {/* Sections actives (3 cols) */}
        <SpotlightCard className="dash-col-3" accentColor="rgba(124, 58, 237, 0.17)">
          <Link to="/sections" className="dash-card-link">
            <div className="dash-card-top">
              <div className="dash-card-eyebrow">
                <div
                  className="dash-icon-badge"
                  style={{ background: 'rgba(124, 58, 237, 0.14)', color: '#7c3aed' }}
                >
                  <LayoutGrid size={20} />
                </div>
                <div>
                  <div className="dash-card-label">Sections actives</div>
                  <div className="dash-card-sub">Écran d’accueil</div>
                </div>
              </div>
              <span className="dash-corner-arrow">
                <ArrowUpRight size={15} />
              </span>
            </div>

            <AnimatedCounter value={stats.sections} loading={loading} />

            <div className="dash-mini-wireframe" aria-hidden="true">
              <span className="dash-wire-bar" style={{ width: '72%' }} />
              <span className="dash-wire-bar" style={{ width: '92%' }} />
              <span className="dash-wire-bar" style={{ width: '54%' }} />
            </div>
          </Link>
        </SpotlightCard>

        {/* Suggestions de plats (4 cols) */}
        <SpotlightCard className="dash-col-4" accentColor="rgba(245, 158, 11, 0.17)">
          <Link to="/contributions" className="dash-card-link">
            <div className="dash-card-top">
              <div className="dash-card-eyebrow">
                <div
                  className="dash-icon-badge"
                  style={{ background: 'rgba(245, 158, 11, 0.14)', color: '#f59e0b' }}
                >
                  <Flame size={20} />
                </div>
                <div>
                  <div className="dash-card-label">Suggestions de plats</div>
                  <div className="dash-card-sub">Boîte à idées utilisateurs</div>
                </div>
              </div>
              <span className="dash-corner-arrow">
                <ArrowUpRight size={15} />
              </span>
            </div>

            <div className="dash-metric-row">
              <AnimatedCounter value={stats.contributions} loading={loading} />
              <span className="dash-status-chip amber">
                <Sparkles size={12} />
                {latestSuggestionName
                  ? latestSuggestionName.slice(0, 18) + (latestSuggestionName.length > 18 ? '…' : '')
                  : 'En attente'}
              </span>
            </div>
          </Link>
        </SpotlightCard>

        {/* Bugs ouverts (4 cols) */}
        <SpotlightCard
          className="dash-col-4"
          accentColor={
            stats.openBugs > 0 ? 'rgba(239, 68, 68, 0.17)' : 'rgba(16, 185, 129, 0.15)'
          }
        >
          <Link to="/bugs" className="dash-card-link">
            <div className="dash-card-top">
              <div className="dash-card-eyebrow">
                <div
                  className="dash-icon-badge"
                  style={{
                    background:
                      stats.openBugs > 0
                        ? 'rgba(239, 68, 68, 0.14)'
                        : 'rgba(16, 185, 129, 0.14)',
                    color: stats.openBugs > 0 ? '#ef4444' : '#10b981',
                  }}
                >
                  <Bug size={20} />
                </div>
                <div>
                  <div className="dash-card-label">Bugs ouverts</div>
                  <div className="dash-card-sub">Radar qualité mobile</div>
                </div>
              </div>
              <span className="dash-corner-arrow">
                <ArrowUpRight size={15} />
              </span>
            </div>

            <div className="dash-metric-row">
              <AnimatedCounter value={stats.openBugs} loading={loading} />
              <span className={`dash-status-chip ${stats.openBugs > 0 ? 'alert' : 'healthy'}`}>
                {stats.openBugs > 0 ? 'Triage recommandé' : 'Système sain'}
              </span>
            </div>
          </Link>
        </SpotlightCard>

        {/* Releases OTA (4 cols) */}
        <SpotlightCard className="dash-col-4" accentColor="rgba(59, 130, 246, 0.17)">
          <Link to="/releases" className="dash-card-link">
            <div className="dash-card-top">
              <div className="dash-card-eyebrow">
                <div
                  className="dash-icon-badge"
                  style={{ background: 'rgba(59, 130, 246, 0.14)', color: '#3b82f6' }}
                >
                  <Smartphone size={20} />
                </div>
                <div>
                  <div className="dash-card-label">Releases OTA</div>
                  <div className="dash-card-sub">Distribution Android</div>
                </div>
              </div>
              <span className="dash-corner-arrow">
                <ArrowUpRight size={15} />
              </span>
            </div>

            <div className="dash-metric-row">
              <AnimatedCounter value={stats.releases} loading={loading} />
              <span className="dash-mono-chip">Dernière : {latestRelease}</span>
            </div>
          </Link>
        </SpotlightCard>
      </div>

      {/* ── 3. Lower Editorial Split: Live Timeline + Analytics & Deck ─────── */}
      <div className="dash-lower-grid">
        {/* Left: Interactive Live Activity Timeline */}
        <motion.section
          className="dash-panel"
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.55, delay: 0.2, ease: DASHBOARD_EASE }}
        >
          <div className="dash-panel-header">
            <div className="dash-panel-title-wrap">
              <div
                className="dash-icon-badge"
                style={{
                  width: 34,
                  height: 34,
                  borderRadius: 10,
                  background: 'var(--primary-light)',
                  color: 'var(--primary)',
                }}
              >
                <Activity size={17} />
              </div>
              <div>
                <h3 className="dash-panel-title">Flux d’activité en direct</h3>
                <p className="dash-panel-sub">
                  Recettes, suggestions et signalements les plus récents
                </p>
              </div>
            </div>

            <div className="dash-filter-tabs" role="tablist" aria-label="Filtrer les activités">
              {filterTabs.map((tab) => {
                const isActive = filter === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    role="tab"
                    aria-selected={isActive}
                    className={`dash-filter-tab ${isActive ? 'active' : ''}`}
                    onClick={() => setFilter(tab.id)}
                  >
                    {isActive && (
                      <motion.span
                        layoutId="dashActivityTabPill"
                        className="dash-filter-pill"
                        transition={{ type: 'spring', stiffness: 460, damping: 32 }}
                      />
                    )}
                    {tab.label}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="dash-timeline">
            {loading ? (
              <div>
                {[0, 1, 2, 3, 4].map((idx) => (
                  <div key={idx} className="dash-skeleton-row" />
                ))}
              </div>
            ) : filteredActivities.length === 0 ? (
              <div className="dash-empty">
                <History size={34} style={{ opacity: 0.35 }} />
                <p style={{ margin: 0, fontSize: '13.5px', fontWeight: 700 }}>
                  Aucun événement dans cette catégorie.
                </p>
              </div>
            ) : (
              <AnimatePresence mode="popLayout">
                {filteredActivities.map((activity, idx) => (
                  <motion.div
                    key={`${activity.kind}-${activity.id}`}
                    layout
                    initial={{ opacity: 0, x: -12 }}
                    animate={{ opacity: 1, x: 0 }}
                    exit={{ opacity: 0, x: 12 }}
                    transition={{
                      duration: 0.32,
                      delay: idx * 0.03,
                      ease: DASHBOARD_EASE,
                    }}
                  >
                    <Link to={activity.to} className="dash-timeline-item">
                      {activity.thumb ? (
                        <img
                          src={activity.thumb}
                          alt={activity.title}
                          className="dash-timeline-thumb"
                          loading="lazy"
                        />
                      ) : (
                        <div
                          className="dash-timeline-node"
                          style={{ background: activity.bg, color: activity.color }}
                        >
                          {renderActivityIcon(activity.kind)}
                        </div>
                      )}

                      <div className="dash-timeline-body">
                        <p className="dash-timeline-title">{activity.title}</p>
                        <p className="dash-timeline-desc">{activity.desc}</p>
                      </div>

                      <div className="dash-timeline-time">
                        <p className="dash-timeline-rel">{formatRelativeTime(activity.date)}</p>
                        <p className="dash-timeline-clock">
                          {new Date(activity.date).toLocaleTimeString('fr-FR', {
                            hour: '2-digit',
                            minute: '2-digit',
                          })}
                        </p>
                      </div>
                    </Link>
                  </motion.div>
                ))}
              </AnimatePresence>
            )}
          </div>
        </motion.section>

        {/* Right: Category Breakdown + Command Deck */}
        <div className="dash-right-stack">
          {/* Répartition du Catalogue */}
          <motion.section
            className="dash-panel"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.55, delay: 0.26, ease: DASHBOARD_EASE }}
          >
            <div className="dash-panel-header">
              <div>
                <h3 className="dash-panel-title">Répartition du catalogue</h3>
                <p className="dash-panel-sub">Top 5 des catégories de recettes</p>
              </div>
              <span className="dash-mono-chip">{stats.recipes} plats</span>
            </div>

            <div className="dash-cat-list">
              {loading ? (
                [0, 1, 2, 3].map((i) => (
                  <div key={i} className="dash-skeleton-row" style={{ height: 34 }} />
                ))
              ) : categories.length === 0 ? (
                <div className="dash-empty" style={{ padding: '24px 12px' }}>
                  <p style={{ margin: 0, fontSize: 12.5 }}>Aucune catégorie disponible.</p>
                </div>
              ) : (
                categories.map((cat, idx) => (
                  <div key={cat.name} className="dash-cat-row">
                    <div className="dash-cat-meta">
                      <span className="dash-cat-name">{cat.name}</span>
                      <span className="dash-cat-count">
                        {cat.count} ({cat.percentage}%)
                      </span>
                    </div>
                    <div className="dash-cat-track">
                      <motion.div
                        className="dash-cat-fill"
                        style={{ background: cat.color, width: `${Math.max(cat.percentage, 4)}%` }}
                        initial={{ scaleX: 0 }}
                        animate={{ scaleX: 1 }}
                        transition={{
                          duration: 0.8,
                          delay: 0.25 + idx * 0.08,
                          ease: DASHBOARD_EASE,
                        }}
                      />
                    </div>
                  </div>
                ))
              )}
            </div>
          </motion.section>

          {/* Command Deck — Quick Actions */}
          <motion.section
            className="dash-panel"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.55, delay: 0.32, ease: DASHBOARD_EASE }}
          >
            <div className="dash-panel-header">
              <div>
                <h3 className="dash-panel-title">Commandes rapides</h3>
                <p className="dash-panel-sub">Raccourcis d’édition et déploiement</p>
              </div>
            </div>

            <div className="dash-deck-grid">
              {quickActions.map((action) => {
                const Icon = action.icon;
                return (
                  <Link key={action.label} to={action.to} className="dash-deck-tile">
                    <div className="dash-deck-tile-top">
                      <div
                        className="dash-deck-icon"
                        style={{ background: action.bg, color: action.color }}
                      >
                        <Icon size={18} />
                      </div>
                      <ArrowUpRight size={14} color="var(--text-muted)" />
                    </div>
                    <div>
                      <p className="dash-deck-title">{action.label}</p>
                      <p className="dash-deck-desc">{action.desc}</p>
                    </div>
                  </Link>
                );
              })}
            </div>
          </motion.section>
        </div>
      </div>
    </motion.div>
  );
}
