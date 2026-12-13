package ru.coursework.gameselector.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockCookie;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres-test")
@Testcontainers(disabledWithoutDocker = true)
@Transactional
@Import(AuthSecurityIntegrationTest.Probes.class)
class AuthSecurityIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");
    private static final String EMAIL = "security@example.test";
    private static final String PASSWORD = "Correct-Horse-42!";
    private static final String COOKIE = "game_selector_token";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", TestJwtKey::encoded);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired UserProfileRepository profiles;
    @Autowired GenreRepository genres;
    @Autowired GameRepository games;
    @Autowired PasswordEncoder passwords;
    @Autowired JwtEncoder encoder;

    @Test
    void browserRegistrationValidationIsAccessibleAndDoesNotEchoPassword() throws Exception {
        for (String page : List.of("/login", "/register")) {
            mvc.perform(get(page))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("name=\"viewport\"")))
                    .andExpect(content().string(containsString("<label")))
                    .andExpect(content().string(containsString("_csrf")))
                    .andExpect(content().string(containsString("/vendor/bootstrap/bootstrap.min.css")));
        }
        mvc.perform(post("/register").param("email", EMAIL).param("password", PASSWORD).param("displayName", "Player"))
                .andExpect(status().isForbidden());
        var invalid =
                mvc.perform(
                                post("/register")
                                        .with(csrf())
                                        .param("email", "bad")
                                        .param("password", "SecretBad1!")
                                        .param("displayName", " "))
                        .andExpect(status().isBadRequest())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(invalid).contains("role=\"alert\"", "aria-invalid=\"true\"").doesNotContain("SecretBad1!");
        mvc.perform(
                        post("/register")
                                .with(csrf())
                                .param("email", EMAIL)
                                .param("password", PASSWORD)
                                .param("displayName", "Browser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));
        assertThat(passwords.matches(PASSWORD, users.findByNormalizedEmail(EMAIL).orElseThrow().getPasswordHash()))
                .isTrue();
    }

    @Test
    void actualBrowserProfileLoginUpdateAndLogout() throws Exception {
        register(EMAIL);
        var signed =
                mvc.perform(post("/login").with(csrf()).param("email", EMAIL).param("password", PASSWORD))
                        .andExpect(status().isSeeOther())
                        .andExpect(redirectedUrl("/profile"))
                        .andReturn();
        String header = signed.getResponse().getHeader("Set-Cookie");
        assertThat(header).contains("HttpOnly", "SameSite=Lax", "Secure");
        var cookie = MockCookie.parse(header);
        var page =
                mvc.perform(get("/profile").cookie(cookie))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(page).contains("href=\"/selections\"");
        assertThat(page)
                .contains(EMAIL, "method=\"post\"", "readonly", "name=\"viewport\"")
                .doesNotContain(
                        cookie.getValue(),
                        "localStorage",
                        "sessionStorage",
                        "Мой компьютер",
                        "id=\"cpu\"",
                        "id=\"gpu\"",
                        "id=\"ramGb\"",
                        "id=\"diskGb\"");
        mvc.perform(post("/profile").cookie(cookie).param("displayName", "New")).andExpect(status().isForbidden());
        mvc.perform(post("/profile").cookie(cookie).with(csrf()).param("displayName", "New"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));
        mvc.perform(get("/profile").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"New\"")));
        mvc.perform(post("/profile").cookie(cookie).with(csrf()).param("displayName", " ").param("ramGb", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));
        mvc.perform(post("/profile").cookie(cookie).with(csrf()).param("displayName", "New").param("role", "ADMIN"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/profile").cookie(cookie)).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/games").cookie(cookie)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").cookie(cookie)).andExpect(status().isForbidden());
        var logout =
                mvc.perform(post("/logout").cookie(cookie).with(csrf())).andExpect(status().isSeeOther()).andReturn();
        assertThat(logout.getResponse().getHeader("Set-Cookie"))
                .contains("Max-Age=0", "Path=/", "HttpOnly", "SameSite=Lax");
        mvc.perform(get("/profile")).andExpect(status().is3xxRedirection());
    }

    @Test
    void staleProfileReferencesRemainVisibleAndRequireExplicitRemoval() throws Exception {
        var account = register(EMAIL);
        var profile = profiles.findById(UUID.fromString(account.get("id").asText())).orElseThrow();
        profile.setPreferredLanguages(mapper.valueToTree(java.util.Set.of("de")));
        profile.setPreferredPlatforms(mapper.valueToTree(java.util.Set.of("WINDOWS")));
        profiles.flush();
        var login =
                mvc.perform(post("/login").with(csrf()).param("email", EMAIL).param("password", PASSWORD)).andReturn();
        var cookie = MockCookie.parse(login.getResponse().getHeader("Set-Cookie"));
        String page =
                mvc.perform(get("/profile").cookie(cookie))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(page).contains("value=\"de\"", "value=\"WINDOWS\"", "checked=\"checked\"");
        mvc.perform(
                        post("/profile")
                                .cookie(cookie)
                                .with(csrf())
                                .param("displayName", "New")
                                .param("preferredLanguages", "de")
                                .param("preferredPlatforms", "WINDOWS"))
                .andExpect(status().isBadRequest());
        assertThat(profile.getPreferredLanguages().toString()).contains("de");
        mvc.perform(post("/profile").cookie(cookie).with(csrf()).param("displayName", "New"))
                .andExpect(status().is3xxRedirection());
        assertThat(profile.getPreferredLanguages()).isEmpty();
    }

    @Test
    void profileOffersAndSavesLanguagesAndConsolesWithoutCatalogGames() throws Exception {
        register(EMAIL);
        genres.saveAndFlush(new GenreEntity("RPG"));
        var shooter = genres.findByNameIgnoreCase("Shooter").orElseThrow();
        var jrpg = genres.findByNameIgnoreCase("JRPG").orElseThrow();
        String token = login();
        var cookie = new Cookie(COOKIE, token);
        String html =
                mvc.perform(get("/profile").cookie(cookie))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(html)
                .contains("Шутеры", ">RPG</label>", ">JRPG</label>", "PS5", "Xbox Series X|S", "Nintendo Switch 2")
                .contains("Русский", "Английский", "Испанский", "Японский", "Китайский", "Польский")
                .doesNotContain("JRPG — японские ролевые игры", ">Ролевые игры</label>");
        mvc.perform(
                        post("/profile")
                                .cookie(cookie)
                                .with(csrf())
                                .param("displayName", "Console player")
                                .param("preferredLanguages", "ru", "en", "es", "ja", "zh", "pl")
                                .param("preferredPlatforms", "PS5", "XBOX_SERIES", "NINTENDO_SWITCH_2")
                                .param("preferredGenreIds", shooter.getId().toString(), jrpg.getId().toString()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/v1/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredPlatforms.length()").value(3))
                .andExpect(jsonPath("$.preferredLanguages.length()").value(6))
                .andExpect(jsonPath("$.preferredGenreIds.length()").value(2));
        mvc.perform(
                        post("/profile")
                                .cookie(cookie)
                                .with(csrf())
                                .param("displayName", "Console player")
                                .param("preferredPlatforms", "UNKNOWN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void csrfRenderedByThymeleafWorksWithoutTestTokenPostprocessor() throws Exception {
        register(EMAIL);
        var anonymous = mvc.perform(get("/login")).andReturn();
        var pattern = java.util.regex.Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");
        var loginToken = pattern.matcher(anonymous.getResponse().getContentAsString());
        assertThat(loginToken.find()).isTrue();
        var login =
                mvc.perform(
                                post("/login")
                                        .session(
                                                (org.springframework.mock.web.MockHttpSession)
                                                        anonymous.getRequest().getSession(false))
                                        .param("_csrf", loginToken.group(1))
                                        .param("email", EMAIL)
                                        .param("password", PASSWORD))
                        .andExpect(status().isSeeOther())
                        .andReturn();
        var cookie = MockCookie.parse(login.getResponse().getHeader("Set-Cookie"));
        var view =
                mvc.perform(
                                get("/profile")
                                        .cookie(cookie)
                                        .session(
                                                (org.springframework.mock.web.MockHttpSession)
                                                        login.getRequest().getSession(false)))
                        .andExpect(status().isOk())
                        .andReturn();
        var html = view.getResponse().getContentAsString();
        var matcher = pattern.matcher(html);
        assertThat(matcher.find()).isTrue();
        String renderedToken = matcher.group(1);
        while (matcher.find()) {
            renderedToken = matcher.group(1);
        }
        mvc.perform(
                        get("/assets/app.css")
                                .cookie(cookie)
                                .session(
                                        (org.springframework.mock.web.MockHttpSession)
                                                view.getRequest().getSession(false)))
                .andExpect(status().isOk());
        mvc.perform(
                        post("/profile")
                                .cookie(cookie)
                                .session(
                                        (org.springframework.mock.web.MockHttpSession)
                                                view.getRequest().getSession(false))
                                .param("_csrf", loginToken.group(1))
                                .param("displayName", "Old token"))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/profile")
                                .cookie(cookie)
                                .session(
                                        (org.springframework.mock.web.MockHttpSession)
                                                view.getRequest().getSession(false))
                                .param("_csrf", renderedToken)
                                .param("displayName", "Real token")
                                .header("User-Agent", "Browser smoke")
                                .header("Accept", "text/html")
                                .header("Origin", "https://example.test")
                                .param("_preferredGenreIds", "on")
                                .param("_preferredLanguages", "on")
                                .param("_preferredPlatforms", "on"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));
    }

    @Test
    void registrationCreatesUserRoleProfileAndBcryptAndRejectsCaseInsensitiveDuplicate() throws Exception {
        JsonNode registered = register("Security@Example.test");
        UUID id = UUID.fromString(registered.get("id").asText());
        var user = users.findByNormalizedEmail(EMAIL).orElseThrow();
        assertThat(user.getPasswordHash()).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(user.getRoles()).extracting(role -> role.getCode()).containsExactly(RoleCode.USER);
        assertThat(profiles.findById(id).orElseThrow().getDisplayName()).isEqualTo("Player");
        mvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registration("SECURITY@example.test")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_EXISTS"));
        assertThat(users.count()).isEqualTo(1);
    }

    @Test
    void registrationValidationRejectsBadEmailWeakPasswordsAndAdminAssignment() throws Exception {
        mvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        mapper.writeValueAsString(
                                                Map.of("email", "bad", "password", "weak", "displayName", "Player"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        mvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"email\":\"admin@example.test\",\"password\":\""
                                                + PASSWORD
                                                + "\",\"displayName\":\"Admin\",\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isBadRequest());
        assertThat(users.count()).isZero();
    }

    @Test
    void loginReturnsFixedDtoAndWrongUnknownAndDisabledAccountsHaveSameFailure() throws Exception {
        register(EMAIL);
        mvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(credentials(EMAIL, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(cookie().doesNotExist(COOKIE));
        String wrong = failedLogin(EMAIL, "Wrong-Password-42!");
        String unknown = failedLogin("unknown@example.test", "Wrong-Password-42!");
        users.findByNormalizedEmail(EMAIL).orElseThrow().setEnabled(false);
        users.flush();
        String disabled = failedLogin(EMAIL, PASSWORD);
        for (String body : List.of(wrong, unknown, disabled)) {
            assertThat(mapper.readTree(body).get("message").asText()).isEqualTo("Invalid email or password");
            assertThat(body).doesNotContain(PASSWORD, EMAIL, "signature", "stackTrace", "passwordHash");
        }
    }

    @Test
    void cookieSessionAndQueryTokenNeverAuthenticateApiAndBadBearerDoesNotFallBack() throws Exception {
        register(EMAIL);
        String token = login();
        mvc.perform(get("/api/v1/profile").cookie(new Cookie(COOKIE, token)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        mvc.perform(get("/api/v1/profile").param("access_token", token)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/profile").cookie(new Cookie(COOKIE, token)).header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(
                        get("/api/v1/profile")
                                .cookie(new Cookie(COOKIE, "invalid"))
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void malformedExpiredAndForgedJwtReceiveGeneric401() throws Exception {
        register(EMAIL);
        String valid = login();
        String[] parts = valid.split("\\.");
        String forged =
                parts[0] + "." + parts[1] + "." + (parts[2].startsWith("A") ? "B" : "A") + parts[2].substring(1);
        UUID id = users.findByNormalizedEmail(EMAIL).orElseThrow().getId();
        var claims =
                JwtClaimsSet.builder()
                        .issuer("game-selector")
                        .audience(List.of("game-selector"))
                        .subject(id.toString())
                        .issuedAt(Instant.now().minusSeconds(1000))
                        .expiresAt(Instant.now().minusSeconds(100))
                        .claim("roles", List.of("USER"))
                        .build();
        String expired =
                encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                        .getTokenValue();
        for (String invalid : List.of("malformed-token-value", forged, expired)) {
            MvcResult response =
                    mvc.perform(get("/api/v1/profile").header("Authorization", "Bearer " + invalid))
                            .andExpect(status().isUnauthorized())
                            .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"))
                            .andReturn();
            assertThat(response.getResponse().getContentAsString())
                    .doesNotContain(invalid, "signature", "expired", "stackTrace");
        }
    }

    @Test
    void userIsDeniedAdminAndAdminPassesSecurityToUnimplemented404() throws Exception {
        register(EMAIL);
        mvc.perform(get("/api/v1/admin/not-implemented").header("Authorization", "Bearer " + login()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
        users.findByNormalizedEmail(EMAIL).orElseThrow().addRole(roles.findById(RoleCode.ADMIN).orElseThrow());
        users.flush();
        mvc.perform(get("/api/v1/admin/not-implemented").header("Authorization", "Bearer " + login()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
    }

    @Test
    void profilePatchUsesOnlyPrincipalAndValidCatalogReferences() throws Exception {
        UUID ownId = UUID.fromString(register(EMAIL).get("id").asText());
        UUID otherId = UUID.fromString(register("other@example.test").get("id").asText());
        var genre = genres.saveAndFlush(new GenreEntity("RPG"));
        var game = new GameEntity("Reference", 2024, BigDecimal.ZERO, BigDecimal.ONE);
        game.addLanguage("ru");
        game.addPlatform("WINDOWS");
        game.addGenre(genre);
        games.saveAndFlush(game);
        String token = login();
        String update =
                mapper.writeValueAsString(
                        Map.of(
                                "displayName",
                                "Updated",
                                "preferredLanguages",
                                List.of("ru"),
                                "preferredPlatforms",
                                List.of("WINDOWS"),
                                "preferredGenreIds",
                                List.of(genre.getId()),
                                "computerCharacteristics",
                                Map.of("cpu", "CPU", "gpu", "GPU", "ramGb", 16, "diskGb", 200)));
        mvc.perform(
                        patch("/api/v1/profile")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(ownId.toString()))
                .andExpect(jsonPath("$.preferredLanguages[0]").value("ru"))
                .andExpect(jsonPath("$.preferredGenreIds[0]").value(genre.getId().intValue()))
                .andExpect(jsonPath("$.computerCharacteristics.ramGb").value(16));
        mvc.perform(get("/api/v1/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Updated"));
        mvc.perform(post("/profile").cookie(new Cookie(COOKIE, token)).with(csrf()).param("displayName", "Updated"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/v1/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.computerCharacteristics.cpu").value("CPU"))
                .andExpect(jsonPath("$.computerCharacteristics.ramGb").value(16));
        assertThat(profiles.findById(otherId).orElseThrow().getDisplayName()).isEqualTo("Player");
        for (String rejected :
                List.of(
                        "{\"ownerId\":\"" + otherId + "\"}",
                        "{\"roles\":[\"ADMIN\"]}",
                        "{\"preferredGenreIds\":[999999]}",
                        "{\"preferredLanguages\":[\"unknown\"]}",
                        "{\"preferredPlatforms\":[\"unknown\"]}",
                        "{\"displayName\":null}",
                        "{\"displayName\":\"   \"}",
                        "{\"computerCharacteristics\":{\"ramGb\":-1}}")) {
            mvc.perform(
                            patch("/api/v1/profile")
                                    .header("Authorization", "Bearer " + token)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(rejected))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(
                        patch("/api/v1/profile")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"preferredGenreIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredGenreIds").isEmpty())
                .andExpect(jsonPath("$.displayName").value("Updated"));
    }

    @Test
    void htmlRequiresCookieAndCsrfAndNeverUsesBearerHeader() throws Exception {
        register(EMAIL);
        String token = login();
        Cookie cookie = new Cookie(COOKIE, token);
        mvc.perform(post("/scenarios/security-check").cookie(cookie)).andExpect(status().isForbidden());
        mvc.perform(post("/scenarios/security-check").cookie(cookie).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
        mvc.perform(post("/scenarios/security-check").with(csrf()).header("Authorization", "Bearer " + token))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/admin/security-probe").cookie(cookie).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void browserLoginCookieFlagsCsrfSessionIsolationAndLogoutAreEnforced() throws Exception {
        register(EMAIL);
        var loginPage =
                mvc.perform(get("/login"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("name=\"_csrf\"")))
                        .andReturn();
        var csrfSession = (org.springframework.mock.web.MockHttpSession) loginPage.getRequest().getSession(false);
        assertThat(csrfSession).isNotNull();
        mvc.perform(post("/login").param("email", EMAIL).param("password", PASSWORD)).andExpect(status().isForbidden());
        var signedIn =
                mvc.perform(
                                post("/login")
                                        .session(csrfSession)
                                        .with(csrf())
                                        .param("email", EMAIL)
                                        .param("password", PASSWORD))
                        .andExpect(status().isSeeOther())
                        .andReturn();
        MockCookie cookie = MockCookie.parse(signedIn.getResponse().getHeader("Set-Cookie"));
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getMaxAge()).isEqualTo(3600);
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getDomain()).isNull();
        var session = (org.springframework.mock.web.MockHttpSession) signedIn.getRequest().getSession(false);
        mvc.perform(get("/api/v1/profile").session(session).cookie(cookie)).andExpect(status().isUnauthorized());
        mvc.perform(post("/scenarios/security-check").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/scenarios/security-check").cookie(cookie).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/logout").cookie(cookie)).andExpect(status().isForbidden());
        var signedOut =
                mvc.perform(post("/logout").cookie(cookie).with(csrf())).andExpect(status().isSeeOther()).andReturn();
        MockCookie deleted = MockCookie.parse(signedOut.getResponse().getHeader("Set-Cookie"));
        assertThat(deleted.getName()).isEqualTo(cookie.getName());
        assertThat(deleted.getPath()).isEqualTo(cookie.getPath());
        assertThat(deleted.getDomain()).isEqualTo(cookie.getDomain());
        assertThat(deleted.getMaxAge()).isZero();
        assertThat(deleted.isHttpOnly()).isTrue();
    }

    @Test
    void oversizedBrowserCredentialsAreRejectedSafely() throws Exception {
        register(EMAIL);
        mvc.perform(post("/login").with(csrf()).param("email", EMAIL).param("password", "x".repeat(1000)))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(cookie().doesNotExist(COOKIE));
    }

    @Test
    void apiLogoutDoesNotClaimRevocation() throws Exception {
        register(EMAIL);
        String token = login();
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get("/api/v1/profile").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void errorsUseOneSafeFormatFor400401403404And500() throws Exception {
        register(EMAIL);
        String token = login();
        mvc.perform(get("/api/v1/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.fieldErrors").isMap())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.path").value("/api/v1/profile"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("MALFORMED_REQUEST"));
        mvc.perform(get("/api/v1/security-test/forbidden").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
        String error =
                mvc.perform(get("/api/v1/security-test/error").header("Authorization", "Bearer " + token))
                        .andExpect(status().isInternalServerError())
                        .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(error).doesNotContain("sensitive-internal-detail", "IllegalStateException", PASSWORD, token);
    }

    private JsonNode register(String email) throws Exception {
        var response =
                mvc.perform(
                                post("/api/v1/auth/register")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(registration(email)))
                        .andExpect(status().isCreated())
                        .andReturn();
        return mapper.readTree(response.getResponse().getContentAsString());
    }

    private String registration(String email) throws Exception {
        return mapper.writeValueAsString(Map.of("email", email, "password", PASSWORD, "displayName", "Player"));
    }

    private String credentials(String email, String password) throws Exception {
        return mapper.writeValueAsString(Map.of("email", email, "password", password));
    }

    private String login() throws Exception {
        var response =
                mvc.perform(
                                post("/api/v1/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(credentials(EMAIL, PASSWORD)))
                        .andExpect(status().isOk())
                        .andReturn();
        return mapper.readTree(response.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String failedLogin(String email, String password) throws Exception {
        return mvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(credentials(email, password)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    @Test
    @org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
    void cookieOnlyMutationsAndCredentialsAreNotLogged(org.springframework.boot.test.system.CapturedOutput output)
            throws Exception {
        register(EMAIL);
        String token = login();
        Cookie cookie = new Cookie(COOKIE, token);
        mvc.perform(
                        patch("/api/v1/profile")
                                .cookie(cookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"displayName\":\"Unauthorized change\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/scenarios").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/admin/games").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/login").with(csrf()).param("email", EMAIL).param("password", PASSWORD))
                .andExpect(status().isSeeOther());
        failedLogin(EMAIL, "Wrong-Password-42!");
        assertThat(output.getAll()).doesNotContain(PASSWORD, "Wrong-Password-42!", token);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Probes {
        @Bean
        ProtectedPages protectedPages() {
            return new ProtectedPages();
        }
    }

    /** Test-only handlers verify future HTML policy and error handling; never packaged in the app. */
    @RestController
    static class ProtectedPages {
        @PostMapping("/scenarios/security-check")
        String profile() {
            return "ok";
        }

        @PostMapping("/admin/security-probe")
        String admin() {
            return "ok";
        }

        @GetMapping("/api/v1/security-test/forbidden")
        @PreAuthorize("hasRole('ADMIN')")
        String forbidden() {
            return "ok";
        }

        @GetMapping("/api/v1/security-test/error")
        String error() {
            throw new IllegalStateException("sensitive-internal-detail");
        }
    }
}
