package ru.coursework.gameselector.client.python;

import java.math.BigDecimal;
import java.util.*;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;

public record EngineRequest(
        int schemaVersion, UUID scenarioId, List<Goal> criterionGoals, List<Candidate> candidates, int excludedCount) {
    public EngineRequest {
        criterionGoals = List.copyOf(criterionGoals);
        candidates = List.copyOf(candidates);
    }

    public record Goal(
            CriterionCode code,
            GoalType goalType,
            BigDecimal target,
            BigDecimal min,
            BigDecimal max,
            int weight,
            BigDecimal scale) {}

    public record Candidate(long gameId, Map<CriterionCode, BigDecimal> values) {
        public Candidate {
            values = Map.copyOf(values);
        }
    }
}
