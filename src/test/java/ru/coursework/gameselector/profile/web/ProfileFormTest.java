package ru.coursework.gameselector.profile.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import ru.coursework.gameselector.dto.profile.ComputerCharacteristics;
import ru.coursework.gameselector.dto.response.profile.ProfileResponse;
import ru.coursework.gameselector.mapper.profile.ProfileFormMapper;

class ProfileFormTest {
    @Test
    void preferenceSaveDoesNotReplaceStoredComputerCharacteristics() {
        var profile =
                new ProfileResponse(
                        UUID.randomUUID(),
                        "Игрок",
                        Set.of("ru"),
                        Set.of("WINDOWS"),
                        Set.of(1L),
                        new ComputerCharacteristics("CPU", "GPU", new BigDecimal("16"), new BigDecimal("512")));
        var mapper = Mappers.getMapper(ProfileFormMapper.class);
        var form = mapper.fromResponse(profile);
        form.setDisplayName("Новое имя");
        var patch = mapper.toPatch(form);
        assertThat(patch.getDisplayName()).isEqualTo("Новое имя");
        assertThat(patch.getPreferredGenreIds()).containsExactly(1L);
        assertThat(patch.getComputerCharacteristics()).isNull();
    }
}
