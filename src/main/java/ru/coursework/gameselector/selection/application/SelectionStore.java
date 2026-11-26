package ru.coursework.gameselector.selection.application;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.*;

import org.springframework.data.domain.PageRequest;
import org.springframework.context.ApplicationEventPublisher;
import ru.coursework.gameselector.selection.domain.SelectionCalculated;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import ru.coursework.gameselector.auth.infrastructure.persistence.UserEntity;
import ru.coursework.gameselector.catalog.application.*;
import ru.coursework.gameselector.catalog.infrastructure.persistence.*;
import ru.coursework.gameselector.scenario.application.*;
import ru.coursework.gameselector.scenario.infrastructure.persistence.SelectionScenarioEntity;
import ru.coursework.gameselector.selection.domain.SelectionStatus;
import ru.coursework.gameselector.selection.infrastructure.persistence.*;
import ru.coursework.gameselector.shared.application.ApiException;

@Component
public class SelectionStore {
    public record Input(PreparedScenario scenario, ScenarioResponse sourceScenario, List<GameResponse> catalog) {
    }

    public record History(List<Summary> content, int page, int size, long totalElements, int totalPages) {
    }

    public record Summary(UUID id, UUID scenarioId, java.time.Instant calculatedAt, SelectionStatus status,
                          Long selectedGameId, int excludedCount) {
    }

    private final ScenarioService scenarios;
    private final GameRepository games;
    private final GameMapper mapper;
    private final SelectionResultRepository results;
    private final ObjectMapper json;
    private final EntityManager em;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public SelectionStore(ScenarioService scenarios, GameRepository games, GameMapper mapper,
                          SelectionResultRepository results, ObjectMapper json, EntityManager em, Clock clock,
                          ApplicationEventPublisher events) {
        this.scenarios = scenarios;
        this.games = games;
        this.mapper = mapper;
        this.results = results;
        this.json = json;
        this.em = em;
        this.clock = clock;
        this.events = events;
    }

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

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SelectionResponse save(UUID owner, Input input, SelectionFilter.Evaluated filtered, EngineResult calculated) {
        var scenario = em.find(SelectionScenarioEntity.class, input.scenario().id(), LockModeType.PESSIMISTIC_READ);
        if (scenario != null && !scenario.getOwner().getId().equals(owner)) {
            throw notFound();
        }
        Map<Long, GameEntity> live = new HashMap<>();
        // Deterministic lock order; missing live games are represented solely by their historical ID/snapshot.
        if (!filtered.candidates().isEmpty()) {
            em.createQuery("select g from GameEntity g where g.id in :ids order by g.id", GameEntity.class)
                .setParameter("ids", filtered.candidates().stream().map(EngineRequest.Candidate::gameId).toList())
                .setLockMode(LockModeType.PESSIMISTIC_READ).getResultList().forEach(game -> live.put(game.getId(), game));
        }
        Map<Long, GameResponse> catalog = new HashMap<>();
        input.catalog().forEach(game -> catalog.put(game.id(), game));
        ObjectNode snapshot = json.createObjectNode().put("schemaVersion", 1)
            .put("algorithmVersion", "chebyshev-binary64-v1").put("scenarioId", input.scenario().id().toString());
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
        var result = new SelectionResultEntity(em.getReference(UserEntity.class, owner), input.scenario().id(),
            scenario, clock.instant(), calculated.status() == EngineResult.Status.SUCCESS ? SelectionStatus.SUCCESS
            : SelectionStatus.NO_ALTERNATIVES, calculated.selectedGameId(), live.get(calculated.selectedGameId()),
            snapshot, json.valueToTree(filtered.excluded()), null);
        int rank = 0;
        for (var item : calculated.ranking()) {
            ObjectNode actual = json.createObjectNode();
            item.deviationsByCriterion().forEach((code, value) -> actual.put(code.name(), value.actual()));
            result.addItem(new ResultItemEntity(++rank, item.gameId(), live.get(item.gameId()),
                BigDecimal.valueOf(item.maxDeviation()), BigDecimal.valueOf(item.sumDeviation()),
                json.valueToTree(catalog.get(item.gameId())), actual, json.valueToTree(item.deviationsByCriterion())));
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
    public History list(UUID owner, int page, int size) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid pagination", Map.of("page", "page>=0, size1..50"));
        }
        var found = results.findAllByOwnerIdOrderByCalculatedAtDescIdAsc(owner, PageRequest.of(page, size));
        return new History(found.map(result -> new Summary(result.getId(), result.getOriginalScenarioId(),
            result.getCalculatedAt(), result.getStatus(), result.getSelectedGameOriginalId(), result.getExcludedCount())).getContent(),
            page, size, found.getTotalElements(), found.getTotalPages());
    }

