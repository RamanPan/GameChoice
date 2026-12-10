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
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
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
class SelectionPipelineIntegrationTest {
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

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean GameRepository games;
    @Autowired ru.coursework.gameselector.service.selection.SelectionService selectionService;
    @Autowired ru.coursework.gameselector.service.selection.SelectionStore selectionStore;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    ru.coursework.gameselector.client.python.SelectionEngine engine;

    private GameEntity game(String title, Integer critic) {
        var game = new GameEntity(title, 2020, new BigDecimal("1000"), new BigDecimal("100"));
        game.setPlayerRating(80);
        if (critic != null) game.setCriticRating(critic, "TEST", Instant.parse("2026-01-01T00:00:00Z"));
        game.setMainStoryHours(new BigDecimal("15"));
        game.setDifficulty(3);
        game.setAgeRating("12+");
        game.addGenre(genres.findById(genre).orElseThrow());
        game.addPlatform("WINDOWS");
        game.addLanguage("ru");
        game.addMode("SINGLE_PLAYER");
        game.setDataSource("TEST");
        game.setDataUpdatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        return games.saveAndFlush(game);
    }

    private JsonNode selection(JsonNode scenario, int status) throws Exception {
        return send(
                post("/api/v1/selections"),
                json.createObjectNode().put("scenarioId", scenario.get("id").asText()),
                status);
    }

    @Test
    void realPipelineHistoryOwnershipAndRecalculation() throws Exception {
        var first = game("First", 90);
        game("Missing", null);
        var scenario = create(request(8));
        org.mockito.Mockito.doAnswer(
                        call -> {
                            assertThat(
                                            org.springframework.transaction.support.TransactionSynchronizationManager
                                                    .isActualTransactionActive())
                                    .isFalse();
                            return call.callRealMethod();
                        })
                .when(engine)
                .calculate(org.mockito.ArgumentMatchers.any());
        var result = selection(scenario, 201);
        assertThat(result.get("selectedGameId").asLong()).isEqualTo(first.getId());
        assertThat(result.get("excludedCount").asInt()).isEqualTo(1);
        assertThat(result.at("/reasonCounts/MISSING_CRITIC_RATING").asInt()).isEqualTo(1);
        String path = "/api/v1/selections/" + result.get("id").asText();
        JsonNode frozen = send(get(path), null, 200);
        first.setTitle("Changed");
        first.setPriceRub(new BigDecimal("9999"));
        games.saveAndFlush(first);
        assertThat(send(get(path), null, 200)).isEqualTo(frozen);
        var rerun = selection(scenario, 201);
        assertThat(rerun.get("id")).isNotEqualTo(result.get("id"));
        assertThat(send(get("/api/v1/selections"), null, 200).get("totalElements").asInt()).isEqualTo(2);
        bearer = foreignBearer;
        send(get(path), null, 404);
        selection(scenario, 404);
        assertThat(send(get("/api/v1/selections"), null, 200).get("totalElements").asInt()).isZero();
    }

    @Test
    void emptyAndEngineFailureAreDistinctAndNoFailureRowIsStored() throws Exception {
        var scenario = create(request(8));
        assertThat(selection(scenario, 201).get("status").asText()).isEqualTo("NO_ALTERNATIVES");
        game("Candidate", 90);
        org.mockito.Mockito.doThrow(
                        new ru.coursework.gameselector.exception.SelectionEngineException(
                                ru.coursework.gameselector.exception.SelectionEngineException.Reason.TIMEOUT))
                .when(engine)
                .calculate(org.mockito.ArgumentMatchers.any());
        selection(scenario, 503);
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isEqualTo(1);
    }

    @Test
    void fiveGoalsCannotRunAndNoPythonIsInvoked() throws Exception {
        game("Candidate", 90);
        selection(create(request(5)), 400);
        org.mockito.Mockito.verify(engine, org.mockito.Mockito.never()).calculate(org.mockito.ArgumentMatchers.any());
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isZero();
    }

