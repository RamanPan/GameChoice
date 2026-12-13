package ru.coursework.gameselector.client.python;

import java.math.BigDecimal;
import java.util.*;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;

/** Входные данные алгоритма Чебышёва после фильтрации каталога и вычисления масштабов в Java. */
public record EngineRequest(
        int schemaVersion, UUID scenarioId, List<Goal> criterionGoals, List<Candidate> candidates, int excludedCount) {
    public EngineRequest {
        criterionGoals = List.copyOf(criterionGoals);
        candidates = List.copyOf(candidates);
    }

    /** Передаёт тип цели, её границы или целевое значение, вес и делитель для нормирования. */
    public record Goal(
            CriterionCode code,
            GoalType goalType,
            BigDecimal target,
            BigDecimal min,
            BigDecimal max,
            int weight,
            BigDecimal scale) {}

    /** Содержит значения всех активных критериев одной допущенной игры. */
    public record Candidate(long gameId, Map<CriterionCode, BigDecimal> values) {
        public Candidate {
            values = Map.copyOf(values);
        }
    }
}
