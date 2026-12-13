package ru.coursework.gameselector.dto.response.auth;

import java.time.Instant;

/** Возвращает токен доступа и сведения о сроке его действия. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn, Instant expiresAt) {
    @Override
    public String toString() {
        return "TokenResponse[redacted]";
    }
}
