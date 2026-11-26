package ru.coursework.gameselector.catalog.application;

import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import ru.coursework.gameselector.catalog.domain.CatalogGameUpdated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameEntity;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameRepository;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreEntity;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;
import ru.coursework.gameselector.shared.application.ApiException;

@Service
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class GameAdminService {
    private final GameRepository games;
    private final GenreRepository genres;
    private final GameMapper mapper;
    private final GameCatalogRules rules;
    private final ApplicationEventPublisher events;

    public GameAdminService(GameRepository games, GenreRepository genres, GameMapper mapper, GameCatalogRules rules,
            ApplicationEventPublisher events) {
        this.games = games;
        this.genres = genres;
        this.mapper = mapper;
        this.rules = rules;
        this.events = events;
    }

    @Transactional
    public GameResponse create(@NotNull @Valid GameCreateRequest request) {
        rules.validate(request);
        List<GenreEntity> resolvedGenres = genres(request);
        GameEntity game = new GameEntity(request.getTitle().strip(), request.getReleaseYear(), request.getPriceRub(), request.getDiskGb());
        mapper.replace(game, request, resolvedGenres);
        games.saveAndFlush(game);
        events.publishEvent(new CatalogGameUpdated(game.getId(), "CREATE"));
        return mapper.response(game);
    }

    @Transactional(readOnly = true)
    public GameResponse get(@NotNull @Positive Long id) { return mapper.response(required(id)); }

    @Transactional
    public GameResponse update(@NotNull @Positive Long id, @NotNull @Valid GameUpdateRequest request) {
        rules.validate(request);
        List<GenreEntity> resolvedGenres = genres(request);
        GameEntity game = required(id);
        if (game.getVersion() != request.getVersion()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Game has changed; reload its current version");
        }
        mapper.replace(game, request, resolvedGenres);
        games.flush();
        events.publishEvent(new CatalogGameUpdated(game.getId(), "UPDATE"));
        return mapper.response(game);
    }

    @Transactional
    public void delete(@NotNull @Positive Long id) {
        games.delete(required(id));
        games.flush();
        events.publishEvent(new CatalogGameUpdated(id, "DELETE"));
    }

    private GameEntity required(Long id) {
        return games.findDetailedById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "GAME_NOT_FOUND", "Game not found"));
    }

    private List<GenreEntity> genres(GameWriteRequest request) {
        List<GenreEntity> existing = genres.findAllById(request.getGenreIds());
        if (existing.size() != request.getGenreIds().size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Unknown genre reference",
                    Map.of("genreIds", "Every genre must exist"));
        }
        return existing;
    }
}
