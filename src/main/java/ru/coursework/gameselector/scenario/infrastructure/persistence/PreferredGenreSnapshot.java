package ru.coursework.gameselector.scenario.infrastructure.persistence;

import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class PreferredGenreSnapshot {
    @Column(name = "genre_id", nullable = false)
    private Long id;
    @Column(name = "name", nullable = false, length = 100)
    private String name;
    protected PreferredGenreSnapshot() { }
    public PreferredGenreSnapshot(Long id, String name) { this.id = Objects.requireNonNull(id); this.name = Objects.requireNonNull(name); }
    public Long getId() { return id; }
    public String getName() { return name; }
    @Override public boolean equals(Object other) {
        return other instanceof PreferredGenreSnapshot genre && id.equals(genre.id) && name.equals(genre.name);
    }
    @Override public int hashCode() { return Objects.hash(id, name); }
}
