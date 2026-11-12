--liquibase formatted sql
--changeset gameselector:001-identity

CREATE TABLE users (
    id uuid PRIMARY KEY,
    normalized_email varchar(320) NOT NULL,
    password_hash varchar(60) NOT NULL,
    enabled boolean NOT NULL DEFAULT true,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email UNIQUE (normalized_email),
    CONSTRAINT ck_users_email CHECK (
        normalized_email = lower(btrim(normalized_email)) AND normalized_email <> ''),
    CONSTRAINT ck_users_password_hash CHECK (
        password_hash ~ '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$')
);

CREATE TABLE roles (
    code varchar(16) PRIMARY KEY,
    CONSTRAINT ck_roles_code CHECK (code IN ('USER', 'ADMIN'))
);
INSERT INTO roles(code) VALUES ('USER'), ('ADMIN');

CREATE TABLE user_roles (
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_code varchar(16) NOT NULL REFERENCES roles(code) ON DELETE RESTRICT,
    PRIMARY KEY (user_id, role_code)
);
CREATE INDEX ix_user_roles_role ON user_roles(role_code);

CREATE TABLE user_profiles (
    user_id uuid PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    display_name varchar(100) NOT NULL,
    preferred_languages jsonb NOT NULL DEFAULT '[]'::jsonb,
    preferred_platforms jsonb NOT NULL DEFAULT '[]'::jsonb,
    computer_characteristics jsonb NOT NULL DEFAULT '{}'::jsonb,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_profile_name CHECK (btrim(display_name) <> ''),
    CONSTRAINT ck_profile_json CHECK (
        jsonb_typeof(preferred_languages) = 'array'
        AND jsonb_typeof(preferred_platforms) = 'array'
        AND jsonb_typeof(computer_characteristics) = 'object')
);
