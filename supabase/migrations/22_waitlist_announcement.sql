-- ==============================================================================
-- Migration 22 : annonce de la sortie sur Google Play aux inscrits du site
-- ==============================================================================
-- À appliquer AVANT de publier l'admin qui lit « notified_at ».

-- Date de l'annonce envoyée à cette personne. Vide : pas encore prévenue.
ALTER TABLE public.waitlist ADD COLUMN IF NOT EXISTS notified_at TIMESTAMPTZ;

-- Le site peut seulement ajouter une adresse : ni la lire, ni la marquer comme prévenue.
REVOKE ALL ON public.waitlist FROM PUBLIC, anon, authenticated;
GRANT INSERT (email, platform) ON public.waitlist TO anon, authenticated;

-- Une adresse mal écrite ferait échouer tout l'envoi groupé.
DROP POLICY IF EXISTS waitlist_insert_public ON public.waitlist;
CREATE POLICY waitlist_insert_public ON public.waitlist
  FOR INSERT TO anon, authenticated
  WITH CHECK (
    length(email) <= 254
    AND email ~ '^[a-z0-9.!#$%&''*+/=?^_`{|}~-]+@[a-z0-9-]+(\.[a-z0-9-]+)*\.[a-z]{2,}$'
    AND platform IN ('android', 'ios')
  );
