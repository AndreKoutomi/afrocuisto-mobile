-- ==============================================================================
-- Migration 21 : un compte n'est ouvert dans l'app que sur un appareil à la fois
-- ==============================================================================
-- Se connecter quelque part ferme aussitôt les autres sessions de l'app pour ce compte.
-- La règle est dans la base : elle vaut pour toutes les versions de l'app.
-- Les navigateurs (l'admin) ne sont pas concernés : on reconnaît l'app à son User-Agent.
-- Appliquée en production le 2026-12-25.
-- Sans danger si l'app n'est pas encore à jour : les anciennes versions perdent leur
-- session sans message, au plus tard une heure après.

CREATE TABLE IF NOT EXISTS public.closed_app_sessions (
  session_id UUID PRIMARY KEY,
  user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  device TEXT NOT NULL DEFAULT '',          -- appareil qui a pris la place, vide s'il est inconnu
  closed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS closed_app_sessions_user_idx ON public.closed_app_sessions (user_id);
COMMENT ON TABLE public.closed_app_sessions IS 'Sessions de l''app fermées par une connexion ailleurs. Écrite et lue par la base seule.';
ALTER TABLE public.closed_app_sessions ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.closed_app_sessions FROM PUBLIC, anon, authenticated, service_role;

CREATE OR REPLACE FUNCTION public.is_app_user_agent(p_agent TEXT)
RETURNS BOOLEAN LANGUAGE sql IMMUTABLE SET search_path = ''
AS $$ SELECT COALESCE(p_agent ~ '^(Kokot|okhttp)/', false) $$;
REVOKE ALL ON FUNCTION public.is_app_user_agent(TEXT) FROM PUBLIC, anon, authenticated;

CREATE OR REPLACE FUNCTION public.keep_single_app_session()
RETURNS TRIGGER
LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE
  v_device TEXT := left(COALESCE(substring(NEW.user_agent FROM '^Kokot/\S+ \((.+)\)$'), ''), 60);
  v_closed UUID;
BEGIN
  -- Deux connexions au même instant : la seconde attend la première, puis la ferme.
  PERFORM pg_advisory_xact_lock(hashtextextended(NEW.user_id::text, 21));
  FOR v_closed IN
    DELETE FROM auth.sessions
     WHERE user_id = NEW.user_id AND id <> NEW.id AND public.is_app_user_agent(user_agent)
    RETURNING id
  LOOP
    INSERT INTO public.closed_app_sessions (session_id, user_id, device)
    VALUES (v_closed, NEW.user_id, v_device)
    ON CONFLICT (session_id) DO NOTHING;
    PERFORM realtime.send(
      jsonb_build_object('device', v_device), 'replaced', 'session:' || v_closed::text, true
    );
  END LOOP;
  RETURN NULL;
EXCEPTION WHEN OTHERS THEN
  -- Une panne ici ne doit jamais empêcher quelqu'un de se connecter.
  RAISE WARNING 'keep_single_app_session: %', SQLERRM;
  RETURN NULL;
END;
$$;
REVOKE ALL ON FUNCTION public.keep_single_app_session() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS on_app_session_created ON auth.sessions;
CREATE TRIGGER on_app_session_created
  AFTER INSERT ON auth.sessions
  FOR EACH ROW WHEN (NEW.user_agent ~ '^(Kokot|okhttp)/')
  EXECUTE FUNCTION public.keep_single_app_session();

-- Connexion Google de secours : la session naît dans le navigateur, puis l'app la reprend.
DROP TRIGGER IF EXISTS on_app_session_adopted ON auth.sessions;
CREATE TRIGGER on_app_session_adopted
  AFTER UPDATE OF user_agent ON auth.sessions
  FOR EACH ROW WHEN (NEW.user_agent ~ '^(Kokot|okhttp)/' AND OLD.user_agent !~ '^(Kokot|okhttp)/')
  EXECUTE FUNCTION public.keep_single_app_session();

-- Un appareil demande si sa propre session a été remplacée. Il en est le seul à connaître
-- l'identifiant ; la réponse reste possible quand son jeton a expiré.
CREATE OR REPLACE FUNCTION public.app_session_replaced_by(p_session UUID)
RETURNS JSONB
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = ''
AS $$
  SELECT jsonb_build_object('device', device, 'closed_at', extract(epoch FROM closed_at)::bigint)
    FROM public.closed_app_sessions WHERE session_id = p_session
$$;
REVOKE ALL ON FUNCTION public.app_session_replaced_by(UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.app_session_replaced_by(UUID) TO anon, authenticated;

-- Chaque appareil n'écoute que le canal de sa session.
DROP POLICY IF EXISTS app_session_channel ON realtime.messages;
CREATE POLICY app_session_channel ON realtime.messages
  FOR SELECT TO authenticated
  USING (extension = 'broadcast' AND realtime.topic() = 'session:' || (auth.jwt() ->> 'session_id'));

-- Comptes déjà ouverts sur plusieurs appareils : on garde la session utilisée en dernier.
WITH ranked AS (
  SELECT id, user_id, row_number() OVER (
    PARTITION BY user_id ORDER BY COALESCE(refreshed_at AT TIME ZONE 'UTC', created_at) DESC, created_at DESC
  ) AS place
  FROM auth.sessions WHERE public.is_app_user_agent(user_agent)
), closed AS (
  DELETE FROM auth.sessions s USING ranked r WHERE s.id = r.id AND r.place > 1 RETURNING s.id, s.user_id
)
INSERT INTO public.closed_app_sessions (session_id, user_id)
SELECT id, user_id FROM closed ON CONFLICT (session_id) DO NOTHING;
