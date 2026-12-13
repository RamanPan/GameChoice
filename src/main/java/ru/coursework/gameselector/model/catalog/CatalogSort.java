package ru.coursework.gameselector.model.catalog;

import org.springframework.data.domain.Sort;

public record CatalogSort(String field, Sort.Direction direction) {
    public String externalValue() {
        return field + "," + direction.name().toLowerCase(java.util.Locale.ROOT);
    }
}