    @Test
    void deletionDuringEngineDoesNotDestroyInputSnapshotOrOriginalIds() throws Exception {
        var game = game("Deleted during calculation", 90);
        var scenario = create(request(8));
        org.mockito.Mockito.doAnswer(
                        call -> {
                            var result = call.callRealMethod();
                            games.deleteById(game.getId());
                            scenarios.deleteById(UUID.fromString(scenario.get("id").asText()));
                            return result;
                        })
                .when(engine)
                .calculate(org.mockito.ArgumentMatchers.any());
        var result = selection(scenario, 201);
        assertThat(result.get("selectedGameId").asLong()).isEqualTo(game.getId());
        assertThat(result.at("/winner/title").asText()).isEqualTo("Deleted during calculation");
        assertThat(jdbc.queryForObject("select selected_game_id from selection_results", Long.class)).isNull();
        assertThat(jdbc.queryForObject("select scenario_id from selection_results", UUID.class)).isNull();
    }

    @Test
    void filterOrWithinAndBetweenAndMultipleReasons() throws Exception {
        var game = game("Filtered", null);
        var body = request(8);
        var filters = body.putObject("filters");
        filters.putArray("allowedPlatforms").add("WINDOWS").add("LINUX");
        filters.putArray("allowedLanguages").add("ru").add("en");
        var allowed = selection(create(body), 201);
        assertThat(allowed.at("/reasonCounts/PLATFORM_MISMATCH").isMissingNode()).isTrue();
        assertThat(allowed.at("/reasonCounts/MISSING_CRITIC_RATING").asInt()).isEqualTo(1);
        filters.putArray("allowedLanguages").add("de");
        filters.putArray("excludedGenreIds").add(genre);
        var excluded = selection(create(body), 201);
        assertThat(excluded.at("/reasonCounts/LANGUAGE_MISMATCH").asInt()).isEqualTo(1);
        assertThat(excluded.at("/reasonCounts/EXCLUDED_GENRE").asInt()).isEqualTo(1);
        assertThat(excluded.at("/exclusions/0/reasons")).hasSize(3);
    }

    @Test
    void reproducibleScoresAndScenarioGenreSnapshotIgnoreProfile() throws Exception {
        game("Candidate", 90);
        new org.springframework.transaction.support.TransactionTemplate(transactions)
                .executeWithoutResult(status -> {
                    var profile = new UserProfileEntity(users.findById(owner).orElseThrow(), "Profile");
                    profile.addPreferredGenre(genres.findById(otherGenre).orElseThrow());
                    profiles.saveAndFlush(profile);
                });
        var scenario = create(request(8));
        var first = selection(scenario, 201);
        var second = selection(scenario, 201);
        assertThat(first.get("ranking")).isEqualTo(second.get("ranking"));
        assertThat(first.at("/ranking/0/actualValues/GENRE_MATCH").asDouble()).isEqualTo(100);
    }

    @Test
    void apiRequiresBearerAndRejectsOwnerInjection() throws Exception {
        mvc.perform(get("/api/v1/selections")).andExpect(status().isUnauthorized());
        send(
                post("/api/v1/selections"),
                json.createObjectNode()
                        .put("scenarioId", UUID.randomUUID().toString())
                        .put("ownerId", owner.toString()),
                400);
    }

    @Test
    void manualMinimaxScoresMatchPythonExample() throws Exception {
        var one = game("101", 80);
        one.setPriceRub(new BigDecimal("1500"));
        one.setPlayerRating(30);
        games.saveAndFlush(one);
        var two = game("102", 80);
        two.setDiskGb(new BigDecimal("162.5"));
        games.saveAndFlush(two);
        var three = game("103", 80);
        three.setPriceRub(new BigDecimal("1500"));
        three.setPlayerRating(55);
        games.saveAndFlush(three);
        var body = request(8);
        body.withArray("criteria").forEach(goal -> ((ObjectNode) goal).put("weight", 1));
        criterion(body, CriterionCode.PRICE_RUB).put("target", 1000);
        criterion(body, CriterionCode.DISK_GB).put("target", 100);
        criterion(body, CriterionCode.MAIN_STORY_HOURS).put("max", 20);
        var result = selection(create(body), 201);
        assertThat(result.get("selectedGameId").asLong()).isEqualTo(three.getId());
        assertThat(result.at("/ranking/0/maxDeviation").asDouble()).isEqualTo(.5);
        assertThat(result.at("/ranking/0/sumDeviation").asDouble()).isEqualTo(.75);
        assertThat(result.at("/ranking/1/sumDeviation").asDouble()).isEqualTo(1);
        assertThat(result.at("/ranking/2/maxDeviation").asDouble()).isEqualTo(.625);
        assertThat(result.at("/ranking/2/sumDeviation").asDouble()).isEqualTo(.625);
    }

