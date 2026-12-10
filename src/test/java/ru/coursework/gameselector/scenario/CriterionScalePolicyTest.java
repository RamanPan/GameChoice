package ru.coursework.gameselector.scenario;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;
import ru.coursework.gameselector.exception.InvalidCriterionException;
import ru.coursework.gameselector.model.scenario.CriterionGoal;
import ru.coursework.gameselector.service.scenario.CriterionScalePolicy;
import ru.coursework.gameselector.validation.scenario.CriterionRules;

class CriterionScalePolicyTest {
    private final CriterionRules rules =
            new CriterionRules(Clock.fixed(Instant.parse("2026-11-12T00:00:00Z"), ZoneOffset.UTC));
    private final CriterionScalePolicy scales = new CriterionScalePolicy(rules);

    static BigDecimal n(String value) {
        return value == null ? null : new BigDecimal(value);
    }

    static CriterionGoal goal(CriterionCode code, String target, String min, String max) {
        return new CriterionGoal(code, code.goalType(), true, 3, n(target), n(min), n(max));
    }

    @ParameterizedTest
    @CsvSource({
        "PRICE_RUB,2500,2500",
        "PLAYER_RATING,80,100",
        "CRITIC_RATING,85,100",
        "GENRE_MATCH,75,100",
        "DIFFICULTY,3,4",
        "RELEASE_YEAR,2020,10",
        "DISK_GB,120,120"
    })
    void scalarScalesAreFixedByGoalNotCatalog(CriterionCode code, String target, String expected) {
        assertThat(scales.scale(goal(code, target, null, null))).isEqualByComparingTo(expected);
    }

    @Test
    void rangeZeroWidthAndNarrowRangeHaveScaleOne() {
        assertThat(scales.scale(goal(CriterionCode.MAIN_STORY_HOURS, null, "10", "10"))).isEqualByComparingTo("1");
        assertThat(scales.scale(goal(CriterionCode.MAIN_STORY_HOURS, null, "10", "10.5"))).isEqualByComparingTo("1");
        assertThat(scales.scale(goal(CriterionCode.MAIN_STORY_HOURS, null, "10", "30"))).isEqualByComparingTo("20");
    }

    @Test
    void extremeExponentCannotOverflowPrecisionLimit() {
        assertThatThrownBy(() -> scales.scale(goal(CriterionCode.PRICE_RUB, "1e2147483647", null, null)))
                .isInstanceOf(InvalidCriterionException.class);
        assertThatThrownBy(() -> scales.scale(goal(CriterionCode.PRICE_RUB, "100e2147483647", null, null)))
                .isInstanceOf(InvalidCriterionException.class);
        assertThatThrownBy(() -> scales.scale(goal(CriterionCode.RELEASE_YEAR, "100e2147483647", null, null)))
                .isInstanceOf(InvalidCriterionException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "PRICE_RUB,0",
        "PRICE_RUB,-1",
        "DISK_GB,0",
        "DISK_GB,-1",
        "PLAYER_RATING,101",
        "CRITIC_RATING,-1",
        "GENRE_MATCH,101",
        "DIFFICULTY,1.5",
        "DIFFICULTY,6",
        "RELEASE_YEAR,2020.5",
        "RELEASE_YEAR,2028"
    })
    void invalidValuesCannotReachScales(CriterionCode code, String target) {
        assertThatThrownBy(() -> scales.scale(goal(code, target, null, null)))
                .isInstanceOf(InvalidCriterionException.class);
    }

    @Test
    void rejectsWrongDirectionShapeBoundsPrecisionAndWeightEvenWhenDisabled() {
        var invalid =
                java.util.List.of(
                        new CriterionGoal(CriterionCode.PRICE_RUB, GoalType.LOWER, true, 1, n("10"), null, null),
                        goal(CriterionCode.PRICE_RUB, "10", "1", "2"),
                        goal(CriterionCode.MAIN_STORY_HOURS, "10", "1", "2"),
                        goal(CriterionCode.MAIN_STORY_HOURS, null, "2", "1"),
                        goal(CriterionCode.MAIN_STORY_HOURS, null, "-1", "2"),
                        goal(CriterionCode.PRICE_RUB, "0.0000001", null, null),
                        new CriterionGoal(CriterionCode.DISK_GB, GoalType.UPPER, false, 0, n("10"), null, null));
        invalid.forEach(
                value -> assertThatThrownBy(() -> rules.validate(value)).isInstanceOf(InvalidCriterionException.class));
    }
}
