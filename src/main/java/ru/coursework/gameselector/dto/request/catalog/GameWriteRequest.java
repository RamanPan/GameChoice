package ru.coursework.gameselector.dto.request.catalog;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import ru.coursework.gameselector.json.catalog.CatalogIntegerDeserializer;
import ru.coursework.gameselector.json.catalog.CatalogLongDeserializer;
import ru.coursework.gameselector.validation.catalog.HttpUrl;

/** Объединяет полный набор редактируемых полей игры для создания и замены карточки. */
public abstract class GameWriteRequest {

    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 20000)
    private String description;

    @NotNull
    @Min(1950)
    @Max(9999)
    @JsonDeserialize(using = CatalogIntegerDeserializer.class)
    private Integer releaseYear;

    @Size(max = 255)
    private String developer;

    @Size(max = 255)
    private String publisher;

    @HttpUrl
    @Size(max = 2000)
    private String coverUrl;

    @HttpUrl
    @Size(max = 2000)
    private String sourceUrl;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal priceRub;

    @Min(0)
    @Max(100)
    @JsonDeserialize(using = CatalogIntegerDeserializer.class)
    private Integer playerRating;

    @Min(0)
    @Max(100)
    @JsonDeserialize(using = CatalogIntegerDeserializer.class)
    private Integer criticRating;

    @Size(max = 500)
    private String criticRatingSource;

    @PastOrPresent private Instant criticRatingUpdatedAt;

    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 11, fraction = 3)
    private BigDecimal mainStoryHours;

    @Min(1)
    @Max(5)
    @JsonDeserialize(using = CatalogIntegerDeserializer.class)
    private Integer difficulty;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 11, fraction = 3)
    private BigDecimal diskGb;

    @Size(max = 5000)
    private String minSystemRequirements;

    @NotNull
    @Size(max = 20)
    private Set<@NotBlank @Size(max = 32) String> platforms;

    @NotNull
    @Size(max = 200)
    private Set<@NotBlank @Size(max = 32) String> languages;

    @NotNull
    @Size(max = 50)
    @JsonDeserialize(contentUsing = CatalogLongDeserializer.class)
    private Set<@NotNull @Positive Long> genreIds;

    @NotNull
    @Size(max = 3)
    private Set<@NotBlank @Size(max = 32) String> modes;

    @Size(max = 16)
    private String ageRating;

    @NotBlank
    @Size(max = 100)
    private String dataSource;

    @NotNull @PastOrPresent private Instant dataUpdatedAt;

    @NotNull
    @JsonProperty("is_demo")
    private Boolean demo;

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

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public void setReleaseYear(Integer releaseYear) {
        this.releaseYear = releaseYear;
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

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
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

    public void setCriticRating(Integer criticRating) {
        this.criticRating = criticRating;
    }

    public String getCriticRatingSource() {
        return criticRatingSource;
    }

    public void setCriticRatingSource(String criticRatingSource) {
        this.criticRatingSource = criticRatingSource;
    }

    public Instant getCriticRatingUpdatedAt() {
        return criticRatingUpdatedAt;
    }

    public void setCriticRatingUpdatedAt(Instant criticRatingUpdatedAt) {
        this.criticRatingUpdatedAt = criticRatingUpdatedAt;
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

    public Set<@NotBlank @Size(max = 32) String> getPlatforms() {
        return platforms;
    }

    public void setPlatforms(Set<@NotBlank @Size(max = 32) String> platforms) {
        this.platforms = platforms;
    }

    public Set<@NotBlank @Size(max = 32) String> getLanguages() {
        return languages;
    }

    public void setLanguages(Set<@NotBlank @Size(max = 32) String> languages) {
        this.languages = languages;
    }

    public Set<@NotNull @Positive Long> getGenreIds() {
        return genreIds;
    }

    public void setGenreIds(Set<@NotNull @Positive Long> genreIds) {
        this.genreIds = genreIds;
    }

    public Set<@NotBlank @Size(max = 32) String> getModes() {
        return modes;
    }

    public void setModes(Set<@NotBlank @Size(max = 32) String> modes) {
        this.modes = modes;
    }

    public String getAgeRating() {
        return ageRating;
    }

    public void setAgeRating(String ageRating) {
        this.ageRating = ageRating;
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

    public Boolean getDemo() {
        return demo;
    }

    public void setDemo(Boolean demo) {
        this.demo = demo;
    }
}
