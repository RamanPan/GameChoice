package ru.coursework.gameselector.scenario.application;

import java.util.List;
import java.util.UUID;

/** Immutable settings for the future calculation boundary. Contains only active goals with validated scales. */
public record PreparedScenario(UUID id, long version, String name,
        List<ScenarioResponse.CriterionResponse> criteria,
        List<ScenarioResponse.GenreSnapshot> preferredGenres, ScenarioFilters filters) {
    public PreparedScenario { criteria = List.copyOf(criteria); preferredGenres = List.copyOf(preferredGenres); }
}
