package ru.coursework.gameselector.entity.catalog;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.hibernate.annotations.BatchSize;
import ru.coursework.gameselector.entity.base.LongEntity;
import ru.coursework.gameselector.entity.embedded.AuditMetadata;

/** Объединяет характеристики игры, жанры, платформы, языки и режимы для поиска и подбора. */
@Entity
@Table(name = "games")
public class GameEntity extends LongEntity {

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "developer", length = 255)
    private String developer;

    @Column(name = "publisher", length = 255)
    private String publisher;

    @Column(name = "release_year", nullable = false)
    private int releaseYear;

    @Column(name = "price_rub", nullable = false, precision = 14, scale = 2)
    private BigDecimal priceRub;

    @Column(name = "player_rating")
    private Integer playerRating;

    @Column(name = "critic_rating")
    private Integer criticRating;

    @Column(name = "critic_rating_source", length = 500)
    private String criticRatingSource;

    @Column(name = "critic_rating_updated_at")
    private Instant criticRatingUpdatedAt;

    @Column(name = "main_story_hours", precision = 14, scale = 3)
    private BigDecimal mainStoryHours;

    @Column(name = "difficulty")
    private Integer difficulty;

    @Column(name = "disk_gb", nullable = false, precision = 14, scale = 3)
    private BigDecimal diskGb;

    @Column(name = "min_system_requirements", columnDefinition = "text")
    private String minSystemRequirements;

    @Column(name = "age_rating", length = 16)
    private String ageRating;

    @Column(name = "source_url", length = 2000)
    private String sourceUrl;

    @Column(name = "cover_url", length = 2000)
    private String coverUrl;

    @Column(name = "data_source", nullable = false, length = 100)
    private String dataSource = "MANUAL";

    @Column(name = "data_updated_at", nullable = false)
    private Instant dataUpdatedAt = Instant.now();

    @Column(name = "is_demo", nullable = false)
    private boolean demo;

    @ManyToMany(fetch = FetchType.LAZY)
    @BatchSize(size = 32)
    @JoinTable(
            name = "game_genres",
            joinColumns = @JoinColumn(name = "game_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<GenreEntity> genres = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @BatchSize(size = 32)
    @CollectionTable(name = "game_languages", joinColumns = @JoinColumn(name = "game_id"))
    @Column(name = "language_code", nullable = false, length = 32)
    private Set<String> languages = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @BatchSize(size = 32)
    @CollectionTable(name = "game_platforms", joinColumns = @JoinColumn(name = "game_id"))
    @Column(name = "platform_code", nullable = false, length = 32)
    private Set<String> platforms = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @BatchSize(size = 32)
    @CollectionTable(name = "game_modes", joinColumns = @JoinColumn(name = "game_id"))
    @Column(name = "mode_code", nullable = false, length = 32)
    private Set<String> modes = new HashSet<>();

    @Version private long version;

    @Embedded private AuditMetadata audit = new AuditMetadata();

    protected GameEntity() {}

    public GameEntity(String title, int releaseYear, BigDecimal priceRub, BigDecimal diskGb) {
        this.title = Objects.requireNonNull(title);
        this.releaseYear = releaseYear;
        this.priceRub = Objects.requireNonNull(priceRub);
        this.diskGb = Objects.requireNonNull(diskGb);
    }

    public void setCriticRating(Integer rating, String source, Instant updatedAt) {
        this.criticRating = rating;
        this.criticRatingSource = source;
        this.criticRatingUpdatedAt = updatedAt;
    }

    public void addGenre(GenreEntity value) {
        genres.add(Objects.requireNonNull(value));
    }

    public void removeGenre(GenreEntity value) {
        genres.remove(value);
    }

    public void addLanguage(String value) {
        languages.add(Objects.requireNonNull(value));
    }

    public void removeLanguage(String value) {
        languages.remove(value);
    }

    public void addPlatform(String value) {
        platforms.add(Objects.requireNonNull(value));
    }

    public void removePlatform(String value) {
        platforms.remove(value);
    }

    public void addMode(String value) {
        modes.add(Objects.requireNonNull(value));
    }

    public void removeMode(String value) {
        modes.remove(value);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDeveloper() {
        return developer;
    }

    public void setDeveloper(String developer) {
        this.developer = developer;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public int getReleaseYear() {
        return releaseYear;
    }

    public void setReleaseYear(int releaseYear) {
        this.releaseYear = releaseYear;
    }

    public BigDecimal getPriceRub() {
        return priceRub;
    }

    public void setPriceRub(BigDecimal priceRub) {
        this.priceRub = priceRub;
    }

    public Integer getPlayerRating() {
        return playerRating;
    }

    public void setPlayerRating(Integer playerRating) {
        this.playerRating = playerRating;
    }

    public Integer getCriticRating() {
        return criticRating;
    }

    public String getCriticRatingSource() {
        return criticRatingSource;
    }

    public Instant getCriticRatingUpdatedAt() {
        return criticRatingUpdatedAt;
    }

    public BigDecimal getMainStoryHours() {
        return mainStoryHours;
    }

    public void setMainStoryHours(BigDecimal mainStoryHours) {
        this.mainStoryHours = mainStoryHours;
    }

    public Integer getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Integer difficulty) {
        this.difficulty = difficulty;
    }

    public BigDecimal getDiskGb() {
        return diskGb;
    }

    public void setDiskGb(BigDecimal diskGb) {
        this.diskGb = diskGb;
    }

    public String getMinSystemRequirements() {
        return minSystemRequirements;
    }

    public void setMinSystemRequirements(String minSystemRequirements) {
        this.minSystemRequirements = minSystemRequirements;
    }

    public String getAgeRating() {
        return ageRating;
    }

    public void setAgeRating(String ageRating) {
        this.ageRating = ageRating;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public Instant getDataUpdatedAt() {
        return dataUpdatedAt;
    }

    public void setDataUpdatedAt(Instant dataUpdatedAt) {
        this.dataUpdatedAt = dataUpdatedAt;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public Set<GenreEntity> getGenres() {
        return Collections.unmodifiableSet(genres);
    }

    public Set<String> getLanguages() {
        return Collections.unmodifiableSet(languages);
    }

    public Set<String> getPlatforms() {
        return Collections.unmodifiableSet(platforms);
    }

    public Set<String> getModes() {
        return Collections.unmodifiableSet(modes);
    }

    public long getVersion() {
        return version;
    }

    public AuditMetadata getAudit() {
        return audit;
    }
}
