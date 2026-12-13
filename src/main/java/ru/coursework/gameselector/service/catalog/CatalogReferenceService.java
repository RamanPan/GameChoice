package ru.coursework.gameselector.service.catalog;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.dto.response.catalog.ReferenceValue;
import ru.coursework.gameselector.mapper.catalog.GenreMapper;
import ru.coursework.gameselector.model.catalog.CatalogLabels;
import ru.coursework.gameselector.model.catalog.CatalogReferenceValues;
import ru.coursework.gameselector.repository.catalog.GenreRepository;

/** Предоставляет жанры и допустимые значения характеристик игр для заполнения форм и фильтров. */
@Service
@PreAuthorize("permitAll()")
public class CatalogReferenceService {
    private final GenreRepository genres;
    private final GenreMapper mapper;

    public CatalogReferenceService(GenreRepository genres, GenreMapper mapper) {
        this.genres = genres;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<GenreResponse> genres() {
        return genres.findAll(Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id"))).stream()
                .map(mapper::response)
                .toList();
    }

    public List<ReferenceValue> languages() {
        return CatalogLabels.VISIBLE_LANGUAGES.stream()
                .map(code -> new ReferenceValue(code, CatalogLabels.language(code)))
                .toList();
    }

    public List<ReferenceValue> platforms() {
        return CatalogReferenceValues.PLATFORMS.stream()
                .sorted()
                .map(code -> new ReferenceValue(code, CatalogLabels.platform(code)))
                .toList();
    }

    public List<ReferenceValue> modes() {
        return CatalogReferenceValues.MODES.stream()
                .sorted()
                .map(code -> new ReferenceValue(code, CatalogLabels.mode(code)))
                .toList();
    }

    public List<ReferenceValue> ageRatings() {
        return CatalogReferenceValues.AGE_RATINGS.stream()
                .sorted(java.util.Comparator.comparingInt(code -> Integer.parseInt(code.replace("+", ""))))
                .map(code -> new ReferenceValue(code, code))
                .toList();
    }
}
