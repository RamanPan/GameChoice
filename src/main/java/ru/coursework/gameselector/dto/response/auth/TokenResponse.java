package ru.coursework.gameselector.dto.response.auth;

import java.time.Instant;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, Instant expiresAt) {
    @Override
    public String toString() {
        return "TokenResponse[redacted]";
    }
}
