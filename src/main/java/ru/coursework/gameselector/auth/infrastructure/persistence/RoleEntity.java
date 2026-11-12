package ru.coursework.gameselector.auth.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import ru.coursework.gameselector.auth.domain.RoleCode;
import ru.coursework.gameselector.shared.infrastructure.persistence.PersistentEntity;

@Entity
@Table(name = "roles")
public class RoleEntity extends PersistentEntity<RoleCode> {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "code", length = 16)
    private RoleCode code;

    protected RoleEntity() {
    }

    public RoleEntity(RoleCode code) {
        this.code = Objects.requireNonNull(code);
    }

    @Override
    public RoleCode getId() {
        return code;
    }

    public RoleCode getCode() {
        return code;
    }
}
