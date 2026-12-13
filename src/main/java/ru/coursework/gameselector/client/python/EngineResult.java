package ru.coursework.gameselector.client.python;

import java.util.*;
import ru.coursework.gameselector.enums.scenario.CriterionCode;

/** Ответ расчётного модуля с победителем, рейтингом и отклонениями по каждому критерию. */
public record EngineResult(
        Status status, Long selectedGameId, List<Item> ranking, Integer excludedCount, String error) {
    /** Различает успешный расчёт, отсутствие кандидатов и ошибку модуля. */
    public enum Status {
        SUCCESS,
        NO_ALTERNATIVES,
        ERROR
    }

    public EngineResult {
        ranking = ranking == null ? null : List.copyOf(ranking);
    }

    /** Описывает одну игру в рейтинге с максимумом и суммой взвешенных отклонений. */
    public record Item(
            Long gameId,
            Double maxDeviation,
            Double sumDeviation,
            Map<CriterionCode, Deviation> deviationsByCriterion) {
        public Item {
            deviationsByCriterion = deviationsByCriterion == null ? null : Map.copyOf(deviationsByCriterion);
        }
    }

    /** Показывает переход от фактического значения через исходное отклонение к взвешенному. */
    public record Deviation(
            Double actual, Double rawDeviation, Double scale, Integer weight, Double weightedDeviation) {}
}
