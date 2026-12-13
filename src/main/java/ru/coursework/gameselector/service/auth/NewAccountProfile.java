package ru.coursework.gameselector.service.auth;

import java.util.UUID;

/**
 * Позволяет службе регистрации создать профиль через интерфейс, реализацию которого предоставляет модуль
 * профилей.
 */
public interface NewAccountProfile {
    void create(UUID userId, String displayName);
}
