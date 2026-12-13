package ru.coursework.gameselector.dto.form.catalog;

import java.time.Instant;
import java.util.Set;
import ru.coursework.gameselector.dto.request.catalog.GameUpdateRequest;

/** SSR binding adapter. Validation and domain rules remain in the existing DTO/services. */
public class GameForm extends GameUpdateRequest {
    public GameForm() {
        setVersion(0L);
        setGenreIds(Set.of());
        setPlatforms(Set.of());
        setLanguages(Set.of());
        setModes(Set.of());
        setDemo(false);
        setDataSource("MANUAL");
        setDataUpdatedAt(Instant.now());
    }
}
