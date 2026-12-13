package ru.coursework.gameselector.service.selection;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import ru.coursework.gameselector.client.python.EngineRequest;
import ru.coursework.gameselector.client.python.EngineResult;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse;
import ru.coursework.gameselector.dto.response.selection.SelectionHistoryResponse;
import ru.coursework.gameselector.dto.response.selection.SelectionHistoryResponse.Summary;
import ru.coursework.gameselector.dto.response.selection.SelectionResponse;
import ru.coursework.gameselector.dto.view.selection.SelectionHistoryView;
import ru.coursework.gameselector.dto.view.selection.SelectionHistoryView.HistoryRow;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.entity.selection.ResultItemEntity;
import ru.coursework.gameselector.entity.selection.SelectionResultEntity;
import ru.coursework.gameselector.enums.selection.SelectionStatus;
import ru.coursework.gameselector.event.SelectionCalculated;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.mapper.catalog.GameMapper;
import ru.coursework.gameselector.mapper.selection.SelectionMapper;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.selection.SelectionResultRepository;
import ru.coursework.gameselector.service.scenario.PreparedScenario;
import ru.coursework.gameselector.service.scenario.ScenarioService;

/**
 * Читает согласованный снимок данных для расчёта и сохраняет историю подбора отдельно от текущего
 * состояния каталога.
 */
@Component
public class SelectionStore {
    /** Объединяет подготовленные цели, исходный сценарий и каталог, прочитанные в одной транзакции. */
    public record Input(PreparedScenario scenario, ScenarioResponse sourceScenario, List<GameResponse> catalog) {}

    private final SelectionMapper selectionMapper;
    private final ScenarioService scenarios;
    private final GameRepository games;
    private final GameMapper mapper;
    private final SelectionResultRepository results;
    private final ObjectMapper json;
    private final EntityManager em;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public SelectionStore(
            ScenarioService scenarios,
            GameRepository games,
            GameMapper mapper,
            SelectionResultRepository results,
            ObjectMapper json,
            EntityManager em,
            Clock clock,
            ApplicationEventPublisher events,
            SelectionMapper selectionMapper) {
        this.selectionMapper = selectionMapper;
        this.scenarios = scenarios;
        this.games = games;
        this.mapper = mapper;
        this.results = results;
        this.json = json;
        this.em = em;
        this.clock = clock;
        this.events = events;
    }

