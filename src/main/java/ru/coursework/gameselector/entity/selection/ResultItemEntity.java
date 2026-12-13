package ru.coursework.gameselector.entity.selection;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.coursework.gameselector.entity.base.LongEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;

/** Фиксирует место игры, её характеристики на момент расчёта и отклонения от целей. */
@Entity
@Table(name = "result_items")
@Immutable
public class ResultItemEntity extends LongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "result_id", nullable = false, updatable = false)
    private SelectionResultEntity result;

    @Column(name = "rank", nullable = false, updatable = false)
    private int rank;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", updatable = false)
    private GameEntity game;

    @Column(name = "original_game_id", nullable = false, updatable = false)
    private Long originalGameId;

    @Column(name = "max_deviation", nullable = false, updatable = false, columnDefinition = "numeric")
    private BigDecimal maxDeviation;

    @Column(name = "sum_deviation", nullable = false, updatable = false, columnDefinition = "numeric")
    private BigDecimal sumDeviation;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "game_snapshot", nullable = false, columnDefinition = "jsonb", updatable = false)
    private JsonNode gameSnapshot;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "actual_values", nullable = false, columnDefinition = "jsonb", updatable = false)
    private JsonNode actualValues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "deviations", nullable = false, columnDefinition = "jsonb", updatable = false)
    private JsonNode deviations;

    protected ResultItemEntity() {}

    public ResultItemEntity(
            int rank,
            GameEntity game,
            BigDecimal maxDeviation,
            BigDecimal sumDeviation,
            JsonNode gameSnapshot,
            JsonNode actualValues,
            JsonNode deviations) {
        this(rank, game.getId(), game, maxDeviation, sumDeviation, gameSnapshot, actualValues, deviations);
    }

    public ResultItemEntity(
            int rank,
            Long originalGameId,
            GameEntity game,
            BigDecimal maxDeviation,
            BigDecimal sumDeviation,
            JsonNode gameSnapshot,
            JsonNode actualValues,
            JsonNode deviations) {
        this.rank = rank;
        this.game = game;
        this.originalGameId = Objects.requireNonNull(originalGameId);
        this.maxDeviation = Objects.requireNonNull(maxDeviation);
        this.sumDeviation = Objects.requireNonNull(sumDeviation);
        this.gameSnapshot = Objects.requireNonNull(gameSnapshot).deepCopy();
        this.actualValues = Objects.requireNonNull(actualValues).deepCopy();
        this.deviations = Objects.requireNonNull(deviations).deepCopy();
    }

    void attachTo(SelectionResultEntity result) {
        if (this.result != null && this.result != result) {
            throw new IllegalArgumentException("Item already belongs to another result");
        }
        this.result = Objects.requireNonNull(result);
    }

    public SelectionResultEntity getResult() {
        return result;
    }

    public int getRank() {
        return rank;
    }

    public GameEntity getGame() {
        return game;
    }

    public Long getOriginalGameId() {
        return originalGameId;
    }

    public BigDecimal getMaxDeviation() {
        return maxDeviation;
    }

    public BigDecimal getSumDeviation() {
        return sumDeviation;
    }

    public JsonNode getGameSnapshot() {
        return gameSnapshot.deepCopy();
    }

    public JsonNode getActualValues() {
        return actualValues.deepCopy();
    }

    public JsonNode getDeviations() {
        return deviations.deepCopy();
    }
}
