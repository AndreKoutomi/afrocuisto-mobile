-- ==============================================================================
-- Migration 11 : Visibilité publique des Stories Communauté + Expiration 24h (WhatsApp)
-- ==============================================================================

CREATE TABLE IF NOT EXISTS public.community_stories (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  author_id UUID,
  author_name TEXT NOT NULL DEFAULT 'Gourmet Afro',
  author_avatar TEXT,
  title TEXT NOT NULL DEFAULT '',
  caption TEXT,
  image_url TEXT NOT NULL,
  recipe_id TEXT,
  recipe_name TEXT,
  duration INTEGER NOT NULL DEFAULT 5,
  views_count INTEGER NOT NULL DEFAULT 0,
  likes_count INTEGER NOT NULL DEFAULT 0,
  expires_at TIMESTAMPTZ NOT NULL DEFAULT (timezone('utc'::text, now()) + interval '24 hours'),
  created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()) NOT NULL
);

-- Déverrouiller les clés étrangères bloquantes (profil ou recette locale absents)
DO $$
BEGIN
  BEGIN ALTER TABLE public.community_stories DROP CONSTRAINT IF EXISTS community_stories_author_id_fkey; EXCEPTION WHEN OTHERS THEN NULL; END;
  BEGIN ALTER TABLE public.community_stories DROP CONSTRAINT IF EXISTS community_stories_recipe_id_fkey; EXCEPTION WHEN OTHERS THEN NULL; END;
END $$;

-- Garantir le délai par défaut de 24h et borner les stories existantes à 24h max
ALTER TABLE public.community_stories
  ALTER COLUMN expires_at SET DEFAULT (timezone('utc'::text, now()) + interval '24 hours');

UPDATE public.community_stories
SET expires_at = created_at + interval '24 hours'
WHERE expires_at > created_at + interval '24 hours';

CREATE INDEX IF NOT EXISTS idx_community_stories_expires
  ON public.community_stories (expires_at DESC, created_at DESC);

ALTER TABLE public.community_stories ENABLE ROW LEVEL SECURITY;

-- Tous les utilisateurs (connectés ou anonymes) voient toutes les stories actives (< 24h)
DROP POLICY IF EXISTS "community_stories_select_public" ON public.community_stories;
CREATE POLICY "community_stories_select_public" ON public.community_stories
  FOR SELECT TO anon, authenticated
  USING (
    expires_at > timezone('utc'::text, now())
    AND created_at > timezone('utc'::text, now()) - interval '24 hours'
  );

DROP POLICY IF EXISTS "community_stories_insert_auth" ON public.community_stories;
CREATE POLICY "community_stories_insert_auth" ON public.community_stories
  FOR INSERT TO authenticated
  WITH CHECK ((select auth.uid()) = author_id OR author_id IS NULL);

DROP POLICY IF EXISTS "community_stories_delete_own" ON public.community_stories;
CREATE POLICY "community_stories_delete_own" ON public.community_stories
  FOR DELETE TO authenticated
  USING ((select auth.uid()) = author_id);

-- Activer Realtime pour la diffusion immédiate à tous les utilisateurs
ALTER TABLE public.community_stories REPLICA IDENTITY FULL;
DO $$
BEGIN
  BEGIN ALTER PUBLICATION supabase_realtime ADD TABLE public.community_stories; EXCEPTION WHEN OTHERS THEN NULL; END;
END $$;
