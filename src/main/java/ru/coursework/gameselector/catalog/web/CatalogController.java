package ru.coursework.gameselector.catalog.web;

import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.catalog.application.CatalogPageResponse;
import ru.coursework.gameselector.catalog.application.CatalogQueryParser;
import ru.coursework.gameselector.catalog.application.CatalogReadService;
import ru.coursework.gameselector.catalog.application.GameResponse;

@RestController
@RequestMapping("/api/v1/games")
public class CatalogController {
    private final CatalogReadService catalog;
    private final CatalogQueryParser queries;
    public CatalogController(CatalogReadService catalog, CatalogQueryParser queries) { this.catalog = catalog; this.queries = queries; }
    @GetMapping
    CatalogPageResponse search(@RequestParam MultiValueMap<String, String> parameters) { return catalog.search(queries.parse(parameters)); }
    @GetMapping("/{id}")
    GameResponse get(@PathVariable Long id) { return catalog.get(id); }
}
