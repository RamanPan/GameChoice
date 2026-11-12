package ru.coursework.gameselector.catalog.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import ru.coursework.gameselector.shared.infrastructure.persistence.AuditMetadata;
import ru.coursework.gameselector.shared.infrastructure.persistence.LongEntity;

@Entity
@Table(name = "genres")
public class GenreEntity extends LongEntity {

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Version
    private long version;

    @Embedded
    private AuditMetadata audit = new AuditMetadata();

    protected GenreEntity() {
    }

    public GenreEntity(String name) {
        rename(name);
    }

    public void rename(String name) {
        this.name = Objects.requireNonNull(name).strip();
    }

    public String getName() {
        return name;
    }

    public long getVersion() {
        return version;
    }

    public AuditMetadata getAudit() {
        return audit;
    }
}
