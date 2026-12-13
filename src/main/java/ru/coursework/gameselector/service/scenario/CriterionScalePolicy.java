package ru.coursework.gameselector.service.scenario;

import java.math.BigDecimal;
import ru.coursework.gameselector.model.scenario.CriterionGoal;
import ru.coursework.gameselector.validation.scenario.CriterionRules;

/** Определяет положительный масштаб нормирования по цели сценария. Состав каталога на масштаб не влияет. */
public final class CriterionScalePolicy {
    private final CriterionRules rules;

    public CriterionScalePolicy(CriterionRules rules) {
        this.rules = rules;
    }

    /**
     * Определяет делитель для нормирования отклонения. Для цены и диска использует заданный лимит, для
     * рейтингов и жанров — 100, для сложности — 4, для года выпуска — 10. Для длительности берёт ширину
     * интервала, но не менее одного часа, в том числе при совпадении границ.
     *
     * @param goal цель в исходных единицах критерия
     * @return положительный масштаб, общий для всех игр сценария
     */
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
