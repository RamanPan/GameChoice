package ru.coursework.gameselector.dto.response.scenario;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.model.scenario.CriterionGoal;

/** Показывает настройки сценария, масштабы целей и причины, мешающие запустить расчёт. */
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
    /** Дополняет цель масштабом нормирования, который может отсутствовать у некорректной цели. */
    public record CriterionResponse(CriterionGoal goal, BigDecimal scale) {}

    /** Фиксирует название и идентификатор жанра из сохранённого сценария. */
    public record GenreSnapshot(Long id, String name) {}

    /** Показывает число активных целей, требуемый минимум и ошибки, препятствующие расчёту. */
    public record Readiness(boolean ready, int activeCount, int minimumActive, Map<String, String> fieldErrors) {
        public Readiness {
            fieldErrors = Map.copyOf(fieldErrors);
        }
    }
}
