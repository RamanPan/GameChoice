package ru.coursework.gameselector.service.scenario;

import java.math.BigDecimal;
import ru.coursework.gameselector.model.scenario.CriterionGoal;
import ru.coursework.gameselector.validation.scenario.CriterionRules;

/** Scales are positive and depend exclusively on this scenario's goal, never candidates. */
public final class CriterionScalePolicy {
    private final CriterionRules rules;

    public CriterionScalePolicy(CriterionRules rules) {
        this.rules = rules;
    }

    public BigDecimal scale(CriterionGoal goal) {
        rules.validate(goal);
        return switch (goal.code()) {
            case PRICE_RUB, DISK_GB -> goal.target();
            case PLAYER_RATING, CRITIC_RATING, GENRE_MATCH -> BigDecimal.valueOf(100);
            case MAIN_STORY_HOURS -> BigDecimal.ONE.max(goal.max().subtract(goal.min()));
            case DIFFICULTY -> BigDecimal.valueOf(4);
            case RELEASE_YEAR -> BigDecimal.TEN;
        };
    }
}
