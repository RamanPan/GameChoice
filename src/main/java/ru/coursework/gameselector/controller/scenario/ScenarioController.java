package ru.coursework.gameselector.controller.scenario;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCopyRequest;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCreateRequest;
import ru.coursework.gameselector.dto.request.scenario.ScenarioPatchRequest;
import ru.coursework.gameselector.dto.response.scenario.ScenarioPageResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse;
import ru.coursework.gameselector.security.web.CurrentUserId;
import ru.coursework.gameselector.service.scenario.ScenarioService;

/** Предоставляет REST API для управления сценариями текущего пользователя. */
@RestController
@RequestMapping("/api/v1/scenarios")
public class ScenarioController {
    private final ScenarioService scenarios;

    public ScenarioController(ScenarioService scenarios) {
        this.scenarios = scenarios;
    }

    @PostMapping
    ResponseEntity<ScenarioResponse> create(
            @CurrentUserId UUID owner, @Valid @RequestBody ScenarioCreateRequest request) {
        var response = scenarios.create(owner, request);
        return ResponseEntity.created(URI.create("/api/v1/scenarios/" + response.id()))
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @GetMapping
    ResponseEntity<ScenarioPageResponse> list(
            @CurrentUserId UUID owner,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(scenarios.list(owner, page, size));
    }

    @GetMapping("/{id}")
    ResponseEntity<ScenarioResponse> get(@CurrentUserId UUID owner, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(scenarios.get(owner, id));
    }

    @PatchMapping("/{id}")
    ResponseEntity<ScenarioResponse> patch(
            @CurrentUserId UUID owner, @PathVariable UUID id, @Valid @RequestBody ScenarioPatchRequest patch) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(scenarios.patch(owner, id, patch));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@CurrentUserId UUID owner, @PathVariable UUID id) {
        scenarios.delete(owner, id);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/{id}/copy")
    ResponseEntity<ScenarioResponse> copy(
            @CurrentUserId UUID owner,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ScenarioCopyRequest request) {
        var response = scenarios.copy(owner, id, request);
        return ResponseEntity.created(URI.create("/api/v1/scenarios/" + response.id()))
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}
