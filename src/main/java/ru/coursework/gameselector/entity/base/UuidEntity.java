package ru.coursework.gameselector.entity.base;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

/** Задаёт общий идентификатор UUID для сущностей приложения. */
@MappedSuperclass
public abstract class UuidEntity extends PersistentEntity<UUID> {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Override
    public UUID getId() {
        return id;
    }
}
