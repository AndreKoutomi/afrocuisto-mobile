-- ==============================================================================
-- Migration 17 : suppression de compte avec trace
-- ==============================================================================
-- Le compte est réellement supprimé (connexion, profil, favoris, listes, conversations) :
-- son adresse redevient libre, y compris pour « Continuer avec Google ».
-- Une ligne reste dans deleted_accounts, sans clé unique sur l'adresse : une même
-- personne peut se réinscrire puis se supprimer autant de fois qu'elle veut.
-- À appliquer AVANT de publier l'app qui appelle delete_my_account.

CREATE TABLE IF NOT EXISTS public.deleted_accounts (
  user_id UUID PRIMARY KEY,
  email TEXT NOT NULL DEFAULT '',
  display_name TEXT NOT NULL DEFAULT '',
  role_title TEXT NOT NULL DEFAULT '',
  favorite_terroir TEXT NOT NULL DEFAULT '',
  provider TEXT NOT NULL DEFAULT '',
  was_banned BOOLEAN NOT NULL DEFAULT false,
  favorites_count INTEGER NOT NULL DEFAULT 0,
  cooked_count INTEGER NOT NULL DEFAULT 0,
  posts_count INTEGER NOT NULL DEFAULT 0,
  comments_count INTEGER NOT NULL DEFAULT 0,
  registered_at TIMESTAMPTZ,
  last_sign_in_at TIMESTAMPTZ,
  deleted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_by TEXT NOT NULL CHECK (deleted_by IN ('user', 'admin'))
);
CREATE INDEX IF NOT EXISTS deleted_accounts_deleted_at_idx ON public.deleted_accounts (deleted_at DESC);
COMMENT ON TABLE public.deleted_accounts IS 'Trace des comptes supprimés. Écrite par la base seule, lue par le serveur de l''admin.';

ALTER TABLE public.deleted_accounts ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.deleted_accounts FROM PUBLIC, anon, authenticated, service_role;
GRANT SELECT ON public.deleted_accounts TO service_role;

-- Sur auth.users, pour que la trace existe quel que soit le chemin : app, admin ou tableau de bord Supabase.
CREATE OR REPLACE FUNCTION public.keep_deleted_account()
RETURNS TRIGGER
LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE
  v_profile public.profiles%ROWTYPE;
BEGIN
  SELECT * INTO v_profile FROM public.profiles WHERE id = OLD.id;

  INSERT INTO public.deleted_accounts (
    user_id, email, display_name, role_title, favorite_terroir, provider, was_banned,
    favorites_count, cooked_count, posts_count, comments_count,
    registered_at, last_sign_in_at, deleted_by
  ) VALUES (
    OLD.id,
    lower(COALESCE(OLD.email, v_profile.email, '')),
    COALESCE(v_profile.display_name, ''),
    COALESCE(v_profile.role_title, ''),
    COALESCE(v_profile.favorite_terroir, ''),
    COALESCE(OLD.raw_app_meta_data ->> 'provider', ''),
    COALESCE(v_profile.is_banned, false) OR COALESCE(OLD.banned_until > now(), false),
    (SELECT count(*) FROM public.user_favorites WHERE user_id = OLD.id),
    COALESCE(cardinality(v_profile.cooked_recipe_ids), 0),
    (SELECT count(*) FROM public.community_posts WHERE author_id = OLD.id),
    (SELECT count(*) FROM public.post_comments WHERE author_id = OLD.id),
    OLD.created_at,
    OLD.last_sign_in_at,
    CASE WHEN auth.uid() = OLD.id THEN 'user' ELSE 'admin' END
  ) ON CONFLICT (user_id) DO NOTHING;

  -- Les discussions restent lisibles, sans rien qui désigne la personne.
  UPDATE public.community_posts
     SET author_name = 'Compte supprimé', author_avatar = NULL, author_role = NULL, author_country = NULL
   WHERE author_id = OLD.id;
  UPDATE public.post_comments
     SET author_name = 'Compte supprimé', author_avatar = NULL, author_role = NULL
   WHERE author_id = OLD.id;
  IF to_regclass('public.community_stories') IS NOT NULL THEN
    EXECUTE 'DELETE FROM public.community_stories WHERE author_id = $1' USING OLD.id;
  END IF;

  RETURN OLD;
END;
$$;
REVOKE ALL ON FUNCTION public.keep_deleted_account() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS on_auth_user_deleted ON auth.users;
CREATE TRIGGER on_auth_user_deleted
  BEFORE DELETE ON auth.users
  FOR EACH ROW EXECUTE FUNCTION public.keep_deleted_account();

-- Appelée par l'app. Ne prend aucun paramètre : on ne peut supprimer que son propre compte.
CREATE OR REPLACE FUNCTION public.delete_my_account()
RETURNS VOID
LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE
  v_user UUID := auth.uid();
BEGIN
  IF v_user IS NULL THEN
    RAISE EXCEPTION 'NOT_AUTHENTICATED' USING ERRCODE = '28000';
  END IF;
  -- Sinon le propriétaire pourrait perdre l'accès à l'admin depuis l'app.
  IF EXISTS (SELECT 1 FROM public.admins WHERE user_id = v_user) THEN
    RAISE EXCEPTION 'ADMIN_ACCOUNT' USING ERRCODE = 'P0001';
  END IF;
  DELETE FROM auth.users WHERE id = v_user;
END;
$$;
REVOKE ALL ON FUNCTION public.delete_my_account() FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.delete_my_account() TO authenticated;

-- Ancienne version, jamais appelée par l'app : elle ne protégeait pas les comptes de l'admin.
DROP FUNCTION IF EXISTS public.delete_user_account();
