package ru.coursework.gameselector.scenario.application;

import java.util.List;
import java.util.Set;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ru.coursework.gameselector.catalog.application.json.CatalogLongDeserializer;

public record ScenarioCreateRequest(@NotBlank @Size(max = 200) String name,
        @Size(max = 8) List<@NotNull @Valid ScenarioCriterionRequest> criteria,
        @Size(max = 100) @JsonDeserialize(contentUsing = CatalogLongDeserializer.class) Set<@NotNull @Positive Long> preferredGenreIds,
        @Valid ScenarioFilters filters) {
    public ScenarioCreateRequest {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
        preferredGenreIds = preferredGenreIds == null ? Set.of() : Set.copyOf(preferredGenreIds);
        filters = filters == null ? ScenarioFilters.empty() : filters;
    }
}
