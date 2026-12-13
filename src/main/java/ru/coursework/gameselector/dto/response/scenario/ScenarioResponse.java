package ru.coursework.gameselector.dto.response.scenario;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.model.scenario.CriterionGoal;

public record ScenarioResponse(
        UUID id,
        String name,
        long version,
        Instant createdAt,
        Instant updatedAt,
        List<CriterionResponse> criteria,
        List<GenreSnapshot> preferredGenres,
        ScenarioFilters filters,
        Readiness readiness) {
    public record CriterionResponse(CriterionGoal goal, BigDecimal scale) {}

    public record GenreSnapshot(Long id, String name) {}

    public record Readiness(boolean ready, int activeCount, int minimumActive, Map<String, String> fieldErrors) {
        public Readiness {
            fieldErrors = Map.copyOf(fieldErrors);
        }
    }
}
