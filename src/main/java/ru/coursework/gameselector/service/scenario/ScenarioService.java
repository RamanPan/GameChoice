package ru.coursework.gameselector.service.scenario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Clock;
import java.util.*;
import java.util.Comparator;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCopyRequest;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCreateRequest;
import ru.coursework.gameselector.dto.request.scenario.ScenarioPatchRequest;
import ru.coursework.gameselector.dto.response.scenario.ScenarioPageResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse;
import ru.coursework.gameselector.dto.view.scenario.ScenarioBrowserPage;
import ru.coursework.gameselector.entity.embedded.scenario.PreferredGenreSnapshot;
import ru.coursework.gameselector.entity.scenario.ScenarioCriterionEntity;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.exception.InvalidCriterionException;
import ru.coursework.gameselector.json.scenario.ScenarioFiltersCodec;
import ru.coursework.gameselector.mapper.scenario.ScenarioMapper;
import ru.coursework.gameselector.model.scenario.CriterionGoal;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.scenario.SelectionScenarioRepository;
import ru.coursework.gameselector.validation.scenario.ScenarioValidator;

/** Управляет сценариями пользователя и проверяет их готовность к расчёту. */
@Service
@Validated
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class ScenarioService {
    private final SelectionScenarioRepository scenarios;
    private final UserRepository users;
    private final ScenarioValidator validator;
    private final ScenarioMapper mapper;
    private final Clock clock;
    private final CriterionScalePolicy scales;
    private final ScenarioFiltersCodec filtersCodec;

    public ScenarioService(
            SelectionScenarioRepository scenarios,
            UserRepository users,
            ScenarioValidator validator,
            ScenarioMapper mapper,
            Clock clock,
            CriterionScalePolicy scales,
            ScenarioFiltersCodec filtersCodec) {
        this.scenarios = scenarios;
        this.users = users;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
        this.scales = scales;
        this.filtersCodec = filtersCodec;
    }

    /**
     * Проверяет настройки и сохраняет новый сценарий. Пользователь может сохранить черновик с
     * недостаточным для запуска числом активных целей.
     *
     * @param owner идентификатор создателя сценария
     * @param request имя, цели, жанры и фильтры
     * @return созданный сценарий с оценкой готовности к расчёту
     */
    @Transactional
    public ScenarioResponse create(@NotNull UUID owner, @NotNull @Valid ScenarioCreateRequest request) {
        var goals = request.criteria().stream().map(mapper::goal).toList();
        validator.requireValid(validator.issues(goals, request.preferredGenreIds(), request.filters(), false));
        var account =
                users.findById(owner)
                        .orElseThrow(() ->
                                new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        var scenario = new SelectionScenarioEntity(account, name(request.name()));
        scenario.getAudit().initialize(clock.instant());
        scenario.setFilters(filtersCodec.encode(request.filters()));
        replaceCriteria(scenario, goals);
        replacePreferred(scenario, request.preferredGenreIds());
        scenarios.saveAndFlush(scenario);
        return response(scenario);
    }

    @Transactional(readOnly = true)
    public ScenarioPageResponse list(@NotNull UUID owner, int page, int size) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw invalid("page", "page >= 0 and size 1..50 are required; offset must fit a 32-bit integer");
        }
        var result = scenarios.findAllByOwnerId(owner, PageRequest.of(page, size));
        return new ScenarioPageResponse(
                result.getContent().stream().map(mapper::summary).toList(),
                page,
                size,
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ScenarioResponse get(@NotNull UUID owner, @NotNull UUID id) {
        return response(owned(owner, id));
    }

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ScenarioBrowserPage listForBrowser(@NotNull UUID owner, int page, int size) {
        var found = list(owner, page, size);
        Map<UUID, Long> counts = new HashMap<>();
        if (!found.content().isEmpty()) {
            scenarios
                    .activeCounts(owner, found.content().stream().map(ScenarioPageResponse.Summary::id).toList())
                    .forEach(row -> counts.put(row.getScenarioId(), row.getActiveCount()));
        }
        return new ScenarioBrowserPage(found, counts);
    }

    /**
     * Проверяет версию сценария и согласованность переданных полей с сохранёнными настройками. Переданный
     * список критериев заменяет прежний целиком.
     *
     * @param owner идентификатор владельца
     * @param id идентификатор сценария
     * @param patch ожидаемая версия и изменения
     * @return сценарий после сохранения
     * @throws ApiException если сценарий недоступен, версия устарела или настройки недопустимы
     */
    @Transactional
    public ScenarioResponse patch(@NotNull UUID owner, @NotNull UUID id, @NotNull @Valid ScenarioPatchRequest patch) {
        var scenario = owned(owner, id);
        if (scenario.getVersion() != patch.getVersion()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Scenario has changed; reload its current version");
        }
        var goals =
                patch.getCriteria() == null ? goals(scenario) : patch.getCriteria().stream().map(mapper::goal).toList();
        var preferred = patch.getPreferredGenreIds() == null ? preferredIds(scenario) : patch.getPreferredGenreIds();
        var filters = patch.getFilters() == null ? filtersCodec.decode(scenario.getFilters()) : patch.getFilters();
        validator.requireValid(validator.issues(goals, preferred, filters, false));
        if (patch.getName() != null) {
            scenario.setName(name(patch.getName()));
        }
        if (patch.getCriteria() != null) {
            replaceCriteria(scenario, goals);
        }
        if (patch.getPreferredGenreIds() != null) {
            replacePreferred(scenario, preferred);
        }
        if (patch.getFilters() != null) {
            scenario.setFilters(filtersCodec.encode(filters));
        }
        if (patch.getName() != null
                || patch.getCriteria() != null
                || patch.getPreferredGenreIds() != null
                || patch.getFilters() != null) {
            scenario.getAudit().touch(clock.instant());
        }
        scenarios.flush();
        return response(scenario);
    }

    @Transactional
    public void delete(@NotNull UUID owner, @NotNull UUID id) {
        scenarios.delete(owned(owner, id));
        scenarios.flush();
    }

    /**
     * Создаёт независимую копию целей, фильтров и снимков предпочтительных жанров. Если имя пропущено,
     * формирует его из названия исходного сценария.
     *
     * @param owner идентификатор владельца
     * @param id идентификатор исходного сценария
     * @param request параметры копии или {@code null}
     * @return новый сценарий с собственным идентификатором
     */
    @Transactional
    public ScenarioResponse copy(@NotNull UUID owner, @NotNull UUID id, @Valid ScenarioCopyRequest request) {
        var source = owned(owner, id);
        validator.requireValid(
                validator.issues(goals(source), preferredIds(source), filtersCodec.decode(source.getFilters()), false));
        String copyName = request != null && request.name() != null ? name(request.name()) : copyName(source.getName());
        var copy = new SelectionScenarioEntity(source.getOwner(), copyName);
        copy.getAudit().initialize(clock.instant());
        copy.setFilters(source.getFilters());
        replaceCriteria(copy, goals(source));
        copy.replacePreferredGenres(source.getPreferredGenres());
        scenarios.saveAndFlush(copy);
        return response(copy);
    }

    /**
     * Проверяет принадлежность сценария пользователю и его готовность к запуску. Исключает отключённые
     * критерии до формирования запроса к расчётному модулю.
     *
     * @param owner идентификатор владельца
     * @param id идентификатор сценария
     * @return параметры отбора и активные цели с масштабами нормирования
     * @throws ApiException если сценарий не найден у владельца или содержит ошибки готовности
     */
    @Transactional(readOnly = true)
    public PreparedScenario prepareForCalculation(@NotNull UUID owner, @NotNull UUID id) {
        var scenario = owned(owner, id);
        var response = response(scenario);
        validator.requireValid(response.readiness().fieldErrors());
        return new PreparedScenario(
                response.id(),
                response.version(),
                response.name(),
                response.criteria().stream().filter(criterion -> criterion.goal().enabled()).toList(),
                response.preferredGenres(),
                response.filters());
    }

    private List<CriterionGoal> goals(SelectionScenarioEntity scenario) {
        return scenario.getCriteria().stream()
                .map(mapper::goal)
                .sorted(Comparator.comparing(CriterionGoal::code))
                .toList();
    }

    private Set<Long> preferredIds(SelectionScenarioEntity scenario) {
        return scenario.getPreferredGenres().stream()
                .map(PreferredGenreSnapshot::getId)
                .collect(Collectors.toUnmodifiableSet());
    }

    private ScenarioResponse response(SelectionScenarioEntity scenario) {
        var goals = goals(scenario);
        var filters = filtersCodec.decode(scenario.getFilters());
        var issues = validator.issues(goals, preferredIds(scenario), filters, true);
        var criteria =
                goals.stream()
                        .map(goal -> {
                            java.math.BigDecimal scale = null;
                            try {
                                scale = scales.scale(goal);
                            } catch (InvalidCriterionException ignored) {
                                // A legacy invalid row is readable as an unready draft; never send it to calculation.
                            }
                            return new ScenarioResponse.CriterionResponse(goal, scale);
                        })
                        .toList();
        var preferred =
                scenario.getPreferredGenres().stream()
                        .sorted(Comparator.comparing(PreferredGenreSnapshot::getId))
                        .map(mapper::genre)
                        .toList();
        return mapper.response(
                scenario,
                criteria,
                preferred,
                filters,
                new ScenarioResponse.Readiness(
                        issues.isEmpty(), validator.activeCount(goals), ScenarioValidator.MINIMUM_ACTIVE, issues));
    }

    private SelectionScenarioEntity owned(UUID owner, UUID id) {
        return scenarios
                .findByIdAndOwnerId(id, owner)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCENARIO_NOT_FOUND", "Scenario not found"));
    }

    private void replacePreferred(SelectionScenarioEntity scenario, Set<Long> ids) {
        scenario.replacePreferredGenres(
                validator.preferredSnapshots(ids).stream()
                        .map(genre -> new PreferredGenreSnapshot(genre.getId(), genre.getName()))
                        .toList());
    }

    private void replaceCriteria(SelectionScenarioEntity scenario, List<CriterionGoal> goals) {
        Map<CriterionCode, ScenarioCriterionEntity> existing = new EnumMap<>(CriterionCode.class);
        scenario.getCriteria().forEach(row -> existing.put(row.getCode(), row));
        Set<CriterionCode> retained = EnumSet.noneOf(CriterionCode.class);
        for (CriterionGoal goal : goals) {
            retained.add(goal.code());
            var row = existing.get(goal.code());
            if (row == null) {
                row =
                        new ScenarioCriterionEntity(
                                goal.code(), goal.goalType(), goal.target(), goal.min(), goal.max(), goal.weight());
                scenario.addCriterion(row);
            }
            row.setEnabled(goal.enabled());
            row.setWeight(goal.weight());
            row.setTargetValue(goal.target());
            row.setMinValue(goal.min());
            row.setMaxValue(goal.max());
        }
        new ArrayList<>(scenario.getCriteria())
                .stream().filter(row -> !retained.contains(row.getCode())).forEach(scenario::removeCriterion);
    }

    private String name(String value) {
        String normalized = value.strip();
        if (normalized.isBlank() || normalized.length() > 200) {
            throw invalid("name", "Name must contain 1..200 characters");
        }
        return normalized;
    }

    private String copyName(String original) {
        String value = "Копия: " + original;
        if (value.length() <= 200) {
            return value;
        }
        int end = Character.isHighSurrogate(value.charAt(199)) ? 199 : 200;
        return value.substring(0, end);
    }

    private ApiException invalid(String field, String message) {
        return new ApiException(
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid scenario settings", Map.of(field, message));
    }
}
