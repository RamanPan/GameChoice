package ru.coursework.gameselector.enums.scenario;

/** Связывает каждый критерий подбора с допустимым типом цели. */
public enum CriterionCode {
    PRICE_RUB(GoalType.UPPER),
    PLAYER_RATING(GoalType.LOWER),
    CRITIC_RATING(GoalType.LOWER),
    MAIN_STORY_HOURS(GoalType.RANGE),
    GENRE_MATCH(GoalType.LOWER),
    DIFFICULTY(GoalType.EXACT),
    RELEASE_YEAR(GoalType.LOWER),
    DISK_GB(GoalType.UPPER);

    private final GoalType goalType;

    CriterionCode(GoalType goalType) {
        this.goalType = goalType;
    }

    public GoalType goalType() {
        return goalType;
    }
}
