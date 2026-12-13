package ru.coursework.gameselector.controller.catalog;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import ru.coursework.gameselector.controller.binding.CatalogQueryParser;
import ru.coursework.gameselector.service.catalog.CatalogReadService;
import ru.coursework.gameselector.service.catalog.CatalogReferenceService;

/** Отображает страницы поиска по каталогу и подробного описания игры. */
@Controller
public class CatalogPages {
    private static final List<Integer> PAGE_SIZES = List.of(12, 24, 36, 48);

    private final CatalogReadService catalog;
    private final CatalogQueryParser parser;
    private final CatalogReferenceService refs;

    public CatalogPages(CatalogReadService catalog, CatalogQueryParser parser, CatalogReferenceService refs) {
        this.catalog = catalog;
        this.parser = parser;
        this.refs = refs;
    }

    @GetMapping({"/games", "/admin/games"})
    String list(@RequestParam MultiValueMap<String, String> params, HttpServletRequest request, Model model) {
        var normalized = new org.springframework.util.LinkedMultiValueMap<String, String>(params);
        normalized.putIfAbsent("size", List.of(PAGE_SIZES.getFirst().toString()));
        for (String key : List.of("yearFrom", "yearTo", "priceFrom", "priceTo")) {
            var values = normalized.get(key);
            if (values != null && values.size() == 1 && values.getFirst().isBlank()) {
                normalized.remove(key);
            }
        }
        var query = parser.parse(normalized);
        var page = catalog.search(query);
        String base = request.getRequestURI();
        model.addAttribute("query", query);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", PAGE_SIZES);
        model.addAttribute("basePath", base);
        model.addAttribute("previousUrl", link(base, normalized, Math.max(0, query.page() - 1)));
        model.addAttribute("nextUrl", link(base, normalized, query.page() + 1));
        model.addAttribute("genres", refs.genres());
        model.addAttribute("platforms", refs.platforms());
        model.addAttribute("languages", refs.languages());
        return "catalog/list";
    }

    @GetMapping("/games/{id}")
    String detail(@PathVariable Long id, Model model) {
        model.addAttribute("game", catalog.get(id));
        return "catalog/detail";
    }

    private String link(String path, MultiValueMap<String, String> params, int page) {
        var values = new org.springframework.util.LinkedMultiValueMap<String, String>(params);
        values.set("page", Integer.toString(page));
        return values.entrySet().stream()
                .flatMap(entry ->
                        entry.getValue().stream()
                                .map(value ->
                                        java.net.URLEncoder.encode(
                                                        entry.getKey(), java.nio.charset.StandardCharsets.UTF_8)
                                                + "="
                                                + java.net.URLEncoder.encode(
                                                        value, java.nio.charset.StandardCharsets.UTF_8)))
                .collect(java.util.stream.Collectors.joining("&", path + "?", ""));
    }
}
