-- ==============================================================================
-- Migration 14 : clé Gemini dans une table privée
-- ==============================================================================
-- La clé était dans home_sections (ligne ai_config), lisible avec la clé publique de l'app.
-- ai_secrets n'est accessible qu'au rôle service_role : fonction « gemini » et serveur de l'admin.
-- Cette migration ne retire rien : les anciennes versions de l'app continuent de marcher
-- jusqu'à la migration 15.

CREATE TABLE IF NOT EXISTS public.ai_secrets (
  id TEXT PRIMARY KEY,
  api_key TEXT NOT NULL CHECK (length(trim(api_key)) > 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.ai_secrets ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.ai_secrets FROM PUBLIC, anon, authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.ai_secrets TO service_role;

COMMENT ON TABLE public.ai_secrets IS 'Clés API des fournisseurs IA. Aucun accès client : service_role uniquement.';

INSERT INTO public.ai_secrets (id, api_key)
SELECT 'gemini', trim(substr(item, 5))
FROM public.home_sections, unnest(item_ids) AS item
WHERE section_type = 'ai_config' AND item LIKE 'key:%' AND length(trim(substr(item, 5))) > 0
LIMIT 1
ON CONFLICT (id) DO NOTHING;
