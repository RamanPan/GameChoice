package ru.coursework.gameselector.profile.web;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.profile.application.ComputerCharacteristics;
import ru.coursework.gameselector.profile.application.ProfileResponse;
import static org.assertj.core.api.Assertions.assertThat;

class ProfileFormTest {
    @Test void preferenceSaveDoesNotReplaceStoredComputerCharacteristics() {
        var profile = new ProfileResponse(UUID.randomUUID(), "Игрок", Set.of("ru"), Set.of("WINDOWS"),
                Set.of(1L), new ComputerCharacteristics("CPU", "GPU", new BigDecimal("16"), new BigDecimal("512")));
        var form = ProfileForm.from(profile);
        form.setDisplayName("Новое имя");
        var patch = form.patch();
        assertThat(patch.getDisplayName()).isEqualTo("Новое имя");
        assertThat(patch.getPreferredGenreIds()).containsExactly(1L);
        assertThat(patch.getComputerCharacteristics()).isNull();
    }
}
