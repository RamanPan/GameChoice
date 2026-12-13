package ru.coursework.gameselector.dto.request.profile;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;
import ru.coursework.gameselector.dto.profile.ComputerCharacteristics;

/**
 * Описывает частичное обновление профиля. Пропущенные поля сохраняются, явный {@code null} запрещён,
 * переданные коллекции заменяют прежние целиком.
 */
public class ProfilePatch {
    @Size(min = 1, max = 100)
    private String displayName;

    @Size(max = 20)
    private Set<@NotBlank @Size(max = 32) String> preferredLanguages;

    @Size(max = 20)
    private Set<@NotBlank @Size(max = 32) String> preferredPlatforms;

    @Size(max = 50)
    private Set<@Positive Long> preferredGenreIds;

    @Valid private ComputerCharacteristics computerCharacteristics;

    public String getDisplayName() {
        return displayName;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Set<String> getPreferredLanguages() {
        return preferredLanguages;
    }

    @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
    public void setPreferredLanguages(Set<String> values) {
        preferredLanguages = values;
    }

    public Set<String> getPreferredPlatforms() {
        return preferredPlatforms;
    }

    @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
    public void setPreferredPlatforms(Set<String> values) {
        preferredPlatforms = values;
    }

    public Set<Long> getPreferredGenreIds() {
        return preferredGenreIds;
    }

    @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
    public void setPreferredGenreIds(Set<Long> values) {
        preferredGenreIds = values;
    }

    public ComputerCharacteristics getComputerCharacteristics() {
        return computerCharacteristics;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setComputerCharacteristics(ComputerCharacteristics value) {
        computerCharacteristics = value;
    }
}
