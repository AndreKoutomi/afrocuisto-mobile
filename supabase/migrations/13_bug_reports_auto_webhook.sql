-- ==============================================================================
-- Migration 13 : Colonnes de télémétrie automatique pour public.bug_reports
-- ==============================================================================
-- Permet de distinguer les signalements manuels des tickets créés automatiquement
-- par CrashReporter (Firebase Crashlytics + handler Android), de stocker la stack
-- trace et l'écran actif, et de dédupliquer via fingerprint.

ALTER TABLE public.bug_reports
  ADD COLUMN IF NOT EXISTS source TEXT NOT NULL DEFAULT 'manual',
  ADD COLUMN IF NOT EXISTS screen_name TEXT,
  ADD COLUMN IF NOT EXISTS stack_trace TEXT,
  ADD COLUMN IF NOT EXISTS fingerprint TEXT;

ALTER TABLE public.bug_reports DROP CONSTRAINT IF EXISTS bug_reports_source_check;
ALTER TABLE public.bug_reports
  ADD CONSTRAINT bug_reports_source_check
  CHECK (source IN ('manual', 'crashlytics_auto', 'admin_cms'));

CREATE INDEX IF NOT EXISTS idx_bug_reports_fingerprint
  ON public.bug_reports (fingerprint)
  WHERE fingerprint IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_bug_reports_source_created
  ON public.bug_reports (source, created_at DESC);

COMMENT ON COLUMN public.bug_reports.source IS 'Origine du ticket : manual, crashlytics_auto ou admin_cms';
COMMENT ON COLUMN public.bug_reports.screen_name IS 'Dernier écran affiché au moment du bug';
COMMENT ON COLUMN public.bug_reports.stack_trace IS 'Stack trace complète (tronquée) pour les rapports automatiques';
COMMENT ON COLUMN public.bug_reports.fingerprint IS 'Empreinte SHA-256 courte pour déduplication des crashs identiques';

-- ==============================================================================
-- Webhook Email SMTP (à activer dans Supabase Dashboard) :
-- 1. Database → Webhooks → Create a new hook
-- 2. Table : public.bug_reports | Event : INSERT
-- 3. Type : Supabase Edge Functions → notify-bug-report
-- 4. (Optionnel) Ajouter un header HTTP : x-webhook-secret: <BUG_WEBHOOK_SECRET>
-- ==============================================================================
