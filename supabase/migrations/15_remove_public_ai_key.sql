-- ==============================================================================
-- Migration 15 : retrait de la clé Gemini publique
-- ==============================================================================
-- À lancer seulement quand la version de l'app qui passe par la fonction « gemini » est
-- distribuée : les versions plus anciennes perdent alors l'IA en ligne et répondent en local.
-- La clé retirée a été publique : il faut aussi la révoquer chez Google.

UPDATE public.home_sections
SET item_ids = ARRAY(SELECT item FROM unnest(item_ids) AS item WHERE item NOT LIKE 'key:%'),
    is_active = false
WHERE section_type = 'ai_config';

DROP POLICY IF EXISTS home_sections_select_public ON public.home_sections;
CREATE POLICY home_sections_select_public ON public.home_sections
  FOR SELECT TO anon, authenticated
  USING (is_active = true AND section_type <> 'ai_config');
