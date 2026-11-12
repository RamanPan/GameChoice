package ru.coursework.gameselector.scenario.application;

import java.util.Set;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.coursework.gameselector.catalog.application.json.CatalogLongDeserializer;

/** Empty sets disable categories. This immutable value is stored in JSONB and exported verbatim. */
public record ScenarioFilters(
        @Size(max = 32) Set<@NotNull String> allowedPlatforms,
        @Size(max = 200) Set<@NotNull String> allowedLanguages,
        @Size(max = 32) Set<@NotNull String> allowedModes,
        @Size(max = 32) Set<@NotNull String> allowedAgeRatings,
        @Size(max = 100) @JsonDeserialize(contentUsing = CatalogLongDeserializer.class) Set<@NotNull @Positive Long> excludedGenreIds) {
    public ScenarioFilters {
        allowedPlatforms = copy(allowedPlatforms);
        allowedLanguages = copy(allowedLanguages);
        allowedModes = copy(allowedModes);
        allowedAgeRatings = copy(allowedAgeRatings);
        excludedGenreIds = copy(excludedGenreIds);
    }
    private static <T> Set<T> copy(Set<T> values) { return values == null ? Set.of() : Set.copyOf(values); }
    public static ScenarioFilters empty() { return new ScenarioFilters(null, null, null, null, null); }
}
