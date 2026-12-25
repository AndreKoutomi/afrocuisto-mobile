-- ==============================================================================
-- Migration 19 : options de la page Enfants
-- ==============================================================================
-- is_kids garde son sens : la recette n'apparaît QUE dans la page Enfants.
-- show_in_kids l'ajoute à cette page sans la retirer du reste de l'app.

ALTER TABLE public.recipes ADD COLUMN IF NOT EXISTS is_kids BOOLEAN NOT NULL DEFAULT false;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = 'public' AND table_name = 'recipes' AND column_name = 'show_in_kids'
  ) THEN
    ALTER TABLE public.recipes ADD COLUMN show_in_kids BOOLEAN NOT NULL DEFAULT false;
    -- Une seule fois : les plats que l'app montrait déjà avant que l'admin ne les choisisse.
    UPDATE public.recipes SET show_in_kids = true WHERE is_kids OR id IN (
      'rec_1797359047093', 'rec_1797183102053', 'rec_1797179669502', 'rec_1797091109362', 'rec_1797444999040',
      'rec_1797085307720', 'rec_1797360424252', 'rec_1797086112574', 'rec_1797179815255', 'rec_1797086790638',
      'rec_1795630113988', 'rec_1797356077212', 'rec_1795599954381', 'rec_1797180131806', 'rec_1797443921597',
      'rec_1797091013378', 'rec_1797181125861', 'rec_1797356896565', 'rec_1795629950886', 'rec_1795638437788',
      'rec_1797087001326', 'rec_1797444758838', 'rec_1797355543911'
    );
  END IF;
END $$;

-- NULL : le filtre est déduit de la catégorie.
ALTER TABLE public.recipes ADD COLUMN IF NOT EXISTS kids_moment TEXT
  CHECK (kids_moment IN ('meal', 'snack', 'drink'));
-- En années. NULL : pas d'âge affiché.
ALTER TABLE public.recipes ADD COLUMN IF NOT EXISTS kids_min_age SMALLINT
  CHECK (kids_min_age BETWEEN 1 AND 12);
ALTER TABLE public.recipes ADD COLUMN IF NOT EXISTS kids_note TEXT;
