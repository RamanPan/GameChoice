package ru.coursework.gameselector.scenario.application;

import java.time.Clock;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.auth.infrastructure.persistence.UserRepository;
import ru.coursework.gameselector.scenario.domain.CriterionCode;
import ru.coursework.gameselector.scenario.domain.CriterionGoal;
import ru.coursework.gameselector.scenario.infrastructure.persistence.*;
import ru.coursework.gameselector.shared.application.ApiException;

@Service
@Validated
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class ScenarioService {
    private final SelectionScenarioRepository scenarios;
    private final UserRepository users;
    private final ScenarioValidator validator;
    private final ScenarioMapper mapper;
    private final Clock clock;
    public ScenarioService(SelectionScenarioRepository scenarios, UserRepository users, ScenarioValidator validator,
            ScenarioMapper mapper, Clock clock) {
        this.scenarios = scenarios; this.users = users; this.validator = validator; this.mapper = mapper;
        this.clock = clock;
    }
    @Transactional
    public ScenarioResponse create(@NotNull UUID owner, @NotNull @Valid ScenarioCreateRequest request) {
        var goals = request.criteria().stream().map(ScenarioCriterionRequest::toGoal).toList();
        validator.requireValid(validator.issues(goals, request.preferredGenreIds(), request.filters(), false));
        var account = users.findById(owner).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        var scenario = new SelectionScenarioEntity(account, name(request.name()));
        scenario.getAudit().initialize(clock.instant());
        scenario.setFilters(mapper.filtersJson(request.filters()));
        replaceCriteria(scenario, goals);
        replacePreferred(scenario, request.preferredGenreIds());
        scenarios.saveAndFlush(scenario);
        return mapper.response(scenario);
    }
    @Transactional(readOnly = true)
    public ScenarioPageResponse list(@NotNull UUID owner, int page, int size) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw invalid("page", "page >= 0 and size 1..50 are required; offset must fit a 32-bit integer");
        }
        var result = scenarios.findAllByOwnerId(owner, PageRequest.of(page, size));
        return new ScenarioPageResponse(result.getContent().stream().map(mapper::summary).toList(),
                page, size, result.getTotalElements(), result.getTotalPages());
    }
    @Transactional(readOnly = true)
    public ScenarioResponse get(@NotNull UUID owner, @NotNull UUID id) { return mapper.response(owned(owner, id)); }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ScenarioBrowserPage listForBrowser(@NotNull UUID owner,int page,int size){
        var found=list(owner,page,size);Map<UUID,Long> counts=new HashMap<>();
        if(!found.content().isEmpty()){
            scenarios.activeCounts(owner,found.content().stream().map(ScenarioPageResponse.Summary::id).toList())
                    .forEach(row->counts.put(row.scenarioId(),row.activeCount()));
        }
        return new ScenarioBrowserPage(found,counts);
    }

    @Transactional
    public ScenarioResponse patch(@NotNull UUID owner, @NotNull UUID id, @NotNull @Valid ScenarioPatchRequest patch) {
        var scenario = owned(owner, id);
        if (scenario.getVersion() != patch.getVersion()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Scenario has changed; reload its current version");
        }
        var goals = patch.getCriteria() == null ? mapper.goals(scenario) : patch.getCriteria().stream().map(ScenarioCriterionRequest::toGoal).toList();
        var preferred = patch.getPreferredGenreIds() == null ? mapper.preferredIds(scenario) : patch.getPreferredGenreIds();
        var filters = patch.getFilters() == null ? mapper.filters(scenario) : patch.getFilters();
        validator.requireValid(validator.issues(goals, preferred, filters, false));
        if (patch.getName() != null) { scenario.setName(name(patch.getName())); }
        if (patch.getCriteria() != null) { replaceCriteria(scenario, goals); }
        if (patch.getPreferredGenreIds() != null) { replacePreferred(scenario, preferred); }
        if (patch.getFilters() != null) { scenario.setFilters(mapper.filtersJson(filters)); }
        if (patch.getName() != null || patch.getCriteria() != null || patch.getPreferredGenreIds() != null || patch.getFilters() != null) {
            scenario.getAudit().touch(clock.instant());
        }
        scenarios.flush();
        return mapper.response(scenario);
    }
    @Transactional
    public void delete(@NotNull UUID owner, @NotNull UUID id) {
        scenarios.delete(owned(owner, id));
        scenarios.flush();
    }
    @Transactional
    public ScenarioResponse copy(@NotNull UUID owner, @NotNull UUID id, @Valid ScenarioCopyRequest request) {
        var source = owned(owner, id);
        validator.requireValid(validator.issues(mapper.goals(source), mapper.preferredIds(source), mapper.filters(source), false));
        String copyName = request != null && request.name() != null ? name(request.name()) : copyName(source.getName());
        var copy = new SelectionScenarioEntity(source.getOwner(), copyName);
        copy.getAudit().initialize(clock.instant());
        copy.setFilters(source.getFilters());
        replaceCriteria(copy, mapper.goals(source));
        copy.replacePreferredGenres(source.getPreferredGenres());
        scenarios.saveAndFlush(copy);
        return mapper.response(copy);
    }
    @Transactional(readOnly = true)
    public PreparedScenario prepareForCalculation(@NotNull UUID owner, @NotNull UUID id) {
        var scenario = owned(owner, id);
        var response = mapper.response(scenario);
        validator.requireValid(response.readiness().fieldErrors());
        return new PreparedScenario(response.id(), response.version(), response.name(),
                response.criteria().stream().filter(criterion -> criterion.goal().enabled()).toList(),
                response.preferredGenres(), response.filters());
    }
    private SelectionScenarioEntity owned(UUID owner, UUID id) {
        return scenarios.findByIdAndOwnerId(id, owner).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "SCENARIO_NOT_FOUND", "Scenario not found"));
    }
    private void replacePreferred(SelectionScenarioEntity scenario, Set<Long> ids) {
        scenario.replacePreferredGenres(validator.preferredSnapshots(ids).stream()
                .map(genre -> new PreferredGenreSnapshot(genre.getId(), genre.getName())).toList());
    }
    private void replaceCriteria(SelectionScenarioEntity scenario, List<CriterionGoal> goals) {
        Map<CriterionCode, ScenarioCriterionEntity> existing = new EnumMap<>(CriterionCode.class);
        scenario.getCriteria().forEach(row -> existing.put(row.getCode(), row));
        Set<CriterionCode> retained = EnumSet.noneOf(CriterionCode.class);
        for (CriterionGoal goal : goals) {
            retained.add(goal.code());
            var row = existing.get(goal.code());
            if (row == null) {
                row = new ScenarioCriterionEntity(goal.code(), goal.goalType(), goal.target(), goal.min(), goal.max(), goal.weight());
                scenario.addCriterion(row);
            }
            row.setEnabled(goal.enabled()); row.setWeight(goal.weight());
            row.setTargetValue(goal.target()); row.setMinValue(goal.min()); row.setMaxValue(goal.max());
        }
        new ArrayList<>(scenario.getCriteria()).stream().filter(row -> !retained.contains(row.getCode())).forEach(scenario::removeCriterion);
    }
    private String name(String value) {
        String normalized = value.strip();
        if (normalized.isBlank() || normalized.length() > 200) { throw invalid("name", "Name must contain 1..200 characters"); }
        return normalized;
    }
    private String copyName(String original) {
        String value = "Копия: " + original;
        if (value.length() <= 200) { return value; }
        int end = Character.isHighSurrogate(value.charAt(199)) ? 199 : 200;
        return value.substring(0, end);
    }
    private ApiException invalid(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid scenario settings", Map.of(field, message));
    }
}
