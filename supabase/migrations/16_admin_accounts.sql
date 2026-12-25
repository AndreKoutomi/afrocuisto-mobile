-- ==============================================================================
-- Migration 16 : comptes de l'admin et rôles
-- ==============================================================================
-- Complète la table admins (créée par la migration 05, vide et inutilisée jusqu'ici).
-- Remplace la liste d'adresses écrite dans le code de l'admin.
-- À appliquer AVANT de publier l'admin qui la lit : sans elle, personne ne peut se connecter.

ALTER TABLE public.admins
  ADD COLUMN IF NOT EXISTS name TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS last_seen_at TIMESTAMPTZ;

ALTER TABLE public.admins ALTER COLUMN role DROP DEFAULT;
ALTER TABLE public.admins DROP CONSTRAINT IF EXISTS admins_role_check;
ALTER TABLE public.admins ADD CONSTRAINT admins_role_check CHECK (role IN ('owner', 'admin', 'editor'));

-- Journal des actions sur les comptes admin. Les adresses sont copiées : le journal survit au compte.
CREATE TABLE IF NOT EXISTS public.admin_events (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  actor_email TEXT NOT NULL,
  target_email TEXT NOT NULL,
  action TEXT NOT NULL,
  detail TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS admin_events_created_at_idx ON public.admin_events (created_at DESC);

-- Seul le serveur de l'admin lit et écrit ces tables.
ALTER TABLE public.admins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_events ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS admins_select_own ON public.admins;
-- Supabase donne tous les droits à service_role par défaut : le journal ne doit pouvoir être ni modifié ni effacé.
REVOKE ALL ON public.admins, public.admin_events FROM PUBLIC, anon, authenticated, service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.admins TO service_role;
GRANT SELECT, INSERT ON public.admin_events TO service_role;

-- Compte existant pour une adresse, s'il y en a un.
CREATE OR REPLACE FUNCTION public.admin_find_user(p_email TEXT)
RETURNS UUID
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = ''
AS $$ SELECT id FROM auth.users WHERE lower(email) = lower(btrim(p_email)) LIMIT 1 $$;

-- Ferme toutes les sessions d'un compte, y compris celles de l'app.
CREATE OR REPLACE FUNCTION public.admin_revoke_sessions(p_user_id UUID)
RETURNS VOID
LANGUAGE sql SECURITY DEFINER SET search_path = ''
AS $$ DELETE FROM auth.sessions WHERE user_id = p_user_id $$;

REVOKE ALL ON FUNCTION public.admin_find_user(TEXT), public.admin_revoke_sessions(UUID) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.admin_find_user(TEXT), public.admin_revoke_sessions(UUID) TO service_role;

-- Les deux comptes qui avaient déjà accès deviennent propriétaires.
INSERT INTO public.admins (user_id, email, name, role)
SELECT u.id, lower(u.email), COALESCE(p.display_name, ''), 'owner'
FROM auth.users u
LEFT JOIN public.profiles p ON p.id = u.id
WHERE lower(u.email) IN ('andre.koutomi98@gmail.com', 'kokotcuisine@gmail.com')
ON CONFLICT (user_id) DO UPDATE SET role = 'owner', email = EXCLUDED.email, name = EXCLUDED.name;
