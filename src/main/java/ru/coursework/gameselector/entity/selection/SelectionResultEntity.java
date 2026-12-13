package ru.coursework.gameselector.entity.selection;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.base.UuidEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

/** Хранит итог расчёта, снимок входных данных, причины исключения игр и позиции рейтинга. */
@Entity
@Table(name = "selection_results")
@Immutable
public class SelectionResultEntity extends UuidEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, updatable = false)
    private UserEntity owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id", updatable = false)
    private SelectionScenarioEntity scenario;

    @Column(name = "original_scenario_id", nullable = false, updatable = false)
    private UUID originalScenarioId;

    @Column(name = "calculated_at", nullable = false, updatable = false)
    private Instant calculatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false, length = 24)
    private SelectionStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_game_id", updatable = false)
    private GameEntity selectedGame;

    @Column(name = "selected_game_original_id", updatable = false)
    private Long selectedGameOriginalId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot", nullable = false, columnDefinition = "jsonb", updatable = false)
    private JsonNode snapshot;

    @Column(name = "excluded_count", nullable = false, updatable = false)
    private int excludedCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "exclusion_reasons", nullable = false, columnDefinition = "jsonb", updatable = false)
    private JsonNode exclusionReasons;

    @Column(name = "error_message", columnDefinition = "text", updatable = false)
    private String errorMessage;

    @OneToMany(mappedBy = "result", cascade = CascadeType.PERSIST)
    @OrderBy("rank ASC")
    @Immutable
    private List<ResultItemEntity> items = new ArrayList<>();

    protected SelectionResultEntity() {}

    public SelectionResultEntity(
            UserEntity owner,
            SelectionScenarioEntity scenario,
            Instant calculatedAt,
            SelectionStatus status,
            GameEntity selectedGame,
            JsonNode snapshot,
            JsonNode exclusionReasons,
            String errorMessage) {
        this(
                owner,
                scenario.getId(),
                scenario,
                calculatedAt,
                status,
                selectedGame == null ? null : selectedGame.getId(),
                selectedGame,
                snapshot,
                exclusionReasons,
                errorMessage);
    }

    public SelectionResultEntity(
            UserEntity owner,
            UUID originalScenarioId,
            SelectionScenarioEntity scenario,
            Instant calculatedAt,
            SelectionStatus status,
            Long winnerId,
            GameEntity selectedGame,
            JsonNode snapshot,
            JsonNode exclusionReasons,
            String errorMessage) {
        this.owner = Objects.requireNonNull(owner);
        this.scenario = scenario;
        this.originalScenarioId = Objects.requireNonNull(originalScenarioId);
        this.calculatedAt = Objects.requireNonNull(calculatedAt);
        this.status = Objects.requireNonNull(status);
        this.selectedGame = selectedGame;
        this.selectedGameOriginalId = winnerId;
        this.snapshot = Objects.requireNonNull(snapshot).deepCopy();
        this.exclusionReasons = Objects.requireNonNull(exclusionReasons).deepCopy();
        this.excludedCount = exclusionReasons.size();
        this.errorMessage = errorMessage;
    }

    public void addItem(ResultItemEntity item) {
        if (getId() != null) {
            throw new IllegalStateException("Persisted history cannot be changed");
        }
        item.attachTo(this);
        items.add(item);
    }

    public UserEntity getOwner() {
        return owner;
    }

    public SelectionScenarioEntity getScenario() {
        return scenario;
    }

    public UUID getOriginalScenarioId() {
        return originalScenarioId;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }

    public SelectionStatus getStatus() {
        return status;
    }

    public GameEntity getSelectedGame() {
        return selectedGame;
    }

    public Long getSelectedGameOriginalId() {
        return selectedGameOriginalId;
    }

    public JsonNode getSnapshot() {
        return snapshot.deepCopy();
    }

    public int getExcludedCount() {
        return excludedCount;
    }

    public JsonNode getExclusionReasons() {
        return exclusionReasons.deepCopy();
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public List<ResultItemEntity> getItems() {
        return Collections.unmodifiableList(items);
    }
}
