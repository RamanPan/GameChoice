package ru.coursework.gameselector.selection.web;
import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ru.coursework.gameselector.selection.application.*;

@RestController
@RequestMapping("/api/v1/selections")
public class SelectionController {
    public record CreateRequest(@NotNull UUID scenarioId) { }
    private final SelectionService service;
    public SelectionController(SelectionService service) { this.service=service; }
    @PostMapping
    ResponseEntity<SelectionResponse> create(@AuthenticationPrincipal Jwt principal,@Valid @RequestBody CreateRequest request) {
        var result=service.create(UUID.fromString(principal.getSubject()),request.scenarioId());
        return ResponseEntity.created(URI.create("/api/v1/selections/"+result.id())).cacheControl(CacheControl.noStore()).body(result);
    }
    @GetMapping("/{id}")
    ResponseEntity<SelectionResponse> get(@AuthenticationPrincipal Jwt principal,@PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.get(UUID.fromString(principal.getSubject()),id));
    }
    @GetMapping
    ResponseEntity<SelectionStore.History> list(@AuthenticationPrincipal Jwt principal,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(UUID.fromString(principal.getSubject()),page,size));
    }
}
