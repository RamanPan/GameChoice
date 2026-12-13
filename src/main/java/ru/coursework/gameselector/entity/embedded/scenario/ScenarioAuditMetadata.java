package ru.coursework.gameselector.entity.embedded.scenario;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Отмечает изменения сценария, чтобы правка дочерних записей также приводила к обновлению версии сценария. */
@Embeddable
public class ScenarioAuditMetadata {
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = createdAt;

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void initialize(Instant now) {
        createdAt = now.truncatedTo(ChronoUnit.MICROS);
        updatedAt = createdAt;
    }

    public void touch(Instant now) {
        Instant value = now.truncatedTo(ChronoUnit.MICROS);
        updatedAt = value.isAfter(updatedAt) ? value : updatedAt.plus(1, ChronoUnit.MICROS);
    }
}
