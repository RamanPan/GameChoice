package ru.coursework.gameselector.entity.profile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.base.PersistentEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.entity.embedded.AuditMetadata;

/** Хранит отображаемое имя, игровые предпочтения и характеристики компьютера пользователя. */
@Entity
@Table(name = "user_profiles")
public class UserProfileEntity extends PersistentEntity<UUID> {

    @Id
    @Column(name = "user_id")
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "preferred_languages", nullable = false, columnDefinition = "jsonb")
    private JsonNode preferredLanguages = JsonNodeFactory.instance.arrayNode();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "preferred_platforms", nullable = false, columnDefinition = "jsonb")
    private JsonNode preferredPlatforms = JsonNodeFactory.instance.arrayNode();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "computer_characteristics", nullable = false, columnDefinition = "jsonb")
    private JsonNode computerCharacteristics = JsonNodeFactory.instance.objectNode();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "profile_preferred_genres",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<GenreEntity> preferredGenres = new HashSet<>();

    @Version private long version;

    @Embedded private AuditMetadata audit = new AuditMetadata();

    protected UserProfileEntity() {}

    public UserProfileEntity(UserEntity user, String displayName) {
        this.user = Objects.requireNonNull(user);
        this.displayName = Objects.requireNonNull(displayName);
    }

    public void addPreferredGenre(GenreEntity genre) {
        preferredGenres.add(Objects.requireNonNull(genre));
    }

    public void removePreferredGenre(GenreEntity genre) {
        preferredGenres.remove(genre);
    }

    public UUID getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public JsonNode getPreferredLanguages() {
        return preferredLanguages.deepCopy();
    }

    public void setPreferredLanguages(JsonNode preferredLanguages) {
        this.preferredLanguages = Objects.requireNonNull(preferredLanguages).deepCopy();
    }

    public JsonNode getPreferredPlatforms() {
        return preferredPlatforms.deepCopy();
    }

    public void setPreferredPlatforms(JsonNode preferredPlatforms) {
        this.preferredPlatforms = Objects.requireNonNull(preferredPlatforms).deepCopy();
    }

    public JsonNode getComputerCharacteristics() {
        return computerCharacteristics.deepCopy();
    }

    public void setComputerCharacteristics(JsonNode computerCharacteristics) {
        this.computerCharacteristics = Objects.requireNonNull(computerCharacteristics).deepCopy();
    }

    public Set<GenreEntity> getPreferredGenres() {
        return Collections.unmodifiableSet(preferredGenres);
    }

    public long getVersion() {
        return version;
    }

    public AuditMetadata getAudit() {
        return audit;
    }
}
