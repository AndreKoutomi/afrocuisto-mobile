-- ==============================================================================
-- Migration 10 : Stories Communauté (visibles par tous les utilisateurs)
-- ==============================================================================

CREATE TABLE IF NOT EXISTS public.community_stories (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  author_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
  author_name TEXT NOT NULL DEFAULT 'Gourmet Afro',
  author_avatar TEXT,
  title TEXT NOT NULL DEFAULT '',
  caption TEXT,
  image_url TEXT NOT NULL,
  recipe_id TEXT REFERENCES public.recipes(id) ON DELETE SET NULL,
  recipe_name TEXT,
  duration INTEGER NOT NULL DEFAULT 5,
  views_count INTEGER NOT NULL DEFAULT 0,
  likes_count INTEGER NOT NULL DEFAULT 0,
  expires_at TIMESTAMPTZ NOT NULL DEFAULT (timezone('utc'::text, now()) + interval '24 hours'),
  created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_community_stories_expires
  ON public.community_stories (expires_at DESC, created_at DESC);

ALTER TABLE public.community_stories ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "community_stories_select_public" ON public.community_stories;
CREATE POLICY "community_stories_select_public" ON public.community_stories
  FOR SELECT TO anon, authenticated USING (true);

DROP POLICY IF EXISTS "community_stories_insert_auth" ON public.community_stories;
CREATE POLICY "community_stories_insert_auth" ON public.community_stories
  FOR INSERT TO authenticated WITH CHECK ((select auth.uid()) = author_id);

DROP POLICY IF EXISTS "community_stories_delete_own" ON public.community_stories;
CREATE POLICY "community_stories_delete_own" ON public.community_stories
  FOR DELETE TO authenticated USING ((select auth.uid()) = author_id);
