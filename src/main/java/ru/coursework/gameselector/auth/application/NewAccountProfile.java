package ru.coursework.gameselector.auth.application;

import java.util.UUID;

/** Registration's port, implemented by profile without an auth -> profile dependency. */
public interface NewAccountProfile {
    void create(UUID userId, String displayName);
}