    private SelectionResponse response(SelectionResultEntity result) {
        Map<String, Long> counts = new TreeMap<>();
        result.getExclusionReasons().forEach(game -> game.path("reasons").forEach(reason -> counts.merge(reason.asText(), 1L, Long::sum)));
        var ranking = result.getItems().stream().map(item -> {
            List<String> limiting = new ArrayList<>();
            item.getDeviations().fields().forEachRemaining(entry -> {
                if (Double.compare(entry.getValue().path("weightedDeviation").asDouble(), item.getMaxDeviation().doubleValue()) == 0) {
                    limiting.add(entry.getKey());
                }
            });
            Collections.sort(limiting);
            return new SelectionResponse.Alternative(item.getRank(), item.getOriginalGameId(), item.getGameSnapshot(),
                item.getMaxDeviation(), item.getSumDeviation(), List.copyOf(limiting), item.getActualValues(), item.getDeviations());
        }).toList();
        return new SelectionResponse(result.getId(), result.getOriginalScenarioId(), result.getCalculatedAt(), result.getStatus(),
            result.getSelectedGameOriginalId(), ranking.isEmpty() ? null : ranking.getFirst().game(), result.getExcludedCount(),
            Map.copyOf(counts), result.getExclusionReasons(), result.getSnapshot(), ranking);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "SELECTION_NOT_FOUND", "Selection not found");
    }

    public record BrowserHistory(java.util.List<HistoryRow> content, int page, int size, long totalElements,
                                 int totalPages) {
    }

    public record HistoryRow(UUID id, UUID scenarioId, java.time.Instant date, String scenarioName, String winner,
                             BigDecimal z, SelectionStatus status, boolean scenarioAvailable) {
    }

    @Transactional(readOnly = true)
    public BrowserHistory historyForBrowser(UUID owner, int page, int size) {
        var listing = list(owner, page, size);
        var ids = listing.content().stream().map(Summary::id).toList();
        if (ids.isEmpty())
            return new BrowserHistory(java.util.List.of(), page, size, listing.totalElements(), listing.totalPages());
        Map<UUID, ResultItemEntity> winners = new HashMap<>();
        em.createQuery("select i from ResultItemEntity i where i.result.id in :ids and i.rank=1", ResultItemEntity.class)
            .setParameter("ids", ids).getResultList().forEach(item -> winners.put(item.getResult().getId(), item));
        Map<UUID, SelectionResultEntity> roots = new HashMap<>();
        results.findAllById(ids).forEach(result -> roots.put(result.getId(), result));
        var rows = listing.content().stream().map(summary -> {
            var root = roots.get(summary.id());
            var winner = winners.get(summary.id());
            return new HistoryRow(summary.id(), summary.scenarioId(), summary.calculatedAt(), root.getSnapshot().path("scenario").path("name").asText("Сценарий"),
                winner == null ? null : winner.getGameSnapshot().path("title").asText(), winner == null ? null : winner.getMaxDeviation(), summary.status(), root.getScenario() != null);
        }).toList();
        return new BrowserHistory(rows, page, size, listing.totalElements(), listing.totalPages());
    }
}
