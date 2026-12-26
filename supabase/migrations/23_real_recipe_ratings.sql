-- ==============================================================================
-- Migration 23 : notes réelles des recettes
-- ==============================================================================
-- La note d'une recette est la moyenne des avis laissés dans l'app (table
-- reviews), 0 tant que personne n'a noté. Les anciennes valeurs (4,6 à 4,9)
-- étaient fixées à la main : elles sont remplacées par les vraies.

-- Nombre d'avis derrière la note : 0 veut dire « pas encore noté ».
ALTER TABLE public.recipes ADD COLUMN IF NOT EXISTS rating_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE public.recipes ALTER COLUMN rating SET DEFAULT 0;

-- Un avis par personne et par recette : le noter de nouveau remplace l'ancien.
ALTER TABLE public.reviews ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
DELETE FROM public.reviews a USING public.reviews b
  WHERE a.user_id = b.user_id AND a.recipe_id = b.recipe_id AND a.created_at < b.created_at;
CREATE UNIQUE INDEX IF NOT EXISTS reviews_user_recipe_key ON public.reviews (user_id, recipe_id);

DROP POLICY IF EXISTS reviews_update_own ON public.reviews;
CREATE POLICY reviews_update_own ON public.reviews
  FOR UPDATE TO authenticated
  USING ((SELECT auth.uid()) = user_id)
  WITH CHECK ((SELECT auth.uid()) = user_id);

-- Une nouvelle note ne change pas la date de mise à jour de la recette
-- (elle sert au plan du site et à l'admin) : seul un changement du contenu la change.
DROP TRIGGER IF EXISTS trg_recipes_updated_at ON public.recipes;
CREATE TRIGGER trg_recipes_updated_at BEFORE UPDATE ON public.recipes
  FOR EACH ROW
  WHEN ((to_jsonb(OLD) - 'rating' - 'rating_count' - 'updated_at') IS DISTINCT FROM (to_jsonb(NEW) - 'rating' - 'rating_count' - 'updated_at'))
  EXECUTE FUNCTION public.set_updated_at();

CREATE OR REPLACE FUNCTION public.refresh_recipe_rating(p_recipe_id TEXT)
RETURNS void LANGUAGE sql SECURITY DEFINER SET search_path = public AS $$
  UPDATE public.recipes r
     SET rating = coalesce(s.moyenne, 0), rating_count = s.nombre
    FROM (SELECT round(avg(rating)::numeric, 2) AS moyenne, count(*)::int AS nombre
            FROM public.reviews WHERE recipe_id = p_recipe_id) s
   WHERE r.id = p_recipe_id;
$$;
REVOKE ALL ON FUNCTION public.refresh_recipe_rating(TEXT) FROM PUBLIC, anon, authenticated;

CREATE OR REPLACE FUNCTION public.reviews_refresh_rating()
RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
BEGIN
  IF TG_OP IN ('UPDATE', 'DELETE') THEN PERFORM public.refresh_recipe_rating(OLD.recipe_id); END IF;
  IF TG_OP = 'INSERT' OR (TG_OP = 'UPDATE' AND NEW.recipe_id IS DISTINCT FROM OLD.recipe_id) THEN
    PERFORM public.refresh_recipe_rating(NEW.recipe_id);
  END IF;
  RETURN NULL;
END $$;
REVOKE ALL ON FUNCTION public.reviews_refresh_rating() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS trg_reviews_refresh_rating ON public.reviews;
CREATE TRIGGER trg_reviews_refresh_rating AFTER INSERT OR UPDATE OR DELETE ON public.reviews
  FOR EACH ROW EXECUTE FUNCTION public.reviews_refresh_rating();

-- Remise à leurs vraies valeurs de toutes les recettes.
UPDATE public.recipes r
   SET rating = coalesce(s.moyenne, 0), rating_count = coalesce(s.nombre, 0)
  FROM public.recipes x
  LEFT JOIN (SELECT recipe_id, round(avg(rating)::numeric, 2) AS moyenne, count(*)::int AS nombre
               FROM public.reviews GROUP BY recipe_id) s ON s.recipe_id = x.id
 WHERE r.id = x.id;
