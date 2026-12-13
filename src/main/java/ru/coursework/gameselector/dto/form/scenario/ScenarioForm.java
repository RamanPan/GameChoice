package ru.coursework.gameselector.dto.form.scenario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;

/**
 * Хранит данные формы сценария. Сервер назначает коды и направления критериев независимо от параметров
 * формы.
 */
public class ScenarioForm {
    @Getter
    @Setter
    @NotBlank
    @Size(max = 200)
    private String name;

    @Getter @Setter @PositiveOrZero private Long version;

    @Getter
    @Valid
    @Size(min = 8, max = 8)
    private final List<Row> rows = new ArrayList<>();

    @Getter
    @Setter
    @Size(max = 100)
    private Set<@NotNull @Positive Long> preferredGenreIds = new HashSet<>();

    @Getter
    @Setter
    @Size(max = 100)
    private Set<@NotNull @Positive Long> excludedGenreIds = new HashSet<>();

    @Getter
    @Setter
    @Size(max = 32)
    private Set<@NotBlank @Size(max = 32) String> allowedPlatforms = new HashSet<>();

    @Getter
    @Setter
    @Size(max = 200)
    private Set<@NotBlank @Size(max = 32) String> allowedLanguages = new HashSet<>();

    @Getter
    @Setter
    @Size(max = 32)
    private Set<@NotBlank @Size(max = 32) String> allowedModes = new HashSet<>();

    @Getter
    @Setter
    @Size(max = 32)
    private Set<@NotBlank @Size(max = 32) String> allowedAgeRatings = new HashSet<>();

    public ScenarioForm() {
        for (var code : CriterionCode.values()) {
            rows.add(new Row(code));
        }
    }

    /** Хранит параметры одной строки редактора критериев. */
    public static class Row {
        @Getter private final CriterionCode code;
        @Getter @Setter private boolean enabled = true;

        @Getter
        @Setter
        @NotNull
        @Min(1)
        @Max(5)
        private Integer weight = 1;

        @Getter @Setter private BigDecimal target, min, max;

        Row(CriterionCode code) {
            this.code = code;
        }

        public boolean isRange() {
            return code.goalType() == GoalType.RANGE;
        }

        public boolean isIntegerTarget() {
            return code == CriterionCode.DIFFICULTY || code == CriterionCode.RELEASE_YEAR;
        }

        public boolean isConfigured() {
            return enabled || target != null || min != null || max != null || (weight != null && weight != 1);
        }

        public String getLabel() {
            return label(code);
        }

        public static String label(CriterionCode code) {
            return switch (code) {
                case PRICE_RUB -> "Цена — не дороже B рублей (B > 0)";
                case PLAYER_RATING -> "Отзывы игроков — не ниже R %";
                case CRITIC_RATING -> "Оценка критиков — не ниже C из 100";
                case MAIN_STORY_HOURS -> "Основное прохождение — от Lmin до Lmax часов";
                case GENRE_MATCH -> "Соответствие выбранным жанрам — не ниже G %";
                case DIFFICULTY -> "Сложность — желательно D из 5";
                case RELEASE_YEAR -> "Год выпуска — не ранее Y";
                case DISK_GB -> "Место на диске — не более H ГБ (H > 0)";
            };
        }

        public String getMinimum() {
            return switch (code) {
                case PRICE_RUB, DISK_GB -> "0.000001";
                case DIFFICULTY -> "1";
                case RELEASE_YEAR -> "1950";
                default -> "0";
            };
        }

        public String getMaximum() {
            return switch (code) {
                case PLAYER_RATING, CRITIC_RATING, GENRE_MATCH -> "100";
                case DIFFICULTY -> "5";
                default -> null;
            };
        }
    }
}
