package ru.coursework.gameselector.client.python;

import java.util.*;
import ru.coursework.gameselector.enums.scenario.CriterionCode;

public record EngineResult(
        Status status, Long selectedGameId, List<Item> ranking, Integer excludedCount, String error) {
    public enum Status {
        SUCCESS,
        NO_ALTERNATIVES,
        ERROR
    }

    public EngineResult {
        ranking = ranking == null ? null : List.copyOf(ranking);
    }

    public record Item(
            Long gameId,
            Double maxDeviation,
            Double sumDeviation,
            Map<CriterionCode, Deviation> deviationsByCriterion) {
        public Item {
            deviationsByCriterion = deviationsByCriterion == null ? null : Map.copyOf(deviationsByCriterion);
        }
    }

    public record Deviation(
            Double actual, Double rawDeviation, Double scale, Integer weight, Double weightedDeviation) {}
}
