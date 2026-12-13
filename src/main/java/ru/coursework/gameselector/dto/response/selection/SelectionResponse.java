package ru.coursework.gameselector.dto.response.selection;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

/** Содержит сохранённый результат подбора с рейтингом, снимком условий и статистикой исключения игр. */
public record SelectionResponse(
        UUID id,
        UUID scenarioId,
        Instant calculatedAt,
        SelectionStatus status,
        Long selectedGameId,
        JsonNode winner,
        int excludedCount,
        Map<String, Long> reasonCounts,
        JsonNode exclusions,
        JsonNode snapshot,
        List<Alternative> ranking) {
    /** Представляет место игры в рейтинге и критерии с максимальным взвешенным отклонением. */
    public record Alternative(
            int rank,
            long gameId,
            JsonNode game,
            BigDecimal maxDeviation,
            BigDecimal sumDeviation,
            List<String> limitingCriteria,
            JsonNode actualValues,
            JsonNode deviationsByCriterion) {}
}
