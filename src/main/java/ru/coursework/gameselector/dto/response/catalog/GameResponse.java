package ru.coursework.gameselector.dto.response.catalog;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Передаёт подробные характеристики игры для просмотра и подготовки расчёта. */
public record GameResponse(
        Long id,
        long version,
        String title,
        String description,
        int releaseYear,
        String developer,
        String publisher,
        String coverUrl,
        String sourceUrl,
        BigDecimal priceRub,
        Integer playerRating,
        Integer criticRating,
        String criticRatingSource,
        Instant criticRatingUpdatedAt,
        BigDecimal mainStoryHours,
        Integer difficulty,
        BigDecimal diskGb,
        String minSystemRequirements,
        List<String> platforms,
        List<String> languages,
        List<GenreResponse> genres,
        List<String> modes,
        String ageRating,
        String dataSource,
        Instant dataUpdatedAt,
        @JsonProperty("is_demo") boolean demo,
        Instant createdAt,
        Instant updatedAt) {}
