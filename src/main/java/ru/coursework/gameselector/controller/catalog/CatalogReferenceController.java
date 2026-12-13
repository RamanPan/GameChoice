package ru.coursework.gameselector.controller.catalog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.dto.response.catalog.ReferenceValue;
import ru.coursework.gameselector.service.catalog.CatalogReferenceService;

/** Возвращает справочники для выбора жанров и характеристик игр через REST API. */
@RestController
@RequestMapping("/api/v1/reference")
public class CatalogReferenceController {
    private final CatalogReferenceService references;

    public CatalogReferenceController(CatalogReferenceService references) {
        this.references = references;
    }

    @GetMapping("/genres")
    List<GenreResponse> genres() {
        return references.genres();
    }

    @GetMapping("/languages")
    List<ReferenceValue> languages() {
        return references.languages();
    }

    @GetMapping("/platforms")
    List<ReferenceValue> platforms() {
        return references.platforms();
    }

    @GetMapping("/modes")
    List<ReferenceValue> modes() {
        return references.modes();
    }

    @GetMapping("/age-ratings")
    List<ReferenceValue> ageRatings() {
        return references.ageRatings();
    }
}
