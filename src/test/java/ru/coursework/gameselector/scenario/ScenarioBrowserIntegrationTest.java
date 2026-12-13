package ru.coursework.gameselector.scenario;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.dto.form.scenario.ScenarioForm;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;
import ru.coursework.gameselector.security.TestJwtKey;
import ru.coursework.gameselector.service.scenario.PreparedScenario;
import ru.coursework.gameselector.service.scenario.ScenarioService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres-test")
@Testcontainers(disabledWithoutDocker = true)
class ScenarioBrowserIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", TestJwtKey::encoded);
        registry.add("app.python.executable", () -> System.getenv().getOrDefault("PYTHON_EXECUTABLE", "python"));
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired GenreRepository genres;
    @Autowired UserProfileRepository profiles;
    @Autowired JwtEncoder encoder;
    @Autowired ScenarioService service;
    @Autowired ru.coursework.gameselector.repository.scenario.SelectionScenarioRepository scenarios;
    private UUID owner;
    private String bearer;
    private String foreignBearer;
    private Long genre;
    private Long otherGenre;

    @BeforeEach
    void fixtures() {
        jdbc.execute("truncate selection_results, users, genres, games cascade");
        var user = new UserEntity("scenarios@example.test", "$2b$12$" + "a".repeat(53));
        user.addRole(roles.findById(RoleCode.USER).orElseThrow());
        users.saveAndFlush(user);
        owner = user.getId();
        bearer = token(owner, "USER");
        var foreign = new UserEntity("foreign-scenarios@example.test", "$2b$12$" + "a".repeat(53));
        foreign.addRole(roles.findById(RoleCode.ADMIN).orElseThrow());
        users.saveAndFlush(foreign);
        foreignBearer = token(foreign.getId(), "ADMIN");
        genre = genres.saveAndFlush(new GenreEntity("RPG")).getId();
        otherGenre = genres.saveAndFlush(new GenreEntity("Strategy")).getId();
        em.clear();
    }

    private String token(UUID user, String role) {
        var now = Instant.now();
        return "Bearer "
                + encoder.encode(
                                JwtEncoderParameters.from(
                                        JwsHeader.with(MacAlgorithm.HS256).build(),
                                        JwtClaimsSet.builder()
                                                .issuer("game-selector")
                                                .audience(List.of("game-selector"))
                                                .subject(user.toString())
                                                .issuedAt(now)
                                                .expiresAt(now.plusSeconds(900))
                                                .claim("roles", List.of(role))
                                                .build()))
                        .getTokenValue();
    }

    private ObjectNode request(int active) {
        ObjectNode root = json.createObjectNode().put("name", "  Мой сценарий  ");
        root.putArray("preferredGenreIds").add(genre);
        var goals = root.putArray("criteria");
        int i = 0;
        for (var code : CriterionCode.values()) {
            var goal =
                    goals.addObject()
                            .put("code", code.name())
                            .put("goalType", code.goalType().name())
                            .put("enabled", i++ < active)
                            .put("weight", 3);
            if (code == CriterionCode.MAIN_STORY_HOURS) {
                goal.put("min", 10).put("max", 30);
            } else {
                goal.put(
                        "target",
                        switch (code) {
                            case PRICE_RUB -> 2500;
                            case DISK_GB -> 120;
                            case DIFFICULTY -> 3;
                            case RELEASE_YEAR -> 2020;
                            default -> 80;
                        });
            }
        }
        return root;
    }

    private ObjectNode criterion(ObjectNode root, CriterionCode code) {
        for (var item : root.withArray("criteria")) {
            if (item.get("code").asText().equals(code.name())) {
                return (ObjectNode) item;
            }
        }
        throw new AssertionError(code);
    }

    private JsonNode send(MockHttpServletRequestBuilder request, JsonNode body, int expected) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        var result = mvc.perform(request.header("Authorization", bearer)).andExpect(status().is(expected)).andReturn();
        return result.getResponse().getContentAsByteArray().length == 0
                ? null
                : json.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode create(ObjectNode body) throws Exception {
        return send(post("/api/v1/scenarios"), body, 201);
    }

    private ObjectNode patchBody(JsonNode scenario) {
        return json.createObjectNode().put("version", scenario.get("version").longValue());
    }

    private PreparedScenario prepare(UUID id) {
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                owner, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        try {
            return service.prepareForCalculation(owner, id);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Autowired GameRepository games;

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    ru.coursework.gameselector.client.python.PythonSelectionEngine engine;

    private jakarta.servlet.http.Cookie cookie() {
        return new jakarta.servlet.http.Cookie("game_selector_token", bearer.substring(7));
    }

    private jakarta.servlet.http.Cookie foreign() {
        return new jakarta.servlet.http.Cookie("game_selector_token", foreignBearer.substring(7));
    }

    private MockHttpServletRequestBuilder form(String path, int active, jakarta.servlet.http.Cookie actor) {
        var request =
                post(path)
                        .cookie(actor)
                        .with(
                                org.springframework.security.test.web.servlet.request
                                        .SecurityMockMvcRequestPostProcessors.csrf())
                        .param("name", "Browser scenario")
                        .param("version", "0")
                        .param("preferredGenreIds", genre.toString());
        for (int i = 0; i < 8; i++) {
            var code = CriterionCode.values()[i];
            String prefix = "rows[" + i + "].";
            request.param(prefix + "enabled", Boolean.toString(i < active)).param(prefix + "weight", "1");
            if (code == CriterionCode.MAIN_STORY_HOURS) {
                request.param(prefix + "min", "10").param(prefix + "max", "20");
            } else
                request.param(
                        prefix + "target",
                        switch (code) {
                            case PRICE_RUB -> "2000";
                            case DISK_GB -> "100";
                            case DIFFICULTY -> "3";
                            case RELEASE_YEAR -> "2020";
                            default -> "80";
                        });
        }
        return request;
    }

    private UUID createHtml(int active) throws Exception {
        var created =
                mvc.perform(form("/scenarios", active, cookie())).andExpect(status().is3xxRedirection()).andReturn();
        String location = created.getResponse().getRedirectedUrl();
        return UUID.fromString(location.split("/")[2]);
    }

    private void fixtureGame() {
        var game = new GameEntity("UI candidate", 2020, new BigDecimal("1000"), new BigDecimal("20"));
        game.setPlayerRating(90);
        game.setCriticRating(90, "TEST", Instant.parse("2026-01-01T00:00:00Z"));
        game.setMainStoryHours(new BigDecimal("15"));
        game.setDifficulty(3);
        game.addGenre(genres.findById(genre).orElseThrow());
        game.addPlatform("WINDOWS");
        game.addLanguage("ru");
        game.addMode("SINGLE_PLAYER");
        game.setAgeRating("12+");
        game.setDataSource("TEST");
        game.setDataUpdatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        games.saveAndFlush(game);
    }

    private void successEngine() {
        org.mockito.Mockito.when(engine.calculate(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(call -> {
                    assertThat(
                                    org.springframework.transaction.support.TransactionSynchronizationManager
                                            .isActualTransactionActive())
                            .isFalse();
                    var input = (ru.coursework.gameselector.client.python.EngineRequest) call.getArgument(0);
                    var items =
                            input.candidates().stream()
                                    .map(candidate -> {
                                        java.util.Map<
                                                        CriterionCode,
                                                        ru.coursework.gameselector.client.python.EngineResult.Deviation>
                                                deviations = new EnumMap<>(CriterionCode.class);
                                        input.criterionGoals()
                                                .forEach(goal ->
                                                        deviations.put(
                                                                goal.code(),
                                                                new ru.coursework.gameselector.client.python
                                                                        .EngineResult.Deviation(
                                                                        candidate
                                                                                .values()
                                                                                .get(goal.code())
                                                                                .doubleValue(),
                                                                        0.0,
                                                                        goal.scale().doubleValue(),
                                                                        goal.weight(),
                                                                        0.0)));
                                        return new ru.coursework.gameselector.client.python.EngineResult.Item(
                                                candidate.gameId(), 0.0, 0.0, deviations);
                                    })
                                    .toList();
                    return new ru.coursework.gameselector.client.python.EngineResult(
                            ru.coursework.gameselector.client.python.EngineResult.Status.SUCCESS,
                            items.getFirst().gameId(),
                            items,
                            input.excludedCount(),
                            null);
                });
    }

    @Test
    void rendersEightGoalsAndWorkingMutationForms() throws Exception {
        mvc.perform(get("/scenarios/new").cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(view().name("scenario/form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("DISK_GB")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("rows[7].target")));
        mvc.perform(get("/scenarios").cookie(cookie())).andExpect(status().isOk());
        mvc.perform(get("/scenarios/new")).andExpect(status().is3xxRedirection());
    }

    @Test
    void newScenarioUsesProfileOnceAndKeepsSavedChoicesIndependent() throws Exception {
        jdbc.update("""
                insert into user_profiles(user_id, display_name, preferred_languages, preferred_platforms)
                values (?, 'Player', '["ru","de"]', '["PS5","WINDOWS"]')
                """, owner);
        jdbc.update("insert into profile_preferred_genres(user_id, genre_id) values (?, ?)", owner, otherGenre);
        var initial = mvc.perform(get("/scenarios/new").cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("prefilled", true))
                .andReturn();
        var form = (ScenarioForm) initial.getModelAndView().getModel().get("scenarioForm");
        assertThat(form.getPreferredGenreIds()).containsExactly(otherGenre);
        assertThat(form.getAllowedLanguages()).containsExactlyInAnyOrder("ru", "de");
        assertThat(form.getAllowedPlatforms()).containsExactlyInAnyOrder("PS5", "WINDOWS");
        assertThat(form.getRows()).hasSize(8);
        assertThat(initial.getResponse().getContentAsString())
                .contains("value=\"PS5\" selected=\"selected\"", "value=\"de\" selected=\"selected\"",
                        "value=\"" + otherGenre + "\" selected=\"selected\">Стратегии");

        var failed = mvc.perform(form("/scenarios", 8, cookie()).param("allowedLanguages", "unknown"))
                .andExpect(status().isBadRequest())
                .andReturn();
        var rejected = (ScenarioForm) failed.getModelAndView().getModel().get("scenarioForm");
        assertThat(rejected.getAllowedPlatforms()).isEmpty();
        assertThat(rejected.getPreferredGenreIds()).containsExactly(genre);

        var id = createHtml(8);
        jdbc.update("update user_profiles set preferred_languages='[\"pl\"]' where user_id=?", owner);
        var edit = mvc.perform(get("/scenarios/" + id + "/edit").cookie(cookie()))
                .andExpect(status().isOk())
                .andReturn();
        var saved = (ScenarioForm) edit.getModelAndView().getModel().get("scenarioForm");
        assertThat(saved.getPreferredGenreIds()).containsExactly(genre);
        assertThat(saved.getAllowedLanguages()).isEmpty();
        assertThat(saved.getAllowedPlatforms()).isEmpty();
        var next = mvc.perform(get("/scenarios/new").cookie(cookie())).andReturn();
        var fresh = (ScenarioForm) next.getModelAndView().getModel().get("scenarioForm");
        assertThat(fresh.getAllowedLanguages()).containsExactly("pl");
        assertThat(fresh.getPreferredGenreIds()).containsExactly(otherGenre);
    }

    @Test
    void savesAllEightGoalsFiltersAndCopiesIndependentScenario() throws Exception {
        var request =
                form("/scenarios", 8, cookie())
                        .param("allowedPlatforms", "WINDOWS", "LINUX")
                        .param("allowedLanguages", "ru", "en")
                        .param("allowedModes", "SINGLE_PLAYER", "COOPERATIVE")
                        .param("allowedAgeRatings", "12+", "16+")
                        .param("excludedGenreIds", otherGenre.toString());
        var result = mvc.perform(request).andExpect(status().is3xxRedirection()).andReturn();
        UUID id = UUID.fromString(result.getResponse().getRedirectedUrl().split("/")[2]);
        var stored = scenarios.findByIdAndOwnerId(id, owner).orElseThrow();
        assertThat(stored.getCriteria()).hasSize(8);
        assertThat(stored.getFilters().path("allowedPlatforms")).hasSize(2);
        var list = mvc.perform(get("/scenarios").cookie(cookie())).andExpect(status().isOk()).andReturn();
        assertThat(list.getResponse().getContentAsString()).contains("Browser scenario", "8");
        var copied =
                mvc.perform(
                                post("/scenarios/" + id + "/copy")
                                        .cookie(cookie())
                                        .with(
                                                org.springframework.security.test.web.servlet.request
                                                        .SecurityMockMvcRequestPostProcessors.csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andReturn();
        assertThat(copied.getResponse().getRedirectedUrl()).doesNotContain(id.toString());
        mvc.perform(
                        post("/scenarios/" + id + "/delete")
                                .cookie(cookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(scenarios.existsById(id)).isFalse();
    }

    @Test
    void fiveGoalsSaveAsDraftButRunIsRejectedBeforeEngine() throws Exception {
        UUID id = createHtml(5);
        mvc.perform(
                        post("/scenarios/" + id + "/run")
                                .cookie(cookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("scenario/form"));
        org.mockito.Mockito.verifyNoInteractions(engine);
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isZero();
    }

    @Test
    void listsScenariosWithNoActiveCriteria() throws Exception {
        UUID id = createHtml(0);
        mvc.perform(get("/scenarios").cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("counts", org.hamcrest.Matchers.hasEntry(id, 0L)));
    }

    @Test
    void sixAndEightActiveRunAndReceiptAreOwnerScoped() throws Exception {
        fixtureGame();
        successEngine();
        for (int count : java.util.List.of(6, 8)) {
            UUID id = createHtml(count);
            var run =
                    mvc.perform(
                                    post("/scenarios/" + id + "/run")
                                            .cookie(cookie())
                                            .with(
                                                    org.springframework.security.test.web.servlet.request
                                                            .SecurityMockMvcRequestPostProcessors.csrf()))
                            .andExpect(status().is3xxRedirection())
                            .andReturn();
            String path = run.getResponse().getRedirectedUrl();
            assertThat(path).startsWith("/selections/");
            mvc.perform(get(path).cookie(cookie()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("scenario/receipt"));
            mvc.perform(get(path).cookie(foreign())).andExpect(status().isNotFound());
        }
    }

    @Test
    void csrfAndOwnershipApplyToEveryAction() throws Exception {
        UUID id = createHtml(8);
        for (String action : java.util.List.of("copy", "delete", "run")) {
            mvc.perform(post("/scenarios/" + id + "/" + action).cookie(cookie())).andExpect(status().isForbidden());
            mvc.perform(
                            post("/scenarios/" + id + "/" + action)
                                    .cookie(foreign())
                                    .with(
                                            org.springframework.security.test.web.servlet.request
                                                    .SecurityMockMvcRequestPostProcessors.csrf()))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/scenarios/" + id + "/edit").cookie(foreign())).andExpect(status().isNotFound());
        mvc.perform(form("/scenarios/" + id, 8, foreign())).andExpect(status().isNotFound());
        mvc.perform(post("/scenarios").cookie(cookie())).andExpect(status().isForbidden());
    }

    @Test
    void invalidRangeAndEmptyGenresKeepFieldValuesAndNeverRun() throws Exception {
        var body = form("/scenarios", 8, cookie());
        body.with(request -> {
            request.setParameter("rows[3].min", "30");
            request.setParameter("name", "Retained name");
            return request;
        });
        mvc.perform(body)
                .andExpect(status().isBadRequest())
                .andExpect(view().name("scenario/form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Retained name")));
        // A separate native form omits the preferred genre selection.
        var empty = form("/scenarios", 8, cookie());
        empty.param("_preferredGenreIds", "on");
        // Override the builder's original selected value via a request postprocessor.
        empty.with(request -> {
            request.removeParameter("preferredGenreIds");
            return request;
        });
        mvc.perform(empty)
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("preferredGenreIds-error")));
        org.mockito.Mockito.verifyNoInteractions(engine);
    }

    @Test
    void editWeightDoesNotRefreshFrozenGenreNamesAndStaleVersionStaysStale() throws Exception {
        UUID id = createHtml(8);
        jdbc.update("update genres set name = 'Renamed RPG' where id = ?", genre);
        var edit = form("/scenarios/" + id, 8, cookie());
        edit.with(request -> {
            request.setParameter("rows[0].weight", "5");
            return request;
        });
        mvc.perform(edit).andExpect(status().is3xxRedirection());
        mvc.perform(get("/scenarios/" + id + "/edit").cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ролевые игры")));
        assertThat(
                        jdbc.queryForObject(
                                "select name from scenario_preferred_genres where scenario_id=?", String.class, id))
                .isEqualTo("RPG");
        mvc.perform(form("/scenarios/" + id, 8, cookie())).andExpect(status().isConflict());
    }

    @Test
    void noAlternativesAndTechnicalFailureAreDifferentStates() throws Exception {
        UUID id = createHtml(8);
        var empty =
                mvc.perform(
                                post("/scenarios/" + id + "/run")
                                        .cookie(cookie())
                                        .with(
                                                org.springframework.security.test.web.servlet.request
                                                        .SecurityMockMvcRequestPostProcessors.csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andReturn();
        mvc.perform(get(empty.getResponse().getRedirectedUrl()).cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Подходящих игр нет")));
        fixtureGame();
        org.mockito.Mockito.when(engine.calculate(org.mockito.ArgumentMatchers.any()))
                .thenThrow(
                        new ru.coursework.gameselector.exception.SelectionEngineException(
                                ru.coursework.gameselector.exception.SelectionEngineException.Reason.TIMEOUT));
        mvc.perform(
                        post("/scenarios/" + id + "/run")
                                .cookie(cookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("scenario/engine-error"));
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isEqualTo(1);
    }

    @Test
    void noAlternativesExplainsEveryHardFilterInRussian() throws Exception {
        fixtureGame();
        var created =
                mvc.perform(
                                form("/scenarios", 8, cookie())
                                        .param("allowedPlatforms", "LINUX")
                                        .param("allowedLanguages", "de")
                                        .param("allowedModes", "MULTIPLAYER")
                                        .param("allowedAgeRatings", "18+")
                                        .param("excludedGenreIds", genre.toString()))
                        .andExpect(status().is3xxRedirection())
                        .andReturn();
        UUID id = UUID.fromString(created.getResponse().getRedirectedUrl().split("/")[2]);
        var run =
                mvc.perform(
                                post("/scenarios/" + id + "/run")
                                        .cookie(cookie())
                                        .with(
                                                org.springframework.security.test.web.servlet.request
                                                        .SecurityMockMvcRequestPostProcessors.csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andReturn();
        mvc.perform(get(run.getResponse().getRedirectedUrl()).cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Не подходит платформа")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Найден запрещённый жанр")));
        org.mockito.Mockito.verifyNoInteractions(engine);
    }

    @Test
    void resultsCompareThreeHistoryAndFrozenFacts() throws Exception {
        fixtureGame();
        fixtureGame();
        fixtureGame();
        successEngine();
        UUID id = createHtml(8);
        var run =
                mvc.perform(
                                post("/scenarios/" + id + "/run")
                                        .cookie(cookie())
                                        .with(
                                                org.springframework.security.test.web.servlet.request
                                                        .SecurityMockMvcRequestPostProcessors.csrf()))
                        .andReturn();
        String path = run.getResponse().getRedirectedUrl();
        mvc.perform(get(path).cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ограничивающий критерий")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("максимальный взвешенный")));
        var ids = games.findAll().stream().map(game -> game.getId().toString()).toArray(String[]::new);
        mvc.perform(get(path + "/compare").cookie(cookie()).param("gameIds", ids))
                .andExpect(status().isOk())
                .andExpect(view().name("selection/compare"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PC")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ролевые игры")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Русский")));
        mvc.perform(get(path + "/compare").cookie(cookie())).andExpect(status().isBadRequest());
        mvc.perform(get(path + "/compare").cookie(cookie()).param("gameIds", ids[0], ids[1]))
                .andExpect(status().isBadRequest());
        mvc.perform(get(path + "/compare").cookie(cookie()).param("gameIds", ids[0], ids[0], ids[1]))
                .andExpect(status().isBadRequest());
        mvc.perform(get(path + "/compare").cookie(cookie()).param("gameIds", ids[0], ids[1], "999999"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(path + "/compare").cookie(foreign()).param("gameIds", ids)).andExpect(status().isNotFound());
        String history =
                mvc.perform(get("/selections").cookie(cookie()))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(history).contains("Browser scenario", "text-bg-success", "Успешно").doesNotContain("SUCCESS", "UTC");
        mvc.perform(get("/selections").cookie(foreign()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Пока нет результатов")));
        var changed = games.findAll().getFirst();
        changed.setTitle("Changed live title");
        games.saveAndFlush(changed);
        mvc.perform(get(path).cookie(cookie()))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("Changed live title"))));
        mvc.perform(
                        post("/scenarios/" + id + "/run")
                                .cookie(cookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isEqualTo(2);
    }
}
