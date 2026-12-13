package ru.coursework.gameselector.dto.view.selection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

public record SelectionHistoryView(List<HistoryRow> content, int page, int size, long totalElements, int totalPages) {
    public record HistoryRow(
            UUID id,
            UUID scenarioId,
            Instant date,
            String scenarioName,
            String winner,
            BigDecimal z,
            SelectionStatus status,
            boolean scenarioAvailable) {}
}
