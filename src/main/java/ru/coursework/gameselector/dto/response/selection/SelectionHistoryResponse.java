package ru.coursework.gameselector.dto.response.selection;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

public record SelectionHistoryResponse(List<Summary> content, int page, int size, long totalElements, int totalPages) {
    public record Summary(
            UUID id,
            UUID scenarioId,
            Instant calculatedAt,
            SelectionStatus status,
            Long selectedGameId,
            int excludedCount) {}
}
