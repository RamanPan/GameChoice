package ru.coursework.gameselector.model.scenario;

import java.math.BigDecimal;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;

/** Canonical goal values in RUB, %, hours, 1..5, calendar year or GB; never normalized here. */
public record CriterionGoal(
        CriterionCode code,
        GoalType goalType,
        boolean enabled,
        int weight,
        BigDecimal target,
        BigDecimal min,
        BigDecimal max) {}
