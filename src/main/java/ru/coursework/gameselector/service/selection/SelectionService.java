package ru.coursework.gameselector.service.selection;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import ru.coursework.gameselector.client.python.EngineRequest;
import ru.coursework.gameselector.client.python.EngineResult;
import ru.coursework.gameselector.client.python.SelectionEngine;
import ru.coursework.gameselector.dto.response.selection.SelectionHistoryResponse;
import ru.coursework.gameselector.dto.response.selection.SelectionResponse;
import ru.coursework.gameselector.dto.view.selection.SelectionHistoryView;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.exception.SelectionEngineException;

/**
 * Управляет подбором игр. Между чтением исходных данных и записью результата вызывает расчётный модуль вне
 * транзакции.
 */
@Service
@PreAuthorize("hasAnyRole('USER','ADMIN')")
public class SelectionService {
    private final SelectionStore store;
    private final SelectionFilter filter;
    private final SelectionEngine engine;

    public SelectionService(SelectionStore store, SelectionFilter filter, SelectionEngine engine) {
        this.store = store;
        this.filter = filter;
        this.engine = engine;
    }

    /**
     * Запускает подбор по снимку сценария и каталога. Если фильтрацию не прошла ни одна игра, сохраняет
     * результат {@code NO_ALTERNATIVES} без вызова Python. При сбое модуля запись в истории не создаётся.
     *
     * @param owner идентификатор владельца сценария
     * @param scenarioId идентификатор сценария для расчёта
     * @return сохранённый результат с рейтингом и причинами исключения игр
     * @throws ApiException если сценарий недоступен, не готов к расчёту или модуль не выдал допустимый результат
     */
    @Transactional(propagation = Propagation.NEVER)
    public SelectionResponse create(UUID owner, UUID scenarioId) {
        var input = store.snapshot(owner, scenarioId);
        var filtered = filter.evaluate(input.scenario(), input.catalog());
        var goals =
                input.scenario().criteria().stream()
                        .map(criterion -> {
                            var goal = criterion.goal();
                            return new EngineRequest.Goal(
                                    goal.code(),
                                    goal.goalType(),
                                    goal.target(),
                                    goal.min(),
                                    goal.max(),
                                    goal.weight(),
                                    criterion.scale());
                        })
                        .toList();
        EngineResult calculated;
        if (filtered.candidates().isEmpty()) {
            calculated =
                    new EngineResult(
                            EngineResult.Status.NO_ALTERNATIVES,
                            null,
                            java.util.List.of(),
                            filtered.excluded().size(),
                            null);
        } else {
            try {
                calculated =
                        engine.calculate(
                                new EngineRequest(
                                        1, scenarioId, goals, filtered.candidates(), filtered.excluded().size()));
            } catch (SelectionEngineException error) {
                throw new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE, "SELECTION_ENGINE_UNAVAILABLE", "Selection engine unavailable");
            }
        }
        if (calculated == null
                || calculated.status() == EngineResult.Status.ERROR
                || (!filtered.candidates().isEmpty() && calculated.status() != EngineResult.Status.SUCCESS)) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE, "SELECTION_ENGINE_UNAVAILABLE", "Selection engine unavailable");
        }
        return store.save(owner, input, filtered, calculated);
    }

    public SelectionResponse get(UUID owner, UUID id) {
        return store.get(owner, id);
    }

    public SelectionHistoryResponse list(UUID owner, int page, int size) {
        return store.list(owner, page, size);
    }

    public SelectionHistoryView historyForBrowser(UUID owner, int page, int size) {
        return store.historyForBrowser(owner, page, size);
    }
}
