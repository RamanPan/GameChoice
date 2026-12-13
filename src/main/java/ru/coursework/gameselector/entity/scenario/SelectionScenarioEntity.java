package ru.coursework.gameselector.entity.scenario;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.base.UuidEntity;
import ru.coursework.gameselector.entity.embedded.scenario.PreferredGenreSnapshot;
import ru.coursework.gameselector.entity.embedded.scenario.ScenarioAuditMetadata;

/** Объединяет цели, фильтры и жанровые предпочтения в версионируемый сценарий одного владельца. */
@Entity
@Table(name = "selection_scenarios")
public class SelectionScenarioEntity extends UuidEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, updatable = false)
    private UserEntity owner;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "filters", nullable = false, columnDefinition = "jsonb")
    private JsonNode filters = JsonNodeFactory.instance.objectNode();

    @OneToMany(mappedBy = "scenario", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("code ASC")
    private Set<ScenarioCriterionEntity> criteria = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "scenario_preferred_genres", joinColumns = @JoinColumn(name = "scenario_id"))
    private Set<PreferredGenreSnapshot> preferredGenres = new HashSet<>();

    @Version private long version;

    @Embedded private ScenarioAuditMetadata audit = new ScenarioAuditMetadata();

    protected SelectionScenarioEntity() {}

    public SelectionScenarioEntity(UserEntity owner, String name) {
        this.owner = Objects.requireNonNull(owner);
        this.name = Objects.requireNonNull(name);
    }

    public void addCriterion(ScenarioCriterionEntity criterion) {
        criterion.attachTo(this);
        criteria.add(criterion);
    }

    public void removeCriterion(ScenarioCriterionEntity criterion) {
        if (criteria.remove(criterion)) {
            criterion.attachTo(null);
        }
    }

    public UserEntity getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public JsonNode getFilters() {
        return filters.deepCopy();
    }

    public void setFilters(JsonNode filters) {
        this.filters = Objects.requireNonNull(filters).deepCopy();
    }

    public Set<ScenarioCriterionEntity> getCriteria() {
        return Collections.unmodifiableSet(criteria);
    }

    public long getVersion() {
        return version;
    }

    public Set<PreferredGenreSnapshot> getPreferredGenres() {
        return Collections.unmodifiableSet(preferredGenres);
    }

    public void replacePreferredGenres(Collection<PreferredGenreSnapshot> snapshots) {
        preferredGenres.clear();
        snapshots.forEach(genre -> preferredGenres.add(new PreferredGenreSnapshot(genre.getId(), genre.getName())));
    }

    public ScenarioAuditMetadata getAudit() {
        return audit;
    }
}
