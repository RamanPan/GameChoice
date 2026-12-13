package ru.coursework.gameselector.dto.response.scenario;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Содержит страницу кратких описаний сценариев пользователя. */
public record ScenarioPageResponse(List<Summary> content, int page, int size, long totalElements, int totalPages) {
    /** Описывает имя, версию и время создания и изменения сценария. */
    public record Summary(UUID id, String name, long version, Instant createdAt, Instant updatedAt) {}
}
