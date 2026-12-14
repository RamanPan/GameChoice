package ru.coursework.gameselector.service.selection;

import java.math.*;
import java.util.*;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.client.python.EngineRequest;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.service.scenario.PreparedScenario;

/** Отбирает игры по фильтрам и активным критериям сценария. Изменения профиля не влияют на условия отбора. */
@Component
public class SelectionFilter {
    /** Перечисляет все выявленные причины исключения конкретной игры. */
    public record Exclusion(long gameId, String title, List<String> reasons) {}

    /** Разделяет обработанный каталог на кандидатов для ранжирования и исключённые игры. */
    public record Evaluated(List<EngineRequest.Candidate> candidates, List<Exclusion> excluded) {}

    /**
     * Проверяет обязательные фильтры и наличие значений всех активных критериев. Для жанрового
     * соответствия вычисляет долю жанров игры, выбранных пользователем. Если жанры игры
     * неизвестны, значение критерия отсутствует.
     *
     * @param scenario проверенные условия отбора и активные цели
     * @param catalog игры на момент подготовки расчёта
     * @return кандидаты с исходными значениями критериев и исключённые игры со всеми причинами отказа
     * @throws IllegalArgumentException если включена оценка жанров без списка предпочтений
     */
    public Evaluated evaluate(PreparedScenario scenario, List<GameResponse> catalog) {
        var candidates = new ArrayList<EngineRequest.Candidate>();
        var excluded = new ArrayList<Exclusion>();
        var filters = scenario.filters();
        Set<Long> preferred = new HashSet<>();
        scenario.preferredGenres().forEach(genre -> preferred.add(genre.id()));
        for (var game : catalog) {
            List<String> reasons = new ArrayList<>();
            mismatch(filters.allowedPlatforms(), game.platforms(), "PLATFORM_MISMATCH", reasons);
            mismatch(filters.allowedLanguages(), game.languages(), "LANGUAGE_MISMATCH", reasons);
            mismatch(filters.allowedModes(), game.modes(), "MODE_MISMATCH", reasons);
            if (!filters.allowedAgeRatings().isEmpty()
                    && (game.ageRating() == null || !filters.allowedAgeRatings().contains(game.ageRating()))) {
                reasons.add("AGE_RATING_MISMATCH");
            }
            Set<Long> genres = new HashSet<>();
            game.genres().forEach(genre -> genres.add(genre.id()));
            if (!Collections.disjoint(genres, filters.excludedGenreIds())) {
                reasons.add("EXCLUDED_GENRE");
            }
            Map<CriterionCode, BigDecimal> values = new EnumMap<>(CriterionCode.class);
            for (var criterion : scenario.criteria()) {
                var code = criterion.goal().code();
                BigDecimal value =
                        switch (code) {
                            case PRICE_RUB -> game.priceRub();
                            case PLAYER_RATING -> decimal(game.playerRating());
                            case CRITIC_RATING -> decimal(game.criticRating());
                            case MAIN_STORY_HOURS -> game.mainStoryHours();
                            case DIFFICULTY -> decimal(game.difficulty());
                            case RELEASE_YEAR -> BigDecimal.valueOf(game.releaseYear());
                            case DISK_GB -> game.diskGb();
                            case GENRE_MATCH -> {
                                if (preferred.isEmpty()) {
                                    throw new IllegalArgumentException("Genre preferences required");
                                }
                                if (genres.isEmpty()) {
                                    yield null;
                                }
                                long count = genres.stream().filter(preferred::contains).count();
                                yield BigDecimal.valueOf(count * 100)
                                        .divide(BigDecimal.valueOf(genres.size()), MathContext.DECIMAL128);
                            }
                        };
                if (value == null) {
                    reasons.add("MISSING_" + code.name());
                } else if (!Double.isFinite(value.doubleValue())) {
                    reasons.add("INVALID_" + code.name());
                } else {
                    values.put(code, value);
                }
            }
            if (reasons.isEmpty()) {
                candidates.add(new EngineRequest.Candidate(game.id(), values));
            } else {
                excluded.add(new Exclusion(game.id(), game.title(), List.copyOf(reasons)));
            }
        }
        return new Evaluated(List.copyOf(candidates), List.copyOf(excluded));
    }

    private BigDecimal decimal(Integer value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private void mismatch(Set<String> allowed, List<String> actual, String reason, List<String> reasons) {
        if (!allowed.isEmpty() && Collections.disjoint(allowed, actual)) {
            reasons.add(reason);
        }
    }
}
