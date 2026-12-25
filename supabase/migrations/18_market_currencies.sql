-- ==============================================================================
-- Migration 18 : toutes les devises pour les prix du marché
-- ==============================================================================
-- La table n'acceptait que FCFA et EUR. Sans cette migration, l'app garde la devise choisie
-- sur le téléphone et enregistre la liste en FCFA dans le compte.

ALTER TABLE public.user_shopping_items DROP CONSTRAINT IF EXISTS user_shopping_items_currency_check;
ALTER TABLE public.user_shopping_items
  ADD CONSTRAINT user_shopping_items_currency_check CHECK (currency = 'FCFA' OR currency ~ '^[A-Z]{3}$');
