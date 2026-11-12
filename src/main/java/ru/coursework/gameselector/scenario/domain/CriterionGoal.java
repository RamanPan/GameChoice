package ru.coursework.gameselector.scenario.domain;

import java.math.BigDecimal;

/** Canonical goal values in RUB, %, hours, 1..5, calendar year or GB; never normalized here. */
public record CriterionGoal(CriterionCode code, GoalType goalType, boolean enabled, int weight,
        BigDecimal target, BigDecimal min, BigDecimal max) { }
