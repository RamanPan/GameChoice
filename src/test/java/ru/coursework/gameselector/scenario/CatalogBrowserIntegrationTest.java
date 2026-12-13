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
class CatalogBrowserIntegrationTest {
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

    private jakarta.servlet.http.Cookie adminCookie() {
        return new jakarta.servlet.http.Cookie("game_selector_token", foreignBearer.substring(7));
    }

    private jakarta.servlet.http.Cookie userCookie() {
        return new jakarta.servlet.http.Cookie("game_selector_token", bearer.substring(7));
    }

    private GameEntity game(String title) {
        var game = new GameEntity(title, 2020, new BigDecimal("100"), new BigDecimal("20"));
        game.setPlayerRating(80);
        game.setDataSource("TEST");
        game.setDataUpdatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        game.addGenre(genres.findById(genre).orElseThrow());
        game.addLanguage("ru");
        game.addPlatform("WINDOWS");
        game.addMode("SINGLE_PLAYER");
        game.setDemo(true);
        return games.saveAndFlush(game);
    }

    private MockHttpServletRequestBuilder form(String path) {
        return post(path)
                .cookie(adminCookie())
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .param("title", "SSR Game")
                .param("releaseYear", "2020")
                .param("priceRub", "100.00")
                .param("diskGb", "20")
                .param("dataSource", "MANUAL")
                .param("dataUpdatedAt", "2026-01-01T00:00:00Z")
                .param("genreIds", genre.toString())
                .param("platforms", "WINDOWS")
                .param("languages", "ru")
                .param("modes", "SINGLE_PLAYER")
                .param("demo", "true")
                .param("version", "0")
                .param("criticRating", "")
                .param("criticRatingSource", "")
                .param("criticRatingUpdatedAt", "")
                .param("ageRating", "");
    }

