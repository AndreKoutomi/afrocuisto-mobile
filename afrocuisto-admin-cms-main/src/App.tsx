import { useState, useEffect, useMemo, useRef } from 'react';
import type { Session } from '@supabase/supabase-js';
import { BrowserRouter as Router, Routes, Route, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { DialogHost } from './components/DialogHost';
import { Sidebar } from './components/Sidebar';
import { Menu, X, Search, Sun, Moon, Plus } from './components/SolarIcons';
import { Dashboard } from './pages/Dashboard';
import { RecipesList } from './pages/RecipesList';
import { RecipeForm } from './pages/RecipeForm';
import { SectionsManager } from './pages/SectionsManager';
import AppPages from './pages/AppPages';
import { Feedback } from './pages/Feedback';
import { Contributions } from './pages/Contributions';
import { UsersPage } from './pages/Users';
import { AdminUsersPage } from './pages/AdminUsers';
import { AccountPage } from './pages/Account';
import { SitePages } from './pages/Site';
import { WaitlistPage } from './pages/Waitlist';
import { SITE_PAGES } from './lib/sitePages';
import { Notifications } from './pages/Notifications';
import { Releases } from './pages/Releases';
import { SettingsPage } from './pages/Settings';
import { BackupsPage } from './pages/Backups';
import { Community } from './pages/Community';
import { Bugs } from './pages/Bugs';
import { Login } from './pages/Login';
import { supabase } from './lib/supabase';
import { AdminApiError, MeContext, canOpen, errorText, fetchMe, homePage, useMe, type Me } from './lib/adminAccounts';

interface AppLayoutProps {
  children: React.ReactNode;
  onLogout: () => void;
  theme: 'light' | 'dark';
  onToggleTheme: () => void;
}

function AppLayout({ children, onLogout, theme, onToggleTheme }: AppLayoutProps) {
  const [isSidebarCollapsed, setIsSidebarCollapsed] = useState(
    () => localStorage.getItem('afrocuisto_sidebar_collapsed') === 'true'
  );
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
  const [isScrolled, setIsScrolled] = useState(false);
  const searchRef = useRef<HTMLInputElement>(null);
  const location = useLocation();
  const navigate = useNavigate();
  const { me } = useMe();

  useEffect(() => {
    setIsMobileMenuOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    const onScroll = () => setIsScrolled(window.scrollY > 4);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  // "/" jumps to the recipe search, as in most back-offices.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      const typing = target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.isContentEditable);
      if (e.key === '/' && !typing && !e.metaKey && !e.ctrlKey) {
        e.preventDefault();
        searchRef.current?.focus();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  if (!canOpen(me.role, location.pathname)) {
    return <Navigate to={homePage(me.role)} replace />;
  }

  const getPageTitle = () => {
    if (location.pathname === '/app-pages') return 'Pages de l’app';
    if (location.pathname.startsWith('/sections')) return 'Sections d’accueil';
    if (location.pathname === '/feedback') return 'Avis et notes';
    if (location.pathname === '/bugs') return 'Bugs signalés';
    if (location.pathname === '/contributions') return 'Suggestions de plats';
    if (location.pathname === '/dashboard') return 'Tableau de bord';
    if (location.pathname === '/recipes') return 'Recettes';
    if (location.pathname.startsWith('/recipes/create')) return 'Nouvelle recette';
    if (location.pathname.startsWith('/recipes/edit')) return 'Modifier la recette';
    if (location.pathname === '/users') return 'Utilisateurs de l’app';
    if (location.pathname === '/admin-users') return 'Utilisateurs admin';
    if (location.pathname === '/account') return 'Mon compte';
    if (location.pathname === '/waitlist') return 'Inscrits Play Store';
    if (location.pathname.startsWith('/site')) return SITE_PAGES.find(page => page.to === location.pathname.replace(/\/$/, ''))?.label ?? 'Site web';
    if (location.pathname === '/notifications') return 'Notifications';
    if (location.pathname === '/releases') return 'Mises à jour';
    if (location.pathname === '/backups') return 'Sauvegardes';
    if (location.pathname === '/settings') return 'Réglages';
    if (location.pathname === '/community') return 'Communauté';
    return 'Kokot Studio';
  };

  const getBreadcrumb = () => {
    if (location.pathname.startsWith('/recipes')) return 'Contenu';
    if (location.pathname.startsWith('/sections') || location.pathname === '/app-pages') return 'Contenu';
    if (location.pathname.startsWith('/contributions')) return 'Contenu';
    if (location.pathname.startsWith('/users')) return 'Communauté';
    if (location.pathname.startsWith('/waitlist')) return 'Audience';
    if (location.pathname.startsWith('/site')) return 'Site web';
    if (location.pathname.startsWith('/community')) return 'Communauté';
    if (location.pathname.startsWith('/feedback')) return 'Retours';
    if (location.pathname.startsWith('/bugs')) return 'Retours';
    if (location.pathname.startsWith('/notifications')) return 'App';
    if (location.pathname.startsWith('/releases')) return 'App';
    if (location.pathname.startsWith('/backups')) return 'Système';
    if (location.pathname.startsWith('/settings')) return 'Système';
    if (location.pathname.startsWith('/admin-users')) return 'Administration';
    if (location.pathname.startsWith('/account')) return 'Administration';
    return 'Kokot Studio';
  };

  const handleSearch = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter') {
      const value = e.currentTarget.value.trim();
      if (value) {
        navigate(`/recipes?q=${encodeURIComponent(value)}`);
      }
    }
  };


  return (
    <div className={`app-container ${isSidebarCollapsed ? 'sidebar-is-collapsed' : ''}`}>
      <div
        className={`sidebar-overlay ${isMobileMenuOpen ? 'active' : ''}`}
        onClick={() => setIsMobileMenuOpen(false)}
      />

      <Sidebar
        isCollapsed={isSidebarCollapsed}
        isMobileOpen={isMobileMenuOpen}
        setIsCollapsed={(val: boolean) => {
          setIsSidebarCollapsed(val);
          localStorage.setItem('afrocuisto_sidebar_collapsed', String(val));
        }}
        onLogout={onLogout}
      />

      <main className="main-content">
        <header className={`topbar ${isScrolled ? 'is-scrolled' : ''}`}>
          <div className="topbar-heading">
            <button
              className="mobile-menu-btn"
              onClick={() => setIsMobileMenuOpen(!isMobileMenuOpen)}
              aria-label={isMobileMenuOpen ? 'Fermer le menu' : 'Ouvrir le menu'}
            >
              {isMobileMenuOpen ? <X size={20} /> : <Menu size={20} />}
            </button>
            <div>
              <p className="page-subtitle">{getBreadcrumb()}</p>
              <h1 className="page-title">{getPageTitle()}</h1>
            </div>
          </div>

          <div className="topbar-card">
            <label className="topbar-search">
              <Search size={15} />
              <input
                ref={searchRef}
                type="search"
                placeholder="Rechercher une recette"
                aria-label="Rechercher une recette"
                onKeyDown={handleSearch}
              />
              <kbd>/</kbd>
            </label>

            <button
              type="button"
              onClick={() => navigate('/recipes/create')}
              className="topbar-cta"
              aria-label="Nouvelle recette"
            >
              <Plus size={16} />
              <span className="topbar-cta-label">Nouvelle recette</span>
            </button>

            <button
              type="button"
              className="topbar-icon-btn"
              onClick={onToggleTheme}
              title={theme === 'dark' ? 'Passer en mode clair' : 'Passer en mode sombre'}
              aria-label={theme === 'dark' ? 'Passer en mode clair' : 'Passer en mode sombre'}
            >
              {theme === 'dark' ? <Sun size={17} /> : <Moon size={17} />}
            </button>
          </div>
        </header>

        {/* La modale des sections a sa propre adresse : la liste reste en place derrière elle. */}
        <div className="content-area" key={location.pathname.startsWith('/sections') ? '/sections' : location.pathname}>{children}</div>
      </main>
    </div>
  );
}

/** Posé après un code reçu par e-mail : il reste à choisir un mot de passe, même si la page est rechargée. */
const NEW_PASSWORD_KEY = 'kokot_new_password';

function App() {
  /** undefined : pas encore lue ; null : déconnecté. */
  const [session, setSession] = useState<Session | null | undefined>(undefined);
  const [me, setMe] = useState<Me | null>(null);
  const [mustSetPassword, setMustSetPassword] = useState(() => sessionStorage.getItem(NEW_PASSWORD_KEY) === '1');
  /** Pourquoi la personne a été déconnectée. */
  const [refusal, setRefusal] = useState<string | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [theme, setTheme] = useState<'light' | 'dark'>(() => {
    const saved = localStorage.getItem('afrocuisto_cms_theme');
    return saved === 'dark' ? 'dark' : 'light';
  });

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('afrocuisto_cms_theme', theme);
  }, [theme]);

  useEffect(() => {
    const { data: { subscription } } = supabase.auth.onAuthStateChange((_event, current) => {
      setSession(current);
      if (!current) {
        setMe(null);
        setLoadError(null);
        setMustSetPassword(false);
        sessionStorage.removeItem(NEW_PASSWORD_KEY);
      }
    });
    return () => subscription.unsubscribe();
  }, []);

  // Le serveur dit si ce compte a accès, avec quel rôle, et si son code est vérifié.
  const accessToken = session?.access_token;
  useEffect(() => {
    if (!accessToken) return;
    let cancelled = false;
    fetchMe()
      .then(account => {
        if (cancelled) return;
        setMe(account);
        setRefusal(null);
        setLoadError(null);
      })
      .catch(async err => {
        if (cancelled) return;
        if (err instanceof AdminApiError && (err.status === 401 || err.status === 403)) {
          setRefusal(err.message);
          await supabase.auth.signOut({ scope: 'local' });
        } else {
          setLoadError(errorText(err));
        }
      });
    return () => { cancelled = true; };
  }, [accessToken]);

  const meValue = useMemo(
    () => me && { me, reload: async () => setMe(await fetchMe()) },
    [me]
  );

  const handleLogout = async () => {
    await supabase.auth.signOut({ scope: 'local' });
  };

  if (session && !me && loadError) {
    return (
      <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: '24px', background: 'var(--bg-color)' }}>
        <div className="card dlg" role="alert">
          <h2>Impossible d’ouvrir l’admin</h2>
          <p>{loadError}</p>
          <div className="dlg-actions">
            <button type="button" className="btn btn-secondary" onClick={handleLogout}>Se déconnecter</button>
            <button type="button" className="btn btn-primary" onClick={() => window.location.reload()}>Réessayer</button>
          </div>
        </div>
      </div>
    );
  }

  if (session === undefined || (session && !me)) {
    return (
      <div style={{ height: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', background: 'var(--bg-color)' }}>
        <div className="loader" aria-label="Chargement" />
      </div>
    );
  }

  const step = !me ? 'credentials' : !me.verified ? 'code' : mustSetPassword ? 'password' : null;

  return (
    <Router>
      <DialogHost />
      <Routes>
        <Route
          path="/login"
          element={step ? (
            <Login
              step={step}
              refusal={refusal}
              onRecovered={() => {
                sessionStorage.setItem(NEW_PASSWORD_KEY, '1');
                setMustSetPassword(true);
              }}
              onPasswordSet={() => {
                sessionStorage.removeItem(NEW_PASSWORD_KEY);
                setMustSetPassword(false);
              }}
            />
          ) : <Navigate to="/" replace />}
        />
        <Route
          path="/*"
          element={step || !meValue ? <Navigate to="/login" replace /> : (
            <MeContext.Provider value={meValue}>
            <AppLayout
              onLogout={handleLogout}
              theme={theme}
              onToggleTheme={() => setTheme(t => (t === 'light' ? 'dark' : 'light'))}
            >
              <Routes>
                <Route path="/" element={<Navigate to={homePage(meValue.me.role)} replace />} />
                <Route path="/dashboard" element={<Dashboard />} />
                <Route path="/recipes" element={<RecipesList />} />
                <Route path="/recipes/create" element={<RecipeForm />} />
                <Route path="/recipes/edit/:id" element={<RecipeForm />} />
                <Route path="/app-pages" element={<AppPages />} />
                <Route path="/sections/*" element={<SectionsManager />} />
                <Route path="/users" element={<UsersPage />} />
                <Route path="/admin-users" element={<AdminUsersPage />} />
                <Route path="/account" element={<AccountPage />} />
                <Route path="/site/*" element={<SitePages />} />
                <Route path="/waitlist" element={<WaitlistPage />} />
                <Route path="/feedback" element={<Feedback />} />
                <Route path="/contributions" element={<Contributions />} />
                <Route path="/notifications" element={<Notifications />} />
                <Route path="/releases" element={<Releases />} />
                <Route path="/backups" element={<BackupsPage />} />
                <Route path="/settings" element={<SettingsPage />} />
                <Route path="/community" element={<Community />} />
                <Route path="/bugs" element={<Bugs />} />
              </Routes>
            </AppLayout>
            </MeContext.Provider>
          )}
        />
      </Routes>
    </Router>
  );
}

export default App;
