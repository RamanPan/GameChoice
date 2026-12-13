package ru.coursework.gameselector.service.catalog;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.dto.response.catalog.CatalogPageResponse;
import ru.coursework.gameselector.dto.response.catalog.GameCardResponse;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.mapper.catalog.GameMapper;
import ru.coursework.gameselector.mapper.catalog.GenreMapper;
import ru.coursework.gameselector.model.catalog.CatalogQuery;
import ru.coursework.gameselector.model.catalog.CatalogSort;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.specification.GameSpecifications;

/** Выполняет поиск по каталогу и загружает подробные сведения об игре. */
@Service
@Validated
@PreAuthorize("permitAll()")
@Transactional(readOnly = true)
public class CatalogReadService {
    private final GameRepository games;
    private final GameMapper details;
    private final GenreMapper genreMapper;

    public CatalogReadService(GameRepository games, GameMapper details, GenreMapper genreMapper) {
        this.games = games;
        this.details = details;
        this.genreMapper = genreMapper;
    }

    /**
     * Находит страницу игр по фильтрам и сортировке запроса. Для найденных идентификаторов отдельно
     * загружает жанры и платформы всей страницы, избегая запросов для каждой карточки.
     *
     * @param query параметры поиска, сортировки и разбиения на страницы
     * @return карточки игр и сведения о числе результатов и страниц
     */
    public CatalogPageResponse search(@NotNull CatalogQuery query) {
        // Criteria owns allowlisted ordering. Pageable is intentionally unsorted.
        var page = games.findAll(GameSpecifications.matching(query), PageRequest.of(query.page(), query.size()));
        List<Long> ids = page.getContent().stream().map(game -> game.getId()).toList();
        Map<Long, List<GenreResponse>> genres = new HashMap<>();
        Map<Long, List<String>> platforms = new HashMap<>();
        if (!ids.isEmpty()) {
            genres =
                    games.findGenreRowsByGameIds(ids).stream()
                            .collect(
                                    Collectors.groupingBy(
                                            row -> row.getGameId(),
                                            Collectors.mapping(genreMapper::response, Collectors.toList())));
            platforms =
                    games.findPlatformRowsByGameIds(ids).stream()
                            .collect(
                                    Collectors.groupingBy(
                                            row -> row.getGameId(),
                                            Collectors.mapping(row -> row.getCode(), Collectors.toList())));
        }
        var genreRows = genres;
        var platformRows = platforms;
        List<GameCardResponse> content =
                page.getContent().stream()
                        .map(game ->
                                details.card(
                                        game,
                                        genreRows.getOrDefault(game.getId(), List.of()),
                                        platformRows.getOrDefault(game.getId(), List.of())))
                        .toList();
        return new CatalogPageResponse(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                query.sort().stream().map(CatalogSort::externalValue).toList());
    }

    public GameResponse get(@NotNull @Positive Long id) {
        return games.findDetailedById(id)
                .map(details::response)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GAME_NOT_FOUND", "Game not found"));
    }
}
