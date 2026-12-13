package ru.coursework.gameselector.dto.response.scenario;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ScenarioPageResponse(List<Summary> content, int page, int size, long totalElements, int totalPages) {
    public record Summary(UUID id, String name, long version, Instant createdAt, Instant updatedAt) {}
}
