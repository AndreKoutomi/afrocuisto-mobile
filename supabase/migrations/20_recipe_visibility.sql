-- ==============================================================================
-- Migration 20 : afficher ou masquer une recette de l'app
-- ==============================================================================
-- Une recette masquée n'est plus envoyée à l'app, quelle que soit la version installée.
-- L'admin passe par la clé serveur : il voit et modifie toutes les recettes.

ALTER TABLE public.recipes ADD COLUMN IF NOT EXISTS is_visible BOOLEAN NOT NULL DEFAULT true;

DROP POLICY IF EXISTS recipes_select_public ON public.recipes;
DROP POLICY IF EXISTS public_read_recipes ON public.recipes; -- ancien nom, encore présent sur la base de développement
CREATE POLICY recipes_select_public ON public.recipes
  FOR SELECT TO anon, authenticated USING (is_visible);
