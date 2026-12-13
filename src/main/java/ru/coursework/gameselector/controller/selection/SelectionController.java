package ru.coursework.gameselector.controller.selection;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import ru.coursework.gameselector.dto.response.selection.SelectionHistoryResponse;
import ru.coursework.gameselector.dto.response.selection.SelectionResponse;
import ru.coursework.gameselector.security.web.CurrentUserId;
import ru.coursework.gameselector.service.selection.SelectionService;

/** Принимает REST-запросы на запуск подбора, получение результата и просмотр истории владельца. */
@RestController
@RequestMapping("/api/v1/selections")
public class SelectionController {
    /** Указывает сценарий текущего пользователя, по которому нужно запустить подбор. */
    public record CreateRequest(@NotNull UUID scenarioId) {}

    private final SelectionService service;

    public SelectionController(SelectionService service) {
        this.service = service;
    }

    /**
     * Запускает подбор для текущего пользователя и указывает адрес сохранённого результата в заголовке
     * {@code Location}.
     *
     * @param owner идентификатор из контекста аутентификации
     * @param request ссылка на сценарий подбора
     * @return ответ HTTP 201 с результатом расчёта
     */
    @PostMapping
    ResponseEntity<SelectionResponse> create(@CurrentUserId UUID owner, @Valid @RequestBody CreateRequest request) {
        var result = service.create(owner, request.scenarioId());
        return ResponseEntity.created(URI.create("/api/v1/selections/" + result.id()))
                .cacheControl(CacheControl.noStore())
                .body(result);
    }

    @GetMapping("/{id}")
    ResponseEntity<SelectionResponse> get(@CurrentUserId UUID owner, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.get(owner, id));
    }

    @GetMapping
    ResponseEntity<SelectionHistoryResponse> list(
            @CurrentUserId UUID owner,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(owner, page, size));
    }
}