    /**
     * Читает условия сценария и характеристики игр в одной транзакции с повторяемым чтением. Загружает
     * коллекции до выхода из транзакции, чтобы фильтрация могла выполняться без обращения к базе.
     *
     * @param owner идентификатор владельца
     * @param scenarioId идентификатор сценария
     * @return согласованные входные данные для расчёта и последующего сохранения
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, propagation = Propagation.REQUIRES_NEW)
    public Input snapshot(UUID owner, UUID scenarioId) {
        var scenario = scenarios.prepareForCalculation(owner, scenarioId);
        var source = scenarios.get(owner, scenarioId);
        var catalog = games.findSelectionCatalog();
        games.initializeSelectionPlatforms();
        games.initializeSelectionLanguages();
        games.initializeSelectionModes();
        return new Input(scenario, source, catalog.stream().map(mapper::response).toList());
    }

    /**
     * Записывает результат и позиции рейтинга в отдельной транзакции. Для игры, удалённой за время
     * расчёта, сохраняет исторический идентификатор и снимок карточки. После записи публикует событие
     * {@link SelectionCalculated}.
     *
     * @param owner идентификатор владельца результата
     * @param input исходные данные на момент запуска
     * @param filtered состав кандидатов и причины исключения остальных игр
     * @param calculated итог ранжирования или результат без альтернатив
     * @return сохранённый подбор с присвоенным идентификатором
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SelectionResponse save(
            UUID owner, Input input, SelectionFilter.Evaluated filtered, EngineResult calculated) {
        var scenario = em.find(SelectionScenarioEntity.class, input.scenario().id(), LockModeType.PESSIMISTIC_READ);
        if (scenario != null && !scenario.getOwner().getId().equals(owner)) {
            throw notFound();
        }
        Map<Long, GameEntity> live = new HashMap<>();
        // Deterministic lock order; missing live games are represented solely by their historical ID/snapshot.
        if (!filtered.candidates().isEmpty()) {
            em.createQuery("select g from GameEntity g where g.id in :ids order by g.id", GameEntity.class)
                    .setParameter("ids", filtered.candidates().stream().map(EngineRequest.Candidate::gameId).toList())
                    .setLockMode(LockModeType.PESSIMISTIC_READ)
                    .getResultList()
                    .forEach(game -> live.put(game.getId(), game));
        }
        Map<Long, GameResponse> catalog = new HashMap<>();
        input.catalog().forEach(game -> catalog.put(game.id(), game));
        ObjectNode snapshot =
                json.createObjectNode()
                        .put("schemaVersion", 1)
                        .put("algorithmVersion", "chebyshev-binary64-v1")
                        .put("scenarioId", input.scenario().id().toString());
        snapshot.set("scenario", json.valueToTree(input.sourceScenario()));
        snapshot.set("criterionGoals", json.valueToTree(input.sourceScenario().criteria()));
        snapshot.set("filters", json.valueToTree(input.scenario().filters()));
        snapshot.set("preferredGenres", json.valueToTree(input.scenario().preferredGenres()));
        ArrayNode candidates = snapshot.putArray("candidates");
        for (var candidate : filtered.candidates()) {
            ObjectNode item = candidates.addObject().put("gameId", candidate.gameId());
            item.set("game", json.valueToTree(catalog.get(candidate.gameId())));
            item.set("values", json.valueToTree(candidate.values()));
        }
        var result =
                new SelectionResultEntity(
                        em.getReference(UserEntity.class, owner),
                        input.scenario().id(),
                        scenario,
                        clock.instant(),
                        calculated.status() == EngineResult.Status.SUCCESS
                                ? SelectionStatus.SUCCESS
                                : SelectionStatus.NO_ALTERNATIVES,
                        calculated.selectedGameId(),
                        live.get(calculated.selectedGameId()),
                        snapshot,
                        json.valueToTree(filtered.excluded()),
                        null);
        int rank = 0;
        for (var item : calculated.ranking()) {
            ObjectNode actual = json.createObjectNode();
            item.deviationsByCriterion().forEach((code, value) -> actual.put(code.name(), value.actual()));
            result.addItem(
                    new ResultItemEntity(
                            ++rank,
                            item.gameId(),
                            live.get(item.gameId()),
                            BigDecimal.valueOf(item.maxDeviation()),
                            BigDecimal.valueOf(item.sumDeviation()),
                            json.valueToTree(catalog.get(item.gameId())),
                            actual,
                            json.valueToTree(item.deviationsByCriterion())));
        }
        results.saveAndFlush(result);
        events.publishEvent(new SelectionCalculated(result.getId(), result.getStatus(), calculated.ranking().size()));
        return response(result);
    }

    @Transactional(readOnly = true)
    public SelectionResponse get(UUID owner, UUID id) {
        return response(results.findByIdAndOwnerId(id, owner).orElseThrow(this::notFound));
    }

    @Transactional(readOnly = true)
    public SelectionHistoryResponse list(UUID owner, int page, int size) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Invalid pagination",
                    Map.of("page", "page>=0, size1..50"));
        }
        var found = results.findAllByOwnerIdOrderByCalculatedAtDescIdAsc(owner, PageRequest.of(page, size));
        return new SelectionHistoryResponse(
                found.map(selectionMapper::summary).getContent(),
                page,
                size,
                found.getTotalElements(),
                found.getTotalPages());
    }

    /**
     * Восстанавливает рейтинг по сохранённым данным. Для каждой игры находит все критерии, на которых
     * достигнут максимум. Одну игру можно учесть сразу в нескольких группах причин исключения.
     *
     * @param result сохранённый расчёт
     * @return подробный результат с ограничивающими критериями и числом исключений по каждой причине
     */
    private SelectionResponse response(SelectionResultEntity result) {
        Map<String, Long> counts = new TreeMap<>();
        result.getExclusionReasons()
                .forEach(game -> game.path("reasons").forEach(reason -> counts.merge(reason.asText(), 1L, Long::sum)));
        var ranking =
                result.getItems().stream()
                        .map(item -> {
                            List<String> limiting = new ArrayList<>();
                            item.getDeviations()
                                    .fields()
                                    .forEachRemaining(entry -> {
                                        if (Double.compare(
                                                        entry.getValue().path("weightedDeviation").asDouble(),
                                                        item.getMaxDeviation().doubleValue())
                                                == 0) {
                                            limiting.add(entry.getKey());
                                        }
                                    });
                            Collections.sort(limiting);
                            return selectionMapper.alternative(item, List.copyOf(limiting));
                        })
                        .toList();
        return selectionMapper.response(
                result, ranking.isEmpty() ? null : ranking.getFirst().game(), Map.copyOf(counts), ranking);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "SELECTION_NOT_FOUND", "Selection not found");
    }

    /**
     * Загружает победителей сразу для всей страницы истории. Названия сценариев и игр берёт из снимков на
     * момент расчёта.
     *
     * @param owner идентификатор владельца истории
     * @param page номер страницы с нуля
     * @param size число строк от 1 до 50
     * @return строки истории с признаком доступности исходного сценария
     */
    @Transactional(readOnly = true)
    public SelectionHistoryView historyForBrowser(UUID owner, int page, int size) {
        var listing = list(owner, page, size);
        var ids = listing.content().stream().map(Summary::id).toList();
        if (ids.isEmpty())
            return new SelectionHistoryView(
                    java.util.List.of(), page, size, listing.totalElements(), listing.totalPages());
        Map<UUID, ResultItemEntity> winners = new HashMap<>();
        em.createQuery(
                        "select i from ResultItemEntity i where i.result.id in :ids and i.rank=1",
                        ResultItemEntity.class)
                .setParameter("ids", ids)
                .getResultList()
                .forEach(item -> winners.put(item.getResult().getId(), item));
        Map<UUID, SelectionResultEntity> roots = new HashMap<>();
        results.findAllById(ids).forEach(result -> roots.put(result.getId(), result));
        var rows =
                listing.content().stream()
                        .map(summary -> {
                            var root = roots.get(summary.id());
                            var winner = winners.get(summary.id());
                            return new HistoryRow(
                                    summary.id(),
                                    summary.scenarioId(),
                                    summary.calculatedAt(),
                                    root.getSnapshot().path("scenario").path("name").asText("Сценарий"),
                                    winner == null ? null : winner.getGameSnapshot().path("title").asText(),
                                    winner == null ? null : winner.getMaxDeviation(),
                                    summary.status(),
                                    root.getScenario() != null);
                        })
                        .toList();
        return new SelectionHistoryView(rows, page, size, listing.totalElements(), listing.totalPages());
    }
}
