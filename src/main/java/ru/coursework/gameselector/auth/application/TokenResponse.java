package ru.coursework.gameselector.auth.application;

import java.time.Instant;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, Instant expiresAt) {
    @Override public String toString() { return "TokenResponse[redacted]"; }
}
