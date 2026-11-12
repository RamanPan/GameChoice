package ru.coursework.gameselector.selection.application;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import ru.coursework.gameselector.selection.domain.SelectionStatus;
public record SelectionResponse(UUID id, UUID scenarioId, Instant calculatedAt, SelectionStatus status,
        Long selectedGameId, JsonNode winner, int excludedCount, Map<String, Long> reasonCounts,
        JsonNode exclusions, JsonNode snapshot, List<Alternative> ranking) {
    public record Alternative(int rank, long gameId, JsonNode game, BigDecimal maxDeviation,
            BigDecimal sumDeviation, List<String> limitingCriteria, JsonNode actualValues, JsonNode deviationsByCriterion) { }
}
