package ru.coursework.gameselector.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.dto.request.catalog.GameCreateRequest;
import ru.coursework.gameselector.dto.request.catalog.GenreCreateRequest;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.entity.selection.ResultItemEntity;
import ru.coursework.gameselector.entity.selection.SelectionResultEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.enums.selection.SelectionStatus;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;
import ru.coursework.gameselector.repository.scenario.SelectionScenarioRepository;
import ru.coursework.gameselector.repository.selection.SelectionResultRepository;
import ru.coursework.gameselector.security.TestJwtKey;
import ru.coursework.gameselector.service.catalog.GameAdminService;
import ru.coursework.gameselector.service.catalog.GenreAdminService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres-test")
@Transactional
@Testcontainers(disabledWithoutDocker = true)
class CatalogAdminIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", TestJwtKey::encoded);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtEncoder encoder;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired GameRepository games;
    @Autowired GenreRepository genres;
    @Autowired UserProfileRepository profiles;
    @Autowired SelectionScenarioRepository scenarios;
    @Autowired SelectionResultRepository results;
    @Autowired GameAdminService gameService;
    @Autowired GenreAdminService genreService;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    private UserEntity owner;
    private String admin;
    private String user;

    @BeforeEach
    void accounts() {
        owner = users.save(new UserEntity("catalog-owner@example.test", "$2b$12$" + "a".repeat(53)));
        owner.addRole(roles.findById(RoleCode.ADMIN).orElseThrow());
        UserEntity regular = users.save(new UserEntity("catalog-user@example.test", "$2b$12$" + "a".repeat(53)));
        regular.addRole(roles.findById(RoleCode.USER).orElseThrow());
        users.flush();
        admin = token(owner.getId(), "ADMIN");
        user = token(regular.getId(), "USER");
    }

    @Test
    void createReadReplaceAndDeleteGameWithUnknownCriticAndAllRelations() throws Exception {
        GenreEntity rpg = genres.saveAndFlush(new GenreEntity("RPG"));
        GenreEntity strategy = genres.saveAndFlush(new GenreEntity("Strategy"));
        ObjectNode request = payload();
        request.putArray("genreIds").add(rpg.getId()).add(rpg.getId());
        request.putArray("languages").add("ru").add("ru").add("en");
        JsonNode created = create(request);
        long id = created.get("id").asLong();
        assertThat(created.get("criticRating").isNull()).isTrue();
        assertThat(created.has("demo")).isFalse();
        assertThat(created.get("is_demo").asBoolean()).isTrue();
        assertThat(created.get("createdAt").isTextual()).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from game_genres where game_id = ?", Integer.class, id))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from game_languages where game_id = ?", Integer.class, id))
                .isEqualTo(2);
        entityManager.clear();
        assertThat(games.findById(id).orElseThrow().getCriticRating()).isNull();
        mvc.perform(get("/api/v1/admin/games/" + id).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.genres[0].name").value("RPG"));

        ObjectNode update =
                payload()
                        .put("version", created.get("version").asLong())
                        .put("title", "Replaced")
                        .put("criticRating", 88)
                        .put("criticRatingSource", "Manual verified source")
                        .put("criticRatingUpdatedAt", "2026-01-01T00:00:00Z");
        update.putArray("genreIds").add(strategy.getId());
        update.putArray("languages").add("de");
        update.putArray("platforms").add("LINUX");
        update.putArray("modes").add("COOPERATIVE");
        JsonNode replaced = replace(id, update);
        assertThat(replaced.get("version").asLong()).isGreaterThan(created.get("version").asLong());
        entityManager.clear();
        var stored = games.findDetailedById(id).orElseThrow();
        assertThat(stored.getGenres()).extracting(GenreEntity::getId).containsExactly(strategy.getId());
        assertThat(stored.getLanguages()).containsExactly("de");
        assertThat(stored.getPlatforms()).containsExactly("LINUX");
        assertThat(stored.getModes()).containsExactly("COOPERATIVE");
        assertThat(stored.getCriticRating()).isEqualTo(88);
        assertThat(stored.getDataUpdatedAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));

        ObjectNode clear = payload().put("version", replaced.get("version").asLong());
        clear.putArray("languages");
        clear.putArray("platforms");
        clear.putArray("modes");
        clear.putArray("genreIds");
        clear.putNull("description")
                .putNull("criticRating")
                .putNull("criticRatingSource")
                .putNull("criticRatingUpdatedAt")
                .putNull("mainStoryHours");
        JsonNode cleared = replace(id, clear);
        for (String field :
                List.of(
                        "description",
                        "criticRating",
                        "criticRatingSource",
                        "criticRatingUpdatedAt",
                        "mainStoryHours")) {
            assertThat(cleared.path(field).isNull()).as(field).isTrue();
        }
        assertThat(jdbc.queryForObject("select count(*) from game_genres where game_id = ?", Integer.class, id))
                .isZero();
        mvc.perform(delete("/api/v1/admin/games/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        assertThat(games.existsById(id)).isFalse();
        assertThat(genres.findAllById(List.of(rpg.getId(), strategy.getId())))
                .extracting(GenreEntity::getId)
                .containsExactlyInAnyOrder(rpg.getId(), strategy.getId());
        mvc.perform(get("/api/v1/admin/games/" + id).header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    void staleVersionAndUnknownGenreDoNotPartiallyReplaceGame() throws Exception {
        JsonNode created = create(payload());
        long id = created.get("id").asLong();
        ObjectNode unknown = payload().put("version", created.get("version").asLong()).put("title", "Must not persist");
        unknown.putArray("genreIds").add(999999);
        mvc.perform(
                        put("/api/v1/admin/games/" + id)
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(unknown.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.genreIds").exists());
        assertThat(jdbc.queryForObject("select title from games where id = ?", String.class, id))
                .isEqualTo("Test game");
        ObjectNode update = payload().put("version", created.get("version").asLong()).put("title", "Current");
        JsonNode current = replace(id, update);
        mvc.perform(
                        put("/api/v1/admin/games/" + id)
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(update.put("title", "Stale").toString()))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select title from games where id = ?", String.class, id)).isEqualTo("Current");
        assertThat(current.get("version").asLong()).isGreaterThan(created.get("version").asLong());
    }

    @ParameterizedTest
    @CsvSource({
        "priceRub,-1",
        "priceRub,0.001",
        "playerRating,-1",
        "playerRating,101",
        "playerRating,80.5",
        "criticRating,101",
        "mainStoryHours,0",
        "mainStoryHours,-1",
        "difficulty,0",
        "difficulty,6",
        "diskGb,0",
        "diskGb,-1",
        "diskGb,0.0001",
        "releaseYear,1949",
        "releaseYear,9999"
    })
    void invalidNumericValuesAreRejectedWithoutWrites(String field, String value) throws Exception {
        ObjectNode body = payload();
        body.set(field, mapper.readTree(value));
        mvc.perform(
                        post("/api/v1/admin/games")
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").exists());
        assertThat(games.count()).isZero();
    }

    @Test
    void metadataUrlsReferenceCodesAndRequiredFieldsAreValidated() throws Exception {
        List<ObjectNode> invalid =
                List.of(
                        payload().put("title", "   "),
                        payload().put("criticRating", 80),
                        payload().put("criticRatingSource", "stale metadata"),
                        payload().put("coverUrl", "javascript:alert(1)"),
                        payload().put("sourceUrl", "https://user@example.test/"),
                        payload().put("dataUpdatedAt", "2999-01-01T00:00:00Z"),
                        payload().putNull("diskGb"),
                        payload().put("ageRating", "21+"),
                        payload().put("title", "x".repeat(256)),
                        payload().put("ownerId", UUID.randomUUID().toString()));
        for (ObjectNode body : invalid) {
            mvc.perform(
                            post("/api/v1/admin/games")
                                    .header("Authorization", admin)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        for (String field : List.of("languages", "platforms", "modes")) {
            ObjectNode body = payload();
            body.putArray(field).add("unknown");
            mvc.perform(
                            post("/api/v1/admin/games")
                                    .header("Authorization", admin)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body.toString()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors." + field).exists());
        }
        for (String field :
                List.of("priceRub", "releaseYear", "diskGb", "is_demo", "dataUpdatedAt", "genreIds", "languages")) {
            ObjectNode body = payload();
            body.remove(field);
            mvc.perform(
                            post("/api/v1/admin/games")
                                    .header("Authorization", admin)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        ObjectNode fractionalId = payload();
        fractionalId.putArray("genreIds").add(1.5);
        mvc.perform(
                        post("/api/v1/admin/games")
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(fractionalId.toString()))
                .andExpect(status().isBadRequest());
        assertThat(games.count()).isZero();
    }

    @Test
    void nullableCriticAndBoundaryValuesAreAccepted() throws Exception {
        ObjectNode body = payload().put("priceRub", 0).put("playerRating", 0).put("difficulty", 1).put("diskGb", 0.001);
        body.putNull("mainStoryHours");
        JsonNode created = create(body);
        assertThat(created.get("criticRating").isNull()).isTrue();
        assertThat(created.get("playerRating").intValue()).isZero();
        assertThat(games.findById(created.get("id").asLong()).orElseThrow().getDiskGb()).isEqualByComparingTo("0.001");
    }

    @Test
    void genreCrudAndCaseInsensitiveNameAndVersionConflicts() throws Exception {
        JsonNode created = genre(" RPG ");
        long id = created.get("id").asLong();
        assertThat(created.get("name").asText()).isEqualTo("RPG");
        mvc.perform(
                        post("/api/v1/admin/genres")
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"rpg\"}"))
                .andExpect(status().isConflict());
        mvc.perform(
                        put("/api/v1/admin/genres/" + id)
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\":\"Role Playing\",\"version\":"
                                                + created.get("version").asLong()
                                                + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Role Playing"));
        mvc.perform(
                        put("/api/v1/admin/genres/" + id)
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"Stale\",\"version\":0}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/v1/admin/genres/" + id).header("Authorization", admin)).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/admin/genres/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        assertThat(genres.existsById(id)).isFalse();
    }

    @Test
    void referencedGenreCannotBeDeletedFromGame() throws Exception {
        long id = genre("RPG").get("id").asLong();
        ObjectNode request = payload();
        request.putArray("genreIds").add(id);
        create(request);
        // A later HTTP request has a fresh persistence context; fixture graphs must not remain managed.
        entityManager.clear();
        mvc.perform(delete("/api/v1/admin/genres/" + id).header("Authorization", admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONFLICT"));
    }

    @Test
    void referencedGenreCannotBeDeletedFromProfile() throws Exception {
        GenreEntity genre = genres.saveAndFlush(new GenreEntity("RPG"));
        UserProfileEntity profile = new UserProfileEntity(owner, "Owner");
        profile.addPreferredGenre(genre);
        profiles.saveAndFlush(profile);
        entityManager.clear();
        mvc.perform(delete("/api/v1/admin/genres/" + genre.getId()).header("Authorization", admin))
                .andExpect(status().isConflict());
    }

    @Test
    void routesRequireBearerAdminAndReferencesAreAvailableToUser() throws Exception {
        for (String path : List.of("/api/v1/admin/games", "/api/v1/admin/genres")) {
            String body = path.endsWith("games") ? payload().toString() : "{\"name\":\"RPG\"}";
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post(path).header("Authorization", user).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
            mvc.perform(
                            put(path + "/1")
                                    .header("Authorization", user)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                    .andExpect(status().isForbidden());
            mvc.perform(delete(path + "/1").header("Authorization", user)).andExpect(status().isForbidden());
            mvc.perform(put(path + "/1").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized());
            mvc.perform(delete(path + "/1")).andExpect(status().isUnauthorized());
        }
        for (String reference : List.of("genres", "languages", "platforms", "modes", "age-ratings")) {
            mvc.perform(get("/api/v1/reference/" + reference).header("Authorization", user)).andExpect(status().isOk());
            mvc.perform(get("/api/v1/reference/" + reference)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/v1/reference/platforms").header("Authorization", user))
                .andExpect(content().string(containsString("WINDOWS")));
        assertThat(games.count()).isZero();
    }

    @Test
    @WithMockUser(roles = "USER")
    void serviceLayerAlsoRejectsUserWithoutHttpSecurity() {
        assertThatThrownBy(() -> gameService.delete(1L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> genreService.create(new GenreCreateRequest("RPG")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void serviceLayerValidatesDtoWithoutController() throws Exception {
        GameCreateRequest invalid = mapper.treeToValue(payload().put("priceRub", -1), GameCreateRequest.class);
        assertThatThrownBy(() -> gameService.create(invalid)).isInstanceOf(ConstraintViolationException.class);
        assertThat(games.count()).isZero();
    }

    @Test
    void missingRecordsInvalidIdsAndMissingUpdateVersionHaveCorrectErrors() throws Exception {
        for (String resource : List.of("games", "genres")) {
            mvc.perform(get("/api/v1/admin/" + resource + "/999999").header("Authorization", admin))
                    .andExpect(status().isNotFound());
            mvc.perform(delete("/api/v1/admin/" + resource + "/999999").header("Authorization", admin))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/api/v1/admin/" + resource + "/bad").header("Authorization", admin))
                    .andExpect(status().isBadRequest());
            mvc.perform(get("/api/v1/admin/" + resource + "/0").header("Authorization", admin))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(
                        put("/api/v1/admin/games/1")
                                .header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payload().toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteThroughAdminApiPreservesHistorySnapshotsAndOriginalIds() throws Exception {
        long gameId = create(payload()).get("id").asLong();
        var game = games.findById(gameId).orElseThrow();
        var scenario = scenarios.saveAndFlush(new SelectionScenarioEntity(owner, "History scenario"));
        ObjectNode snapshot =
                mapper.createObjectNode()
                        .put("schemaVersion", 1)
                        .put("algorithmVersion", "fixture")
                        .put("scenarioId", scenario.getId().toString());
        snapshot.putArray("criterionGoals");
        snapshot.putObject("filters");
        snapshot.putArray("preferredGenres");
        snapshot.putArray("candidates").addObject().put("gameId", gameId).put("title", "Test game");
        var result =
                new SelectionResultEntity(
                        owner,
                        scenario,
                        Instant.now(),
                        SelectionStatus.SUCCESS,
                        game,
                        snapshot,
                        mapper.createArrayNode(),
                        null);
        result.addItem(
                new ResultItemEntity(
                        1,
                        game,
                        new BigDecimal("0.1"),
                        new BigDecimal("0.2"),
                        mapper.createObjectNode().put("title", "Test game"),
                        mapper.createObjectNode().put("PRICE_RUB", 100),
                        mapper.createObjectNode().put("PRICE_RUB", 0.1)));
        results.saveAndFlush(result);
        UUID resultId = result.getId();
        // Model the request boundary after creating history, without a managed result -> game reference.
        entityManager.clear();
        mvc.perform(delete("/api/v1/admin/games/" + gameId).header("Authorization", admin))
                .andExpect(response -> {
                    if (response.getResolvedException() != null) {
                        throw new AssertionError(
                                "Deleting a referenced game must reach the database safely",
                                response.getResolvedException());
                    }
                })
                .andExpect(status().isNoContent());
        entityManager.clear();
        var history = results.findByIdAndOwnerId(resultId, owner.getId()).orElseThrow();
        assertThat(history.getSelectedGame()).isNull();
        assertThat(history.getSelectedGameOriginalId()).isEqualTo(gameId);
        var item = history.getItems().getFirst();
        assertThat(item.getGame()).isNull();
        assertThat(item.getOriginalGameId()).isEqualTo(gameId);
        assertThat(item.getGameSnapshot().get("title").asText()).isEqualTo("Test game");
        assertThat(item.getActualValues().get("PRICE_RUB").intValue()).isEqualTo(100);
        assertThat(item.getMaxDeviation()).isEqualByComparingTo("0.1");
        // JSONB preserves JSON values, not Jackson's in-memory IntNode/LongNode distinction.
        assertThat(history.getSnapshot()).isEqualTo(mapper.readTree(snapshot.toString()));
        assertThat(games.existsById(gameId)).isFalse();
    }

    private ObjectNode payload() {
        ObjectNode node =
                mapper.createObjectNode()
                        .put("title", "Test game")
                        .put("description", "Description")
                        .put("releaseYear", 2024)
                        .put("developer", "Developer")
                        .put("publisher", "Publisher")
                        .put("coverUrl", "https://example.test/cover.png")
                        .put("sourceUrl", "https://example.test/game")
                        .put("priceRub", 100)
                        .put("playerRating", 90)
                        .put("mainStoryHours", 20)
                        .put("difficulty", 3)
                        .put("diskGb", 30)
                        .put("minSystemRequirements", "PC requirements")
                        .put("ageRating", "12+")
                        .put("dataSource", "MANUAL")
                        .put("dataUpdatedAt", "2026-01-01T00:00:00Z")
                        .put("is_demo", true);
        node.putArray("genreIds");
        node.putArray("languages").add("en");
        node.putArray("platforms").add("WINDOWS");
        node.putArray("modes").add("SINGLE_PLAYER");
        return node;
    }

    private JsonNode create(ObjectNode body) throws Exception {
        var result =
                mvc.perform(
                                post("/api/v1/admin/games")
                                        .header("Authorization", admin)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body.toString()))
                        .andExpect(status().isCreated())
                        .andExpect(header().string("Location", containsString("/api/v1/admin/games/")))
                        .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode replace(long id, ObjectNode body) throws Exception {
        var result =
                mvc.perform(
                                put("/api/v1/admin/games/" + id)
                                        .header("Authorization", admin)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body.toString()))
                        .andExpect(status().isOk())
                        .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode genre(String name) throws Exception {
        var result =
                mvc.perform(
                                post("/api/v1/admin/genres")
                                        .header("Authorization", admin)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(mapper.createObjectNode().put("name", name).toString()))
                        .andExpect(status().isCreated())
                        .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private String token(UUID id, String role) {
        Instant now = Instant.now();
        var claims =
                JwtClaimsSet.builder()
                        .issuer("game-selector")
                        .audience(List.of("game-selector"))
                        .subject(id.toString())
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(900))
                        .claim("roles", List.of(role))
                        .build();
        return "Bearer "
                + encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                        .getTokenValue();
    }
}