    @Test
    void unknownAgeIsExcludedAndModeCategoryIsAnded() throws Exception {
        var game = game("Unknown age", 90);
        game.setAgeRating(null);
        games.saveAndFlush(game);
        var body = request(8);
        var filters = body.putObject("filters");
        filters.putArray("allowedAgeRatings").add("12+").add("16+");
        filters.putArray("allowedModes").add("MULTIPLAYER").add("COOPERATIVE");
        var result = selection(create(body), 201);
        assertThat(result.get("status").asText()).isEqualTo("NO_ALTERNATIVES");
        assertThat(result.at("/reasonCounts/AGE_RATING_MISMATCH").asInt()).isEqualTo(1);
        assertThat(result.at("/reasonCounts/MODE_MISMATCH").asInt()).isEqualTo(1);
    }

    @Test
    void disabledCriteriaAreFrozenButNotComputed() throws Exception {
        game("Candidate", 90);
        var result = selection(create(request(6)), 201);
        assertThat(result.at("/snapshot/scenario/criteria")).hasSize(8);
        assertThat(result.at("/ranking/0/deviationsByCriterion")).hasSize(6);
        assertThat(result.at("/snapshot/scenario/criteria/7/goal/enabled").asBoolean()).isFalse();
    }

    @Test
    void snapshotRemainsConsistentDuringConcurrentCatalogCommit() throws Exception {
        var candidate = game("Concurrent snapshot", 90);
        UUID id = UUID.fromString(create(request(8)).get("id").asText());
        // Spring Data is a JDK proxy: preserve its delegating answer, not abstract callRealMethod().
        var repositoryAnswer = org.mockito.Mockito.mockingDetails(games).getMockCreationSettings().getDefaultAnswer();
        try (var writer = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            org.mockito.Mockito.doAnswer(
                            call -> {
                                writer.submit(() ->
                                                new org.springframework.transaction.support.TransactionTemplate(
                                                                transactions)
                                                        .executeWithoutResult(status -> {
                                                            jdbc.update(
                                                                    "update games set price_rub=2000 where id=?",
                                                                    candidate.getId());
                                                            jdbc.update(
                                                                    "update game_platforms set platform_code='LINUX' where game_id=?",
                                                                    candidate.getId());
                                                        }))
                                        .get(5, java.util.concurrent.TimeUnit.SECONDS);
                                return repositoryAnswer.answer(call);
                            })
                    .when(games)
                    .initializeSelectionPlatforms();
            SecurityContextHolder.getContext()
                    .setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    owner, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
            try {
                var input = selectionStore.snapshot(owner, id);
                assertThat(input.catalog()).hasSize(1);
                assertThat(input.catalog().getFirst().priceRub()).isEqualByComparingTo("1000");
                assertThat(input.catalog().getFirst().platforms()).containsExactly("WINDOWS");
            } finally {
                SecurityContextHolder.clearContext();
            }
        }
        assertThat(jdbc.queryForObject("select price_rub from games where id=?", BigDecimal.class, candidate.getId()))
                .isEqualByComparingTo("2000");
        assertThat(
                        jdbc.queryForObject(
                                "select platform_code from game_platforms where game_id=?",
                                String.class,
                                candidate.getId()))
                .isEqualTo("LINUX");
    }

