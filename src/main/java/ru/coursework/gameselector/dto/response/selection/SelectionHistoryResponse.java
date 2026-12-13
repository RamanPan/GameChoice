package ru.coursework.gameselector.dto.response.selection;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

/** Объединяет краткие итоги расчётов владельца и сведения о страницах истории. */
public record SelectionHistoryResponse(List<Summary> content, int page, int size, long totalElements, int totalPages) {
    /** Содержит краткий итог одного подбора для списка расчётов. */
    public record Summary(
            UUID id,
            UUID scenarioId,
            Instant calculatedAt,
            SelectionStatus status,
            Long selectedGameId,
            int excludedCount) {}
}
