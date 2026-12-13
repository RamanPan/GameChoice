package ru.coursework.gameselector.validation.scenario;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Year;
import java.util.Map;
import java.util.TreeMap;
import ru.coursework.gameselector.enums.scenario.GoalType;
import ru.coursework.gameselector.exception.InvalidCriterionException;
import ru.coursework.gameselector.model.scenario.CriterionGoal;

/** Проверяет направление, вес и допустимые значения каждой заданной цели, включая отключённые критерии. */
public final class CriterionRules {
    private final Clock clock;

    public CriterionRules(Clock clock) {
        this.clock = clock;
    }

    /**
     * Проверяет соответствие типа цели критерию, вес от 1 до 5 и точность чисел. Для длительности
     * проверяет обе границы интервала, для остальных критериев — одно целевое значение.
     *
     * @param goal проверяемая цель
     * @throws InvalidCriterionException если цель отсутствует или нарушены правила заполнения её полей
     */
    public void validate(CriterionGoal goal) {
        Map<String, String> errors = new TreeMap<>();
        if (goal == null) {
            throw new InvalidCriterionException(Map.of("criterion", "Criterion is required"));
        }
        if (goal.code() == null) {
            errors.put("code", "Criterion code is required");
        }
        if (goal.code() != null && goal.goalType() != goal.code().goalType()) {
            errors.put("goalType", "Fixed goal type is " + goal.code().goalType());
        }
        if (goal.weight() < 1 || goal.weight() > 5) {
            errors.put("weight", "Weight must be 1..5");
        }
        precision(goal.target(), "target", errors);
        precision(goal.min(), "min", errors);
        precision(goal.max(), "max", errors);
        if (goal.code() != null && goal.code().goalType() == GoalType.RANGE) {
            if (goal.target() != null || goal.min() == null || goal.max() == null) {
                errors.put("target", "RANGE requires only min and max");
            } else if (goal.min().signum() < 0 || goal.min().compareTo(goal.max()) > 0) {
                errors.put("min", "Hours require 0 <= min <= max");
            }
        } else if (goal.target() == null || goal.min() != null || goal.max() != null) {
            errors.put("target", "Scalar goal requires only target");
        } else if (goal.code() != null) {
            BigDecimal target = goal.target();
            switch (goal.code()) {
                case PRICE_RUB, DISK_GB -> {
                    if (target.signum() <= 0) {
                        errors.put("target", "Budget or disk limit must be positive");
                    }
                }
                case PLAYER_RATING, CRITIC_RATING, GENRE_MATCH -> {
                    if (target.signum() < 0 || target.compareTo(BigDecimal.valueOf(100)) > 0) {
                        errors.put("target", "Threshold must be 0..100");
                    }
                }
                case DIFFICULTY -> integerRange(target, 1, 5, errors);
                case RELEASE_YEAR -> integerRange(target, 1950, Year.now(clock).getValue() + 1, errors);
                case MAIN_STORY_HOURS -> throw new IllegalStateException("Range already handled");
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidCriterionException(errors);
        }
    }

    private void integerRange(BigDecimal target, int min, int max, Map<String, String> errors) {
        if (target.compareTo(BigDecimal.valueOf(min)) < 0
                || target.compareTo(BigDecimal.valueOf(max)) > 0
                || target.stripTrailingZeros().scale() > 0) {
            errors.put("target", "An integer in " + min + ".." + max + " is required");
        }
    }

    private void precision(BigDecimal value, String field, Map<String, String> errors) {
        if (value != null) {
            // Check before stripping: trailing zeros at an extreme exponent can underflow scale.
            if ((long) value.precision() - value.scale() > 12 || value.stripTrailingZeros().scale() > 6) {
                errors.put(field, "At most 12 integer and 6 fractional digits");
            }
        }
    }
}
