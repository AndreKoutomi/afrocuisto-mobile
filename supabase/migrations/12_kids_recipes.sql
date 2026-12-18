-- ==============================================================================
-- Migration 12 : Recettes dédiées aux enfants (is_kids)
-- ==============================================================================

ALTER TABLE public.recipes
  ADD COLUMN IF NOT EXISTS is_kids BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_recipes_is_kids
  ON public.recipes (is_kids);
