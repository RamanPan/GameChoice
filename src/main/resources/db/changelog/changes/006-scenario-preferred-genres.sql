--liquibase formatted sql
--changeset gameselector:006-scenario-preferred-genres

CREATE TABLE scenario_preferred_genres (
    scenario_id uuid NOT NULL REFERENCES selection_scenarios(id) ON DELETE CASCADE,
    genre_id bigint NOT NULL REFERENCES genres(id) ON DELETE RESTRICT,
    name varchar(100) NOT NULL,
    PRIMARY KEY (scenario_id, genre_id),
    CONSTRAINT ck_scenario_preferred_genre_name CHECK (btrim(name) <> '')
);
CREATE INDEX ix_scenario_preferred_genre ON scenario_preferred_genres(genre_id);
