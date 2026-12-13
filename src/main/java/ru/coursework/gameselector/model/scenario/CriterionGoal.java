package ru.coursework.gameselector.model.scenario;

import java.math.BigDecimal;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;

/** Описывает цель в исходных единицах критерия до нормирования, например в рублях, часах или гигабайтах. */
public record CriterionGoal(
        CriterionCode code,
        GoalType goalType,
        boolean enabled,
        int weight,
        BigDecimal target,
        BigDecimal min,
        BigDecimal max) {}
