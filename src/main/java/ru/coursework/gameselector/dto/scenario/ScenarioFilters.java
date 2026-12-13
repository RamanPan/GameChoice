package ru.coursework.gameselector.dto.scenario;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;
import ru.coursework.gameselector.json.catalog.CatalogLongDeserializer;

/**
 * Задаёт обязательные ограничения отбора. Пустое множество отключает соответствующий фильтр. Наборы
 * неизменяемы и сохраняются в JSONB.
 */
public record ScenarioFilters(
        @Size(max = 32) Set<@NotNull String> allowedPlatforms,
        @Size(max = 200) Set<@NotNull String> allowedLanguages,
        @Size(max = 32) Set<@NotNull String> allowedModes,
        @Size(max = 32) Set<@NotNull String> allowedAgeRatings,
        @Size(max = 100) @JsonDeserialize(contentUsing = CatalogLongDeserializer.class)
                Set<@NotNull @Positive Long> excludedGenreIds) {
    public ScenarioFilters {
        allowedPlatforms = copy(allowedPlatforms);
        allowedLanguages = copy(allowedLanguages);
        allowedModes = copy(allowedModes);
        allowedAgeRatings = copy(allowedAgeRatings);
        excludedGenreIds = copy(excludedGenreIds);
    }

    private static <T> Set<T> copy(Set<T> values) {
        return values == null ? Set.of() : Set.copyOf(values);
    }

    public static ScenarioFilters empty() {
        return new ScenarioFilters(null, null, null, null, null);
    }
}
