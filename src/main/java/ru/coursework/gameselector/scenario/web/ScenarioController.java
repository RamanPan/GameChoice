package ru.coursework.gameselector.scenario.web;

import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ru.coursework.gameselector.scenario.application.*;

@RestController
@RequestMapping("/api/v1/scenarios")
public class ScenarioController {
    private final ScenarioService scenarios;
    public ScenarioController(ScenarioService scenarios) { this.scenarios = scenarios; }
    @PostMapping
    ResponseEntity<ScenarioResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ScenarioCreateRequest request) {
        var response = scenarios.create(owner(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/scenarios/" + response.id())).cacheControl(CacheControl.noStore()).body(response);
    }
    @GetMapping
    ResponseEntity<ScenarioPageResponse> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(scenarios.list(owner(jwt), page, size));
    }
    @GetMapping("/{id}")
    ResponseEntity<ScenarioResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(scenarios.get(owner(jwt), id));
    }
    @PatchMapping("/{id}")
    ResponseEntity<ScenarioResponse> patch(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ScenarioPatchRequest patch) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(scenarios.patch(owner(jwt), id, patch));
    }
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        scenarios.delete(owner(jwt), id);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    @PostMapping("/{id}/copy")
    ResponseEntity<ScenarioResponse> copy(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody(required = false) ScenarioCopyRequest request) {
        var response = scenarios.copy(owner(jwt), id, request);
        return ResponseEntity.created(URI.create("/api/v1/scenarios/" + response.id())).cacheControl(CacheControl.noStore()).body(response);
    }
    private UUID owner(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
