--liquibase formatted sql
--changeset gameselector:008-demo-timestamps
-- Demo day is local Moscow date; use an already elapsed UTC instant for validation.
UPDATE games SET data_updated_at='2026-11-12T00:00:00Z',
    critic_rating_updated_at=CASE WHEN critic_rating IS NULL THEN NULL ELSE '2026-11-12T00:00:00Z'::timestamptz END
WHERE is_demo AND id BETWEEN 900001 AND 900027;
