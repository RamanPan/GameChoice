package ru.coursework.gameselector.entity.scenario;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.Objects;
import ru.coursework.gameselector.entity.base.LongEntity;
import ru.coursework.gameselector.entity.converter.GoalTypeConverter;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;

/** Хранит настройки одного критерия сценария, включая вес и признак участия в расчёте. */
@Entity
@Table(name = "scenario_criteria")
public class ScenarioCriterionEntity extends LongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scenario_id", nullable = false)
    private SelectionScenarioEntity scenario;

    @Enumerated(EnumType.STRING)
    @Column(name = "criterion_code", nullable = false, length = 32)
    private CriterionCode code;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Convert(converter = GoalTypeConverter.class)
    @Column(name = "goal_type", nullable = false, length = 16)
    private GoalType goalType;

    @Column(name = "target_value", columnDefinition = "numeric")
    private BigDecimal targetValue;

    @Column(name = "min_value", columnDefinition = "numeric")
    private BigDecimal minValue;

    @Column(name = "max_value", columnDefinition = "numeric")
    private BigDecimal maxValue;

    @Column(name = "weight", nullable = false)
    private int weight;

    @Version private long version;

    protected ScenarioCriterionEntity() {}

    public ScenarioCriterionEntity(
            CriterionCode code,
            GoalType goalType,
            BigDecimal targetValue,
            BigDecimal minValue,
            BigDecimal maxValue,
            int weight) {
        this.code = Objects.requireNonNull(code);
        this.goalType = Objects.requireNonNull(goalType);
        this.targetValue = targetValue;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.weight = weight;
    }

    void attachTo(SelectionScenarioEntity scenario) {
        if (this.scenario != null && scenario != null && this.scenario != scenario) {
            throw new IllegalArgumentException("Criterion already belongs to another scenario");
        }
        this.scenario = scenario;
    }

    public SelectionScenarioEntity getScenario() {
        return scenario;
    }

    public CriterionCode getCode() {
        return code;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public GoalType getGoalType() {
        return goalType;
    }

    public BigDecimal getTargetValue() {
        return targetValue;
    }

    public void setTargetValue(BigDecimal targetValue) {
        this.targetValue = targetValue;
    }

    public BigDecimal getMinValue() {
        return minValue;
    }

    public void setMinValue(BigDecimal minValue) {
        this.minValue = minValue;
    }

    public BigDecimal getMaxValue() {
        return maxValue;
    }

    public void setMaxValue(BigDecimal maxValue) {
        this.maxValue = maxValue;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public long getVersion() {
        return version;
    }
}
