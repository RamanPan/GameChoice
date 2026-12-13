package ru.coursework.gameselector.validation.catalog;

import java.time.Clock;
import java.time.Year;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.dto.request.catalog.GameWriteRequest;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.model.catalog.CatalogReferenceValues;

/** Проверяет взаимосвязанные поля карточки игры до изменения данных каталога. */
@Component
public class GameCatalogRules {
    private final Clock clock;

    public GameCatalogRules(Clock clock) {
        this.clock = clock;
    }

    public void validate(GameWriteRequest request) {
        Map<String, String> errors = new TreeMap<>();
        if (request.getReleaseYear() > Year.now(clock).getValue() + 1) {
            errors.put("releaseYear", "Release year must not exceed the next calendar year");
        }
        if (request.getCriticRating() == null) {
            if (request.getCriticRatingSource() != null || request.getCriticRatingUpdatedAt() != null) {
                errors.put("criticRating", "Unknown rating must have null source and update date");
            }
        } else {
            if (request.getCriticRatingSource() == null || request.getCriticRatingSource().isBlank()) {
                errors.put("criticRatingSource", "Known rating requires a source");
            }
            if (request.getCriticRatingUpdatedAt() == null) {
                errors.put("criticRatingUpdatedAt", "Known rating requires an update date");
            }
        }
        if (!CatalogReferenceValues.LANGUAGES.containsAll(request.getLanguages())) {
            errors.put("languages", "Unknown ISO 639-1 language code");
        }
        if (!CatalogReferenceValues.PLATFORMS.containsAll(request.getPlatforms())) {
            errors.put("platforms", "Unknown platform code");
        }
        if (!CatalogReferenceValues.MODES.containsAll(request.getModes())) {
            errors.put("modes", "Unknown game mode");
        }
        if (request.getAgeRating() != null && !CatalogReferenceValues.AGE_RATINGS.contains(request.getAgeRating())) {
            errors.put("ageRating", "Unknown age rating");
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid game fields", errors);
        }
    }
}
