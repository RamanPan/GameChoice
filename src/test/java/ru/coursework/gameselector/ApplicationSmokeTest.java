package ru.coursework.gameselector;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.coursework.gameselector.auth.infrastructure.persistence.UserRepository;
import ru.coursework.gameselector.auth.infrastructure.persistence.RoleRepository;
import ru.coursework.gameselector.profile.infrastructure.persistence.UserProfileRepository;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameRepository;
import ru.coursework.gameselector.security.TestJwtKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationSmokeTest {
    // This retained web-only smoke test has no DB. Real auth tests use PostgreSQL without mocks.
    @MockitoBean private UserRepository users;
    @MockitoBean private RoleRepository roles;
    @MockitoBean private UserProfileRepository profiles;
    @MockitoBean private GenreRepository genres;
    @MockitoBean private GameRepository games;
    @MockitoBean private ru.coursework.gameselector.selection.infrastructure.persistence.SelectionResultRepository results;
    @MockitoBean private jakarta.persistence.EntityManager selectionEntityManager;
    @MockitoBean private ru.coursework.gameselector.scenario.infrastructure.persistence.SelectionScenarioRepository scenarios;

    @DynamicPropertySource
    static void testKey(DynamicPropertyRegistry registry) { registry.add("app.jwt.secret", TestJwtKey::encoded); }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ApplicationContext context;

    @Test
    void healthIsPublicAndExposesOnlyUp() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string("UP"));
    }

    @Test
    void businessEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/profile"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/games"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void unsafeRequestsWithoutCsrfAreRejected() throws Exception {
        mvc.perform(post("/health"))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertThat(result.getRequest()
                        .getAttribute(CsrfToken.class.getName()))
                        .isInstanceOf(CsrfToken.class));
    }

    @Test
    void testProfileExplicitlyRunsWithoutPersistence() {
        assertThat(context.getBeansOfType(DataSource.class)).isEmpty();
        assertThat(context.containsBean("springSecurityFilterChain")).isTrue();
    }
}
