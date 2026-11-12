package ru.coursework.gameselector.shared.web;

import java.time.Instant;
import java.util.Map;

public record ApiError(String errorCode, String message, Instant timestamp,
        String path, Map<String, String> fieldErrors) {
}
