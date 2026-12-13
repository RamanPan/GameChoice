package ru.coursework.gameselector.controller.catalog;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.dto.request.catalog.GenreCreateRequest;
import ru.coursework.gameselector.dto.request.catalog.GenreUpdateRequest;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.service.catalog.GenreAdminService;

/** Принимает административные REST-запросы для управления жанрами. */
@RestController
@RequestMapping("/api/v1/admin/genres")
public class AdminGenreController {
    private final GenreAdminService genres;

    public AdminGenreController(GenreAdminService genres) {
        this.genres = genres;
    }

    @PostMapping
    ResponseEntity<GenreResponse> create(@Valid @RequestBody GenreCreateRequest request) {
        GenreResponse response = genres.create(request);
        return ResponseEntity.created(URI.create("/api/v1/admin/genres/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    GenreResponse get(@PathVariable Long id) {
        return genres.get(id);
    }

    @PutMapping("/{id}")
    GenreResponse update(@PathVariable Long id, @Valid @RequestBody GenreUpdateRequest request) {
        return genres.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable Long id) {
        genres.delete(id);
        return ResponseEntity.noContent().build();
    }
}
