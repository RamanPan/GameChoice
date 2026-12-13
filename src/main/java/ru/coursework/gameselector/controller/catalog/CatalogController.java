package ru.coursework.gameselector.controller.catalog;

import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.controller.binding.CatalogQueryParser;
import ru.coursework.gameselector.dto.response.catalog.CatalogPageResponse;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.service.catalog.CatalogReadService;

/** Предоставляет поиск и просмотр игр через REST API. */
@RestController
@RequestMapping("/api/v1/games")
public class CatalogController {
    private final CatalogReadService catalog;
    private final CatalogQueryParser queries;

    public CatalogController(CatalogReadService catalog, CatalogQueryParser queries) {
        this.catalog = catalog;
        this.queries = queries;
    }

    @GetMapping
    CatalogPageResponse search(@RequestParam MultiValueMap<String, String> parameters) {
        return catalog.search(queries.parse(parameters));
    }

    @GetMapping("/{id}")
    GameResponse get(@PathVariable Long id) {
        return catalog.get(id);
    }
}
