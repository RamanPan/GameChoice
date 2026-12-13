package ru.coursework.gameselector.validation.scenario;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.exception.InvalidCriterionException;
import ru.coursework.gameselector.model.catalog.CatalogReferenceValues;
import ru.coursework.gameselector.model.scenario.CriterionGoal;
import ru.coursework.gameselector.repository.catalog.GenreRepository;

/** Проверяет согласованность целей, жанров и фильтров при сохранении сценария и перед расчётом. */
@Component
public class ScenarioValidator {
    public static final int MINIMUM_ACTIVE = 6;
    private final CriterionRules rules;
    private final GenreRepository genres;

    public ScenarioValidator(CriterionRules rules, GenreRepository genres) {
        this.rules = rules;
        this.genres = genres;
    }

    /**
     * Проверяет уникальность критериев, допустимость целей и наличие жанров в справочнике. Активная цель
     * {@code GENRE_MATCH} требует хотя бы одного предпочтительного жанра.
     *
     * @param goals все заданные цели, включая отключённые
     * @param preferred идентификаторы предпочтительных жанров
     * @param filters ограничения отбора игр
     * @param forCalculation при {@code true} дополнительно требует минимум шесть активных целей
     * @return ошибки по путям полей или пустая карта при успешной проверке
     */
    public Map<String, String> issues(
            List<CriterionGoal> goals, Set<Long> preferred, ScenarioFilters filters, boolean forCalculation) {
        Map<String, String> errors = new TreeMap<>();
        Set<CriterionCode> seen = EnumSet.noneOf(CriterionCode.class);
        for (int i = 0; i < goals.size(); i++) {
            CriterionGoal goal = goals.get(i);
            String path = "criteria[" + i + "]";
            try {
                rules.validate(goal);
            } catch (InvalidCriterionException invalid) {
                invalid.fieldErrors().forEach((key, value) -> errors.put(path + "." + key, value));
            }
            if (goal != null && goal.code() != null && !seen.add(goal.code())) {
                errors.put(path + ".code", "Duplicate criterion code");
            }
        }
        if (goals.size() > 8) {
            errors.put("criteria", "At most eight criteria");
        }
        if (goals.stream().anyMatch(goal -> goal.enabled() && goal.code() == CriterionCode.GENRE_MATCH)
                && preferred.isEmpty()) {
            errors.put("preferredGenreIds", "Enabled GENRE_MATCH requires preferred genres");
        }
        known(filters.allowedPlatforms(), CatalogReferenceValues.PLATFORMS, "filters.allowedPlatforms", errors);
        known(filters.allowedLanguages(), CatalogReferenceValues.LANGUAGES, "filters.allowedLanguages", errors);
        known(filters.allowedModes(), CatalogReferenceValues.MODES, "filters.allowedModes", errors);
        known(filters.allowedAgeRatings(), CatalogReferenceValues.AGE_RATINGS, "filters.allowedAgeRatings", errors);
        Set<Long> ids = new HashSet<>(preferred);
        ids.addAll(filters.excludedGenreIds());
        Set<Long> existing = new HashSet<>();
        if (!ids.isEmpty()) {
            genres.findAllById(ids).forEach(genre -> existing.add(genre.getId()));
        }
        if (!existing.containsAll(preferred)) {
            errors.put("preferredGenreIds", "Unknown genre identifier");
        }
        if (!existing.containsAll(filters.excludedGenreIds())) {
            errors.put("filters.excludedGenreIds", "Unknown genre identifier");
        }
        if (forCalculation && activeCount(goals) < MINIMUM_ACTIVE) {
            errors.put("criteria", "At least six active criteria are required for calculation");
        }
        return errors;
    }

    public int activeCount(List<CriterionGoal> goals) {
        return (int) goals.stream().filter(CriterionGoal::enabled).count();
    }

    public void requireValid(Map<String, String> errors) {
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid scenario settings", errors);
        }
    }

    public List<GenreEntity> preferredSnapshots(Set<Long> ids) {
        var resolved = genres.findAllById(ids);
        Set<Long> found = new HashSet<>();
        resolved.forEach(genre -> found.add(genre.getId()));
        requireValid(found.equals(ids) ? Map.of() : Map.of("preferredGenreIds", "Unknown genre identifier"));
        return resolved;
    }

    private void known(Set<String> actual, Set<String> allowed, String field, Map<String, String> errors) {
        if (!allowed.containsAll(actual)) {
            errors.put(field, "Unsupported reference value");
        }
    }
}
