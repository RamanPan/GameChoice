package ru.coursework.gameselector.controller.binding;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.model.catalog.CatalogQuery;
import ru.coursework.gameselector.model.catalog.CatalogReferenceValues;
import ru.coursework.gameselector.model.catalog.CatalogSort;

/** Преобразует параметры HTTP-запроса в условия поиска и сортировки каталога. */
@Component
public class CatalogQueryParser {
    private static final Set<String> PARAMETERS =
            Set.of(
                    "q",
                    "genreIds",
                    "platforms",
                    "languages",
                    "yearFrom",
                    "yearTo",
                    "priceFrom",
                    "priceTo",
                    "page",
                    "size",
                    "sort");
    private static final Set<String> SORT_FIELDS =
            Set.of("id", "title", "releaseYear", "priceRub", "playerRating", "criticRating");

    public CatalogQuery parse(MultiValueMap<String, String> values) {
        for (String key : values.keySet()) {
            if (!PARAMETERS.contains(key)) {
                throw invalid(key, "Unsupported query parameter");
            }
        }
        String q = scalar(values, "q", "").strip();
        if (q.length() > 200) {
            throw invalid("q", "Maximum length is 200");
        }
        Set<Long> genreIds = new LinkedHashSet<>();
        for (String id : multiple(values, "genreIds", 50)) {
            try {
                long parsed = Long.parseLong(id);
                if (parsed <= 0) {
                    throw invalid("genreIds", "Genre IDs must be positive integers");
                }
                genreIds.add(parsed);
            } catch (NumberFormatException error) {
                throw invalid("genreIds", "Genre IDs must be positive integers");
            }
        }
        Set<String> platforms = multiple(values, "platforms", 20);
        Set<String> languages = multiple(values, "languages", 200);
        if (!CatalogReferenceValues.PLATFORMS.containsAll(platforms)) {
            throw invalid("platforms", "Unknown platform code");
        }
        if (!CatalogReferenceValues.LANGUAGES.containsAll(languages)) {
            throw invalid("languages", "Unknown ISO 639-1 language code");
        }
        Integer yearFrom = year(values, "yearFrom");
        Integer yearTo = year(values, "yearTo");
        if (yearFrom != null && yearTo != null && yearFrom > yearTo) {
            throw invalid("yearTo", "Must be >= yearFrom");
        }
        BigDecimal priceFrom = price(values, "priceFrom");
        BigDecimal priceTo = price(values, "priceTo");
        if (priceFrom != null && priceTo != null && priceFrom.compareTo(priceTo) > 0) {
            throw invalid("priceTo", "Must be >= priceFrom");
        }
        int page = integer(values, "page", 0);
        int size = integer(values, "size", 20);
        if (page < 0) {
            throw invalid("page", "Must be >= 0");
        }
        if (size < 1 || size > 50) {
            throw invalid("size", "Must be between 1 and 50");
        }
        if ((long) page * size > Integer.MAX_VALUE) {
            throw invalid("page", "Page offset is too large");
        }
        return new CatalogQuery(
                q,
                genreIds,
                platforms,
                languages,
                yearFrom,
                yearTo,
                priceFrom,
                priceTo,
                page,
                size,
                sorting(values.getOrDefault("sort", List.of("id,asc"))));
    }

    private List<CatalogSort> sorting(List<String> values) {
        if (values.isEmpty() || values.size() > SORT_FIELDS.size()) {
            throw invalid("sort", "Invalid number of sort fields");
        }
        List<CatalogSort> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String value : values) {
            String[] parts = value.split(",", -1);
            String field = parts[0].strip();
            if (parts.length > 2 || !SORT_FIELDS.contains(field) || !seen.add(field)) {
                throw invalid("sort", "Unsupported or repeated sort field");
            }
            Sort.Direction direction;
            try {
                direction = parts.length == 1 ? Sort.Direction.ASC : Sort.Direction.fromString(parts[1].strip());
            } catch (IllegalArgumentException error) {
                throw invalid("sort", "Direction must be asc or desc");
            }
            result.add(new CatalogSort(field, direction));
        }
        if (!seen.contains("id")) {
            result.add(new CatalogSort("id", Sort.Direction.ASC));
        }
        return result;
    }

    private String scalar(MultiValueMap<String, String> values, String key, String fallback) {
        List<String> raw = values.get(key);
        if (raw == null) {
            return fallback;
        }
        if (raw.size() != 1 || raw.getFirst() == null) {
            throw invalid(key, "Exactly one value is required");
        }
        return raw.getFirst();
    }

    private int integer(MultiValueMap<String, String> values, String key, int fallback) {
        try {
            return Integer.parseInt(scalar(values, key, Integer.toString(fallback)).strip());
        } catch (NumberFormatException error) {
            throw invalid(key, "Must be an integer");
        }
    }

    private Integer year(MultiValueMap<String, String> values, String key) {
        if (!values.containsKey(key)) {
            return null;
        }
        int year = integer(values, key, 0);
        if (year < 1 || year > 9999) {
            throw invalid(key, "Year must be between 1 and 9999");
        }
        return year;
    }

    private BigDecimal price(MultiValueMap<String, String> values, String key) {
        if (!values.containsKey(key)) {
            return null;
        }
        try {
            String raw = scalar(values, key, "").strip();
            if (raw.length() > 32) {
                throw invalid(key, "Price value is too long");
            }
            BigDecimal value = new BigDecimal(raw).stripTrailingZeros();
            if (value.signum() < 0 || value.scale() > 2 || (long) value.precision() - value.scale() > 12) {
                throw invalid(key, "Price must be nonnegative with at most 12 integer and 2 fractional digits");
            }
            return value;
        } catch (NumberFormatException error) {
            throw invalid(key, "Must be a finite decimal price");
        }
    }

    private Set<String> multiple(MultiValueMap<String, String> values, String key, int maximum) {
        Set<String> result = new LinkedHashSet<>();
        List<String> raw = values.getOrDefault(key, List.of());
        if (raw.size() > maximum) {
            throw invalid(key, "Too many values");
        }
        for (String value : raw) {
            if (value == null || value.isBlank()) {
                continue;
            }
            if (value.length() > 2000) {
                throw invalid(key, "Value is too long");
            }
            for (String item : value.split(",", -1)) {
                String cleaned = item.strip();
                if (cleaned.isEmpty()) {
                    throw invalid(key, "Empty list item");
                }
                result.add(cleaned);
            }
        }
        if (result.size() > maximum) {
            throw invalid(key, "Too many values");
        }
        return result;
    }

    private ApiException invalid(String field, String message) {
        return new ApiException(
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid catalog query", Map.of(field, message));
    }
}
