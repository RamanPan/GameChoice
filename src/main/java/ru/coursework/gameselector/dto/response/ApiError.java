package ru.coursework.gameselector.dto.response;

import java.time.Instant;
import java.util.Map;

/** Описывает ошибку API с кодом, временем, путём запроса и замечаниями к отдельным полям. */
public record ApiError(
        String errorCode, String message, Instant timestamp, String path, Map<String, String> fieldErrors) {}
