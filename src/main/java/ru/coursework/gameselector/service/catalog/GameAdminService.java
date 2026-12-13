package ru.coursework.gameselector.service.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.dto.request.catalog.GameCreateRequest;
import ru.coursework.gameselector.dto.request.catalog.GameUpdateRequest;
import ru.coursework.gameselector.dto.request.catalog.GameWriteRequest;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.event.CatalogGameUpdated;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.mapper.catalog.GameMapper;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.validation.catalog.GameCatalogRules;

/** Проверяет и изменяет карточки игр, публикуя события об операциях администратора. */
@Service
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class GameAdminService {
    private final GameRepository games;
    private final GenreRepository genres;
    private final GameMapper mapper;
    private final GameCatalogRules rules;
    private final ApplicationEventPublisher events;

    /**
     * Проверяет характеристики и существование жанров до сохранения игры. После записи публикует событие о
     * добавлении в каталог.
     *
     * @param request данные новой карточки
     * @return созданная игра с присвоенным идентификатором
     */
    @Transactional
    public GameResponse create(@NotNull @Valid GameCreateRequest request) {
        rules.validate(request);
        List<GenreEntity> resolvedGenres = genres(request);
        GameEntity game =
                new GameEntity(
                        request.getTitle().strip(),
                        request.getReleaseYear(),
                        request.getPriceRub(),
                        request.getDiskGb());
        replace(game, request, resolvedGenres);
        games.saveAndFlush(game);
        events.publishEvent(new CatalogGameUpdated(game.getId(), "CREATE"));
        return mapper.response(game);
    }

    @Transactional(readOnly = true)
    public GameResponse get(@NotNull @Positive Long id) {
        return mapper.response(required(id));
    }

    /**
     * Сверяет версию игры перед заменой характеристик, жанров, языков, платформ и режимов.
     *
     * @param id идентификатор игры
     * @param request полная карточка и ожидаемая версия
     * @return сохранённая карточка игры
     * @throws ApiException если игра не найдена, версия устарела или настройки недопустимы
     */
    @Transactional
    public GameResponse update(@NotNull @Positive Long id, @NotNull @Valid GameUpdateRequest request) {
        rules.validate(request);
        List<GenreEntity> resolvedGenres = genres(request);
        GameEntity game = required(id);
        if (game.getVersion() != request.getVersion()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Game has changed; reload its current version");
        }
        replace(game, request, resolvedGenres);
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

    private void replace(GameEntity game, GameWriteRequest request, List<GenreEntity> genres) {
        mapper.updateScalars(request, game);
        game.setCriticRating(
                request.getCriticRating(),
                request.getCriticRatingSource() == null ? null : request.getCriticRatingSource().strip(),
                request.getCriticRatingUpdatedAt());
        new HashSet<>(game.getGenres()).forEach(game::removeGenre);
        genres.forEach(game::addGenre);
        new HashSet<>(game.getLanguages()).forEach(game::removeLanguage);
        request.getLanguages().forEach(game::addLanguage);
        new HashSet<>(game.getPlatforms()).forEach(game::removePlatform);
        request.getPlatforms().forEach(game::addPlatform);
        new HashSet<>(game.getModes()).forEach(game::removeMode);
        request.getModes().forEach(game::addMode);
    }

    private GameEntity required(Long id) {
        return games.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GAME_NOT_FOUND", "Game not found"));
    }

    private List<GenreEntity> genres(GameWriteRequest request) {
        List<GenreEntity> existing = genres.findAllById(request.getGenreIds());
        if (existing.size() != request.getGenreIds().size()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Unknown genre reference",
                    Map.of("genreIds", "Every genre must exist"));
        }
        return existing;
    }
}
