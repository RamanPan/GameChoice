package ru.coursework.gameselector.model.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Объединяет условия поиска, сортировку и параметры страницы каталога. */
public record CatalogQuery(
        String q,
        Set<Long> genreIds,
        Set<String> platforms,
        Set<String> languages,
        Integer yearFrom,
        Integer yearTo,
        BigDecimal priceFrom,
        BigDecimal priceTo,
        int page,
        int size,
        List<CatalogSort> sort) {
    public CatalogQuery {
        genreIds = Set.copyOf(genreIds);
        platforms = Set.copyOf(platforms);
        languages = Set.copyOf(languages);
        sort = List.copyOf(sort);
    }
}
