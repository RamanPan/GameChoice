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
import ru.coursework.gameselector.dto.request.catalog.GameCreateRequest;
import ru.coursework.gameselector.dto.request.catalog.GameUpdateRequest;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.service.catalog.GameAdminService;

/** Принимает административные REST-запросы для управления карточками игр. */
@RestController
@RequestMapping("/api/v1/admin/games")
public class AdminGameController {
    private final GameAdminService games;

    public AdminGameController(GameAdminService games) {
        this.games = games;
    }

    @PostMapping
    ResponseEntity<GameResponse> create(@Valid @RequestBody GameCreateRequest request) {
        GameResponse response = games.create(request);
        return ResponseEntity.created(URI.create("/api/v1/admin/games/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    GameResponse get(@PathVariable Long id) {
        return games.get(id);
    }

    @PutMapping("/{id}")
    GameResponse update(@PathVariable Long id, @Valid @RequestBody GameUpdateRequest request) {
        return games.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable Long id) {
        games.delete(id);
        return ResponseEntity.noContent().build();
    }
}