    @Test
    void guestCatalogEmptyAndStaticFallback() throws Exception {
        mvc.perform(get("/games"))
                .andExpect(status().isOk())
                .andExpect(view().name("catalog/list"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Игры не найдены")));
        mvc.perform(get("/assets/game-cover.svg")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/games")).andExpect(status().isUnauthorized());
    }

    @Test
    void catalogNavigationIsSharedButManagementIsOnlyForAdmins() throws Exception {
        var saved = game("Shared catalog");
        String admin = mvc.perform(get("/games").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(admin).containsOnlyOnce(">Каталог</a>")
                .doesNotContain("Игры · ADMIN")
                .contains("/admin/games/new", "/admin/games/" + saved.getId() + "/edit",
                        "/admin/games/" + saved.getId() + "/delete");
        String user = mvc.perform(get("/games").cookie(userCookie()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(user).containsOnlyOnce(">Каталог</a>").doesNotContain("/admin/games");
    }

    @Test
    void catalogDefaultsToTwelveGamesAndOffersFullRows() throws Exception {
        for (int i = 1; i <= 13; i++) {
            game("Game " + i);
        }
        String html = mvc.perform(get("/games"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).containsOnlyOnce("Страница 1 из 2").contains("size=12");
        assertThat(org.springframework.util.StringUtils.countOccurrencesOf(html, "<article")).isEqualTo(12);
        String sizes = html.substring(html.indexOf("<select id=\"size\""));
        assertThat(sizes.substring(0, sizes.indexOf("</select>")))
                .containsSubsequence(">12</option>", ">24</option>", ">36</option>", ">48</option>")
                .doesNotContain(">20</option>", ">50</option>");
        String larger = mvc.perform(get("/games").param("size", "24"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(org.springframework.util.StringUtils.countOccurrencesOf(larger, "<article")).isEqualTo(13);
    }

    @Test
    void nativeGetFormEmptyOptionalRangesDoNotBecomeInvalidNumbers() throws Exception {
        game("Native search");
        mvc.perform(
                        get("/games")
                                .param("q", "Native")
                                .param("priceFrom", "")
                                .param("priceTo", "")
                                .param("yearFrom", "")
                                .param("yearTo", "")
                                .param("sort", "priceRub,asc")
                                .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Native search")));
    }

    @Test
    void browserDatesWithoutZAndConsolePlatformAreSaved() throws Exception {
        var request =
                form("/admin/games")
                        .with(http -> {
                            http.setParameter("dataUpdatedAt", "2026-01-01T16:30");
                            http.setParameter("platforms", "PS5");
                            return http;
                        });
        var result = mvc.perform(request).andExpect(status().is3xxRedirection()).andReturn();
        var saved = games.findAll().getFirst();
        assertThat(saved.getDataUpdatedAt()).isEqualTo(Instant.parse("2026-01-01T16:30:00Z"));
        mvc.perform(get(result.getResponse().getRedirectedUrl()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PS5")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("01.01.2026 16:30")));
        mvc.perform(get("/admin/games/" + saved.getId() + "/edit").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("type=\"datetime-local\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("2026-01-01T16:30:00")))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("2026-01-01T16:30:00Z"))));
    }

    @Test
    void paginationPreservesLiteralPlusInSearch() throws Exception {
        game("N++ First");
        game("N++ Second");
        game("Not matching");
        var result =
                mvc.perform(get("/games").param("q", "N++").param("size", "1")).andExpect(status().isOk()).andReturn();
        String next = (String) result.getModelAndView().getModel().get("nextUrl");
        assertThat(next).contains("q=N%2B%2B");
        mvc.perform(get(java.net.URI.create(next)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("N++ Second")));
    }

    @Test
    void guestFiltersNullRatingsAndPageLinksRetainQuery() throws Exception {
        var first = game("Alpha");
        game("Alpha two");
        game("Beta");
        var page =
                mvc.perform(
                                get("/games")
                                        .param("q", "ALPHA")
                                        .param("size", "1")
                                        .param("platforms", "WINDOWS")
                                        .param("languages", "ru")
                                        .param("genreIds", genre.toString())
                                        .param("priceTo", "100"))
                        .andExpect(status().isOk())
                        .andReturn();
        var html = page.getResponse().getContentAsString();
        assertThat(html)
                .contains(
                        "Alpha",
                        "нет данных",
                        "data-cover-fallback",
                        "/assets/game-cover.svg",
                        "Демонстрационные значения",
                        "q=ALPHA",
                        "size=1",
                        "page=1",
                        "platforms=WINDOWS");
        mvc.perform(get("/games/" + first.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("нет данных")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ролевые игры")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Одиночная игра")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("SINGLE_PLAYER"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Русский")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PC")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("01.01.2026 00:00")))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("2026-01-01T00:00:00Z"))));
        mvc.perform(get("/games").param("q", "zzzz"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Игры не найдены")));
        mvc.perform(get("/games").param("sort", "ownerId")).andExpect(status().isBadRequest());
        mvc.perform(get("/games").param("priceFrom", "200").param("priceTo", "100")).andExpect(status().isBadRequest());
        mvc.perform(get("/games/999999")).andExpect(status().isNotFound());
    }

    @Test
    void roleAndCsrfCannotBeBypassed() throws Exception {
        mvc.perform(get("/admin/games")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/games").cookie(userCookie())).andExpect(status().isForbidden());
        mvc.perform(post("/admin/games").cookie(adminCookie())).andExpect(status().isForbidden());
        mvc.perform(
                        post("/admin/games")
                                .cookie(userCookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/games").cookie(adminCookie())).andExpect(status().isOk());
    }

    @Test
    void adminCreatesEditsAndDeletesRealGame() throws Exception {
        mvc.perform(get("/admin/games/new").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(view().name("catalog/form"));
        var created = mvc.perform(form("/admin/games")).andExpect(status().is3xxRedirection()).andReturn();
        String path = created.getResponse().getRedirectedUrl();
        Long id = Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
        mvc.perform(get("/admin/games/" + id + "/edit").cookie(adminCookie())).andExpect(status().isOk());
        mvc.perform(
                        form("/admin/games/" + id)
                                .param("version", Long.toString(games.findById(id).orElseThrow().getVersion())))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/games/" + id + "/delete").cookie(adminCookie())).andExpect(status().isOk());
        mvc.perform(
                        post("/admin/games/" + id + "/delete")
                                .cookie(adminCookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(games.existsById(id)).isFalse();
    }

    @Test
    void adminValidationAndReferencesRenderAtFields() throws Exception {
        mvc.perform(
                        post("/admin/games")
                                .cookie(adminCookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf())
                                .param("title", " ")
                                .param("releaseYear", "2020")
                                .param("priceRub", "-1")
                                .param("diskGb", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("title-error")));
        mvc.perform(form("/admin/games").param("coverUrl", "javascript:alert(1)")).andExpect(status().isBadRequest());
        mvc.perform(form("/admin/games").param("genreIds", Long.toString(Long.MAX_VALUE)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void genreManagementAndReferencedDeleteConflict() throws Exception {
        mvc.perform(get("/admin/genres").cookie(adminCookie())).andExpect(status().isOk());
        mvc.perform(
                        post("/admin/genres")
                                .cookie(adminCookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf())
                                .param("name", "Fresh"))
                .andExpect(status().is3xxRedirection());
        var item = genres.findByNameIgnoreCase("Fresh").orElseThrow();
        var html = mvc.perform(get("/admin/genres").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Fresh", "/admin/genres/" + item.getId() + "/delete")
                .doesNotContain("Переименовать", "/edit", "name=\"version\"");
        mvc.perform(
                        post("/admin/genres/" + item.getId() + "/delete")
                                .cookie(adminCookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        game("References");
        mvc.perform(
                        post("/admin/genres/" + genre + "/delete")
                                .cookie(adminCookie())
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isConflict())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Жанр используется")));
    }
}