    @Test
    void databaseFailureRollsBackResultAndEveryItem() throws Exception {
        game("First", 90);
        game("Second", 90);
        UUID id = UUID.fromString(create(request(8)).get("id").asText());
        jdbc.execute(
                "CREATE FUNCTION qa_reject_result_item() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF NEW.rank=2 THEN RAISE EXCEPTION 'QA injected constraint' USING ERRCODE='23514'; END IF; RETURN NEW; END $$");
        jdbc.execute(
                "CREATE TRIGGER qa_reject_result_item BEFORE INSERT ON result_items FOR EACH ROW EXECUTE FUNCTION qa_reject_result_item()");
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                owner, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        try {
            assertThatThrownBy(() -> selectionService.create(owner, id))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        } finally {
            SecurityContextHolder.clearContext();
            jdbc.execute("DROP TRIGGER qa_reject_result_item ON result_items");
            jdbc.execute("DROP FUNCTION qa_reject_result_item()");
        }
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from result_items", Integer.class)).isZero();
        assertThat(games.count()).isEqualTo(2);
        org.mockito.Mockito.verify(engine).calculate(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void syntheticTwoHundredCandidatesPerformance() throws Exception {
        // Synthetic values, deterministic, unrelated to the stage15 demo catalogue.
        for (int i = 0; i < 200; i++) {
            var candidate = game(String.format(Locale.ROOT, "Synthetic %03d", i), 50 + i % 51);
            candidate.setPriceRub(BigDecimal.valueOf(500 + 37L * i));
            candidate.setPlayerRating(50 + i % 51);
            candidate.setMainStoryHours(BigDecimal.valueOf(5 + i % 76));
            candidate.setDifficulty(1 + i % 5);
            candidate.setDiskGb(BigDecimal.valueOf(10 + i % 151));
            games.saveAndFlush(candidate);
        }
        UUID id = UUID.fromString(create(request(8)).get("id").asText());
        var samples = new ArrayList<Double>();
        var statements = new ArrayList<Long>();
        var statistics = em.getEntityManagerFactory().unwrap(org.hibernate.SessionFactory.class).getStatistics();
        boolean previous = statistics.isStatisticsEnabled();
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                owner, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        try {
            var warmup = selectionService.create(owner, id);
            assertThat(warmup.ranking()).hasSize(200);
            statistics.setStatisticsEnabled(true);
            for (int run = 0; run < 5; run++) {
                statistics.clear();
                long start = System.nanoTime();
                var result = selectionService.create(owner, id);
                samples.add((System.nanoTime() - start) / 1_000_000.0);
                statements.add(statistics.getPrepareStatementCount());
                assertThat(result.ranking()).isEqualTo(warmup.ranking());
                assertThat(result.ranking().getFirst().deviationsByCriterion().size()).isEqualTo(8);
            }
            var report =
                    json.createObjectNode()
                            .put("candidates", 200)
                            .put("activeGoals", 8)
                            .put("warmupRuns", 1)
                            .put("measuredRuns", 5)
                            .put("javaVersion", System.getProperty("java.version"))
                            .put("availableProcessors", Runtime.getRuntime().availableProcessors())
                            .put("pythonExecutable", System.getenv().getOrDefault("PYTHON_EXECUTABLE", "python"));
            report.set("elapsedMs", json.valueToTree(samples));
            report.set("preparedStatements", json.valueToTree(statements));
            java.nio.file.Files.createDirectories(java.nio.file.Path.of("target"));
            json.writerWithDefaultPrettyPrinter()
                    .writeValue(java.nio.file.Path.of("target/selection-performance.json").toFile(), report);
            var captured =
                    org.mockito.ArgumentCaptor.forClass(ru.coursework.gameselector.client.python.EngineRequest.class);
            org.mockito.Mockito.verify(engine, org.mockito.Mockito.times(6)).calculate(captured.capture());
            json.writerWithDefaultPrettyPrinter()
                    .writeValue(
                            java.nio.file.Path.of("target/selection-performance-request.json").toFile(),
                            captured.getAllValues().getFirst());
        } finally {
            statistics.setStatisticsEnabled(previous);
            SecurityContextHolder.clearContext();
        }
        assertThat(jdbc.queryForObject("select count(*) from selection_results", Integer.class)).isEqualTo(6);
        assertThat(jdbc.queryForObject("select count(*) from result_items", Integer.class)).isEqualTo(1200);
    }
}
