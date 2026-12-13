package ru.coursework.gameselector.dto.response;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        String errorCode, String message, Instant timestamp, String path, Map<String, String> fieldErrors) {}
