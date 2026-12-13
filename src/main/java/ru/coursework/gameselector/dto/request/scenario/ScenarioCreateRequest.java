package ru.coursework.gameselector.dto.request.scenario;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Set;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.json.catalog.CatalogLongDeserializer;

/** Задаёт имя, критерии, предпочтительные жанры и фильтры нового сценария. */
public record ScenarioCreateRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 8) List<@NotNull @Valid ScenarioCriterionRequest> criteria,
        @Size(max = 100) @JsonDeserialize(contentUsing = CatalogLongDeserializer.class)
                Set<@NotNull @Positive Long> preferredGenreIds,
        @Valid ScenarioFilters filters) {
    public ScenarioCreateRequest {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
        preferredGenreIds = preferredGenreIds == null ? Set.of() : Set.copyOf(preferredGenreIds);
        filters = filters == null ? ScenarioFilters.empty() : filters;
    }
}
