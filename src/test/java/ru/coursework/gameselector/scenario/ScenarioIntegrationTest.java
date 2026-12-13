package ru.coursework.gameselector.scenario;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;
import ru.coursework.gameselector.security.TestJwtKey;
import ru.coursework.gameselector.service.scenario.PreparedScenario;
import ru.coursework.gameselector.service.scenario.ScenarioService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres-test")
@Transactional
@Testcontainers(disabledWithoutDocker = true)
class ScenarioIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", TestJwtKey::encoded);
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

    @Test
    void crudAllEightTypesVersionAndReplacement() throws Exception {
        JsonNode created = create(request(8));
        String path = "/api/v1/scenarios/" + created.get("id").asText();
        assertThat(created.get("name").asText()).isEqualTo("Мой сценарий");
        assertThat(created.at("/readiness/ready").booleanValue()).isTrue();
        assertThat(created.get("criteria")).hasSize(8);
        JsonNode detail = send(get(path), null, 200);
        assertThat(detail).isEqualTo(created);
        var change = patchBody(detail).put("name", "Обновлённый");
        ArrayNode changed = request(8).withArray("criteria");
        ((ObjectNode) changed.get(0)).put("weight", 5);
        change.set("criteria", changed);
        JsonNode updated = send(patch(path), change, 200);
        assertThat(updated.get("version").longValue()).isGreaterThan(detail.get("version").longValue());
        assertThat(Instant.parse(updated.get("updatedAt").asText()))
                .isAfter(Instant.parse(detail.get("updatedAt").asText()));
        assertThat(updated.at("/criteria/0/goal/weight").intValue()).isEqualTo(5);
        send(patch(path), patchBody(detail).put("name", "stale"), 409);
    }

    @Test
    void childOnlyChangeDirtiesParentAndPersistsCanonicalConverter() throws Exception {
        JsonNode created = create(request(8));
        var edit = patchBody(created);
        var changed = request(8).withArray("criteria");
        ((ObjectNode) changed.get(0)).put("weight", 4);
        edit.set("criteria", changed);
        var updated = send(patch("/api/v1/scenarios/" + created.get("id").asText()), edit, 200);
        assertThat(updated.get("version").asLong()).isEqualTo(created.get("version").asLong() + 1);
        em.clear();
        assertThat(
                        jdbc.queryForObject(
                                "select goal_type from scenario_criteria where scenario_id=? and criterion_code='PRICE_RUB'",
                                String.class,
                                UUID.fromString(created.get("id").asText())))
                .isEqualTo("UPPER_BOUND");
        assertThat(send(get("/api/v1/scenarios/" + created.get("id").asText()), null, 200)).isEqualTo(updated);
    }

    @Test
    void deleteRemovesCriteriaAndSnapshotButNotOtherScenario() throws Exception {
        var first = create(request(8));
        var second = create(request(6));
        UUID id = UUID.fromString(first.get("id").asText());
        em.clear();
        send(delete("/api/v1/scenarios/" + id), null, 204);
        send(get("/api/v1/scenarios/" + id), null, 404);
        send(get("/api/v1/scenarios/" + second.get("id").asText()), null, 200);
        assertThat(jdbc.queryForObject("select count(*) from scenario_criteria where scenario_id=?", Integer.class, id))
                .isZero();
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from scenario_preferred_genres where scenario_id=?",
                                Integer.class,
                                id))
                .isZero();
    }

    @Test
    void copyHasNewIdentityIndependentGoalsAndFrozenGenreLabel() throws Exception {
        var original = create(request(8));
        var originalId = UUID.fromString(original.get("id").asText());
        genres.findById(genre).orElseThrow().rename("Renamed RPG");
        genres.flush();
        em.clear();
        var copy =
                send(
                        post("/api/v1/scenarios/" + originalId + "/copy"),
                        json.createObjectNode().put("name", "Copy"),
                        201);
        assertThat(copy.get("id")).isNotEqualTo(original.get("id"));
        assertThat(copy.get("version").asLong()).isZero();
        assertThat(copy.get("preferredGenres")).isEqualTo(original.get("preferredGenres"));
        var copyPatch = patchBody(copy);
        var changed = request(8).withArray("criteria");
        ((ObjectNode) changed.get(0)).put("weight", 5);
        copyPatch.set("criteria", changed);
        send(patch("/api/v1/scenarios/" + copy.get("id").asText()), copyPatch, 200);
        assertThat(send(get("/api/v1/scenarios/" + originalId), null, 200).get("criteria"))
                .isEqualTo(original.get("criteria"));
        var auto = send(post("/api/v1/scenarios/" + originalId + "/copy"), null, 201);
        assertThat(auto.get("name").asText()).startsWith("Копия: ");
    }

    @Test
    void explicitSnapshotReplacementAndFilterRoundTripNormalizeDuplicates() throws Exception {
        var body = request(8);
        body.withArray("preferredGenreIds").add(genre).add(otherGenre);
        var filters = body.putObject("filters");
        filters.putArray("allowedPlatforms").add("WINDOWS").add("LINUX").add("WINDOWS");
        filters.putArray("allowedLanguages").add("ru").add("en");
        filters.putArray("allowedModes").add("COOPERATIVE");
        filters.putArray("allowedAgeRatings").add("12+").add("18+");
        filters.putArray("excludedGenreIds").add(genre).add(genre);
        var created = create(body);
        assertThat(created.get("version").asLong()).isZero();
        String path = "/api/v1/scenarios/" + created.get("id").asText();
        assertThat(send(get(path), null, 200).get("version")).isEqualTo(created.get("version"));
        assertThat(send(patch(path), patchBody(created), 200).get("version")).isEqualTo(created.get("version"));
        assertThat(created.at("/filters/allowedPlatforms")).hasSize(2);
        assertThat(created.at("/filters/excludedGenreIds")).hasSize(1);
        assertThat(created.get("preferredGenres")).hasSize(2); // Soft preference may overlap a hard exclusion.
        var replace = patchBody(created);
        replace.putArray("preferredGenreIds").add(otherGenre);
        replace.putObject("filters");
        replace.putArray("criteria");
        var updated = send(patch("/api/v1/scenarios/" + created.get("id").asText()), replace, 200);
        assertThat(updated.get("criteria")).isEmpty();
        assertThat(updated.get("preferredGenres")).hasSize(1);
        assertThat(updated.at("/filters/allowedPlatforms")).isEmpty();
        assertThat(updated.at("/readiness/ready").booleanValue()).isFalse();
    }

    @Test
    void noProfilePreferencesAreReadOrChanged() throws Exception {
        var account = users.findById(owner).orElseThrow();
        var profile = new UserProfileEntity(account, "Scenario fixture");
        profile.addPreferredGenre(genres.findById(otherGenre).orElseThrow());
        profiles.saveAndFlush(profile);
        var created = create(request(8));
        profile.removePreferredGenre(genres.findById(otherGenre).orElseThrow());
        profiles.flush();
        em.clear();
        assertThat(send(get("/api/v1/scenarios/" + created.get("id").asText()), null, 200).get("preferredGenres"))
                .isEqualTo(created.get("preferredGenres"));
        ObjectNode draft = json.createObjectNode().put("name", "Empty");
        assertThat(create(draft).get("preferredGenres")).isEmpty();
    }

    @Test
    void deleteThroughApiPreservesExistingImmutableResultSnapshot() throws Exception {
        var created = create(request(8));
        UUID id = UUID.fromString(created.get("id").asText());
        ObjectNode snapshot =
                json.createObjectNode()
                        .put("schemaVersion", 1)
                        .put("algorithmVersion", "test-contract")
                        .put("scenarioId", id.toString());
        snapshot.set("criterionGoals", created.get("criteria"));
        snapshot.set("filters", created.get("filters"));
        snapshot.set("preferredGenres", created.get("preferredGenres"));
        snapshot.putArray("candidates");
        UUID resultId = UUID.randomUUID();
        jdbc.update(
                "insert into selection_results(id, owner_id, scenario_id, original_scenario_id, calculated_at, status, "
                        + "snapshot, excluded_count, exclusion_reasons) values (?, ?, ?, ?, current_timestamp, 'NO_ALTERNATIVES', ?::jsonb, 0, '[]')",
                resultId,
                owner,
                id,
                id,
                snapshot.toString());
        em.clear();
        send(delete("/api/v1/scenarios/" + id), null, 204);
        assertThat(jdbc.queryForObject("select scenario_id from selection_results where id=?", UUID.class, resultId))
                .isNull();
        assertThat(
                        jdbc.queryForObject(
                                "select original_scenario_id from selection_results where id=?", UUID.class, resultId))
                .isEqualTo(id);
        assertThat(
                        json.readTree(
                                jdbc.queryForObject(
                                        "select snapshot::text from selection_results where id=?",
                                        String.class,
                                        resultId)))
                .isEqualTo(snapshot);
    }

    @Test
    void referencedGenreCannotBeDeletedByAdminAndAggregateIsLoadedTogether() throws Exception {
        var created = create(request(8));
        UUID id = UUID.fromString(created.get("id").asText());
        em.clear();
        var persistence = em.getEntityManagerFactory().getPersistenceUnitUtil();
        var loaded = scenarios.findByIdAndOwnerId(id, owner).orElseThrow();
        assertThat(persistence.isLoaded(loaded, "criteria")).isTrue();
        assertThat(persistence.isLoaded(loaded, "preferredGenres")).isTrue();
        assertThat(loaded.getCriteria()).hasSize(8);
        assertThat(loaded.getPreferredGenres()).hasSize(1);
        em.clear();
        bearer = foreignBearer;
        send(delete("/api/v1/admin/genres/" + genre), null, 409);
    }

    @ParameterizedTest
    @CsvSource({"6", "7", "8"})
    void sixThroughEightActivePrepareWithPositiveReadyScalesAndNoDisabledGoals(int active) throws Exception {
        var created = create(request(active));
        var prepared = prepare(UUID.fromString(created.get("id").asText()));
        assertThat(prepared.criteria())
                .hasSize(active)
                .allSatisfy(item -> {
                    assertThat(item.goal().enabled()).isTrue();
                    assertThat(item.scale()).isPositive();
                });
        assertThatThrownBy(() -> prepared.criteria().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void fiveActiveSaveAsDraftButPreparationRejects() throws Exception {
        var created = create(request(5));
        assertThat(created.at("/readiness/ready").booleanValue()).isFalse();
        assertThat(created.at("/readiness/activeCount").asInt()).isEqualTo(5);
        assertThatThrownBy(() -> prepare(UUID.fromString(created.get("id").asText())))
                .isInstanceOfSatisfying(
                        ApiException.class, error -> assertThat(error.getStatus().value()).isEqualTo(400));
    }

    @Test
    void legacyInvalidCriterionIsReadableButCannotBeCalculated() throws Exception {
        var created = create(request(8));
        UUID id = UUID.fromString(created.get("id").asText());
        // The database accepts older release years that current scenario validation rejects.
        jdbc.update(
                "update scenario_criteria set target_value = 1949 where scenario_id = ? and criterion_code = 'RELEASE_YEAR'",
                id);
        em.clear();

        var detail = send(get("/api/v1/scenarios/" + id), null, 200);
        assertThat(detail.at("/readiness/ready").booleanValue()).isFalse();
        var year =
                java.util.stream.StreamSupport.stream(detail.path("criteria").spliterator(), false)
                        .filter(row -> row.at("/goal/code").asText().equals("RELEASE_YEAR"))
                        .findFirst()
                        .orElseThrow();
        assertThat(year.path("scale").isNull()).isTrue();
        assertThatThrownBy(() -> prepare(id))
                .isInstanceOfSatisfying(
                        ApiException.class, error -> assertThat(error.getStatus().value()).isEqualTo(400));
    }

    @Test
    void enablingSixthCriterionMakesDraftReadyAndPrepared() throws Exception {
        var created = create(request(5));
        var edit = patchBody(created);
        edit.set("criteria", request(6).get("criteria"));
        var updated = send(patch("/api/v1/scenarios/" + created.get("id").asText()), edit, 200);
        assertThat(updated.at("/readiness/ready").asBoolean()).isTrue();
        assertThat(prepare(UUID.fromString(updated.get("id").asText())).criteria()).hasSize(6);
    }

    @Test
    void evenAdminCannotAccessAnyForeignOperation() throws Exception {
        var created = create(request(8));
        String path = "/api/v1/scenarios/" + created.get("id").asText();
        bearer = foreignBearer;
        for (var request :
                List.of(
                        get(path),
                        patch(path).contentType(MediaType.APPLICATION_JSON).content(patchBody(created).toString()),
                        delete(path),
                        post(path + "/copy"))) {
            send(request, null, 404);
        }
        assertThat(send(get("/api/v1/scenarios"), null, 200).get("totalElements").asInt()).isZero();
    }

    @Test
    void listingIsOwnerScopedPagedAndStableAndBounded() throws Exception {
        create(request(0));
        create(request(1));
        create(request(2));
        var first = send(get("/api/v1/scenarios").param("size", "2"), null, 200);
        var last = send(get("/api/v1/scenarios").param("size", "2").param("page", "1"), null, 200);
        assertThat(first.get("content")).hasSize(2);
        assertThat(last.get("content")).hasSize(1);
        assertThat(first.get("totalElements").asInt()).isEqualTo(3);
        assertThat(send(get("/api/v1/scenarios").param("size", "2"), null, 200)).isEqualTo(first);
        send(get("/api/v1/scenarios").param("size", "51"), null, 400);
        send(get("/api/v1/scenarios").param("page", "-1"), null, 400);
        send(get("/api/v1/scenarios").param("size", "0"), null, 400);
    }

    @ParameterizedTest
    @CsvSource({
        "PRICE_RUB,0",
        "DISK_GB,0",
        "PLAYER_RATING,101",
        "CRITIC_RATING,-1",
        "GENRE_MATCH,101",
        "DIFFICULTY,2.5",
        "RELEASE_YEAR,2020.1",
        "RELEASE_YEAR,1500"
    })
    void invalidGoalValuesAre400(CriterionCode code, String target) throws Exception {
        var body = request(8);
        criterion(body, code).put("target", new BigDecimal(target));
        assertThat(send(post("/api/v1/scenarios"), body, 400).get("fieldErrors").isEmpty()).isFalse();
    }

    @Test
    void rangeDirectionDuplicatesAndTargetConflictsAreRejected() throws Exception {
        var body = request(8);
        criterion(body, CriterionCode.PRICE_RUB).put("goalType", "LOWER");
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        criterion(body, CriterionCode.MAIN_STORY_HOURS).put("min", 31);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        criterion(body, CriterionCode.MAIN_STORY_HOURS).put("target", 10);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        criterion(body, CriterionCode.DISK_GB).put("max", 10);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        body.withArray("criteria").set(1, body.withArray("criteria").get(0).deepCopy());
        send(post("/api/v1/scenarios"), body, 400);
    }

    @Test
    void enabledGenreRequiresNonemptyExistingSnapshotEvenInDraft() throws Exception {
        var body = request(8);
        body.putArray("preferredGenreIds");
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        body.putArray("preferredGenreIds").add(Long.MAX_VALUE);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        criterion(body, CriterionCode.GENRE_MATCH).put("enabled", false);
        body.putArray("preferredGenreIds");
        create(body);
    }

    @ParameterizedTest
    @CsvSource({"allowedPlatforms,PS99", "allowedLanguages,unknown", "allowedModes,PVP", "allowedAgeRatings,99+"})
    void filterVocabularyIsValidated(String key, String value) throws Exception {
        var body = request(8);
        body.putObject("filters").putArray(key).add(value);
        send(post("/api/v1/scenarios"), body, 400);
    }

    @Test
    void excludedIdsUnknownOwnerFieldsFractionalWeightAndNumericEnumsAreRejected() throws Exception {
        var body = request(8);
        body.putObject("filters").putArray("excludedGenreIds").add(Long.MAX_VALUE);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        body.put("ownerId", UUID.randomUUID().toString());
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        criterion(body, CriterionCode.PRICE_RUB).put("weight", 2.5);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        criterion(body, CriterionCode.PRICE_RUB).put("code", 0);
        send(post("/api/v1/scenarios"), body, 400);
        body = request(8);
        body.putArray("preferredGenreIds").add(1.5);
        send(post("/api/v1/scenarios"), body, 400);
    }

    @Test
    void patchNullBlankNameAndMissingVersionAreRejected() throws Exception {
        var created = create(request(8));
        String path = "/api/v1/scenarios/" + created.get("id").asText();
        send(patch(path), patchBody(created).put("name", "   "), 400);
        send(patch(path), patchBody(created).putNull("criteria"), 400);
        send(patch(path), json.createObjectNode().put("name", "No version"), 400);
    }

    @Test
    void unauthenticatedApiIs401() throws Exception {
        mvc.perform(get("/api/v1/scenarios")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/scenarios").contentType(MediaType.APPLICATION_JSON).content(request(8).toString()))
                .andExpect(status().isUnauthorized());
    }
}
