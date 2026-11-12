package ru.coursework.gameselector.catalog.application;

import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.catalog.domain.CatalogReferenceValues;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;

@Service
@PreAuthorize("permitAll()")
public class CatalogReferenceService {
    private final GenreRepository genres;
    public CatalogReferenceService(GenreRepository genres) { this.genres = genres; }

    @Transactional(readOnly = true)
    public List<GenreResponse> genres() {
        return genres.findAll(Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id"))).stream()
                .map(genre -> new GenreResponse(genre.getId(), genre.getName(), genre.getVersion())).toList();
    }

    public List<ReferenceValue> languages() {
        return CatalogReferenceValues.LANGUAGES.stream().sorted()
                .map(code -> new ReferenceValue(code, Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH))).toList();
    }
    public List<ReferenceValue> platforms() {
        return CatalogReferenceValues.PLATFORMS.stream().sorted().map(code -> new ReferenceValue(code, code)).toList();
    }
    public List<ReferenceValue> modes() {
        return CatalogReferenceValues.MODES.stream().sorted().map(code -> new ReferenceValue(code, code)).toList();
    }
    public List<ReferenceValue> ageRatings() {
        return CatalogReferenceValues.AGE_RATINGS.stream()
                .sorted(java.util.Comparator.comparingInt(code -> Integer.parseInt(code.replace("+", ""))))
                .map(code -> new ReferenceValue(code, code)).toList();
    }
}
