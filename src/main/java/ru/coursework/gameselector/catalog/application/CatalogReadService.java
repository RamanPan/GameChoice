package ru.coursework.gameselector.catalog.application;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameRepository;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameSpecifications;
import ru.coursework.gameselector.shared.application.ApiException;

@Service
@Validated
@PreAuthorize("permitAll()")
@Transactional(readOnly = true)
public class CatalogReadService {
    private final GameRepository games;
    private final GameMapper details;
    public CatalogReadService(GameRepository games, GameMapper details) { this.games = games; this.details = details; }

    public CatalogPageResponse search(@NotNull CatalogQuery query) {
        // Criteria owns allowlisted ordering. Pageable is intentionally unsorted.
        var page = games.findAll(GameSpecifications.matching(query), PageRequest.of(query.page(), query.size()));
        List<Long> ids = page.getContent().stream().map(game -> game.getId()).toList();
        Map<Long, List<GenreResponse>> genres = new HashMap<>();
        Map<Long, List<String>> platforms = new HashMap<>();
        if (!ids.isEmpty()) {
            genres = games.findGenreRowsByGameIds(ids).stream().collect(Collectors.groupingBy(row -> row.gameId(),
                    Collectors.mapping(row -> new GenreResponse(row.genreId(), row.name(), row.version()), Collectors.toList())));
            platforms = games.findPlatformRowsByGameIds(ids).stream().collect(Collectors.groupingBy(row -> row.gameId(),
                    Collectors.mapping(row -> row.code(), Collectors.toList())));
        }
        Comparator<GenreResponse> genreOrder = Comparator.comparing(GenreResponse::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(GenreResponse::id);
        var genreRows = genres;
        var platformRows = platforms;
        List<GameCardResponse> content = page.getContent().stream().map(game -> new GameCardResponse(game.getId(),
                game.getTitle(), game.getCoverUrl(), game.getReleaseYear(), game.getPriceRub(),
                genreRows.getOrDefault(game.getId(), List.of()).stream().sorted(genreOrder).toList(),
                game.getPlayerRating(), game.getCriticRating(),
                platformRows.getOrDefault(game.getId(), List.of()).stream().sorted().toList(),
                game.isDemo(), game.getDataSource(), game.getDataUpdatedAt())).toList();
        return new CatalogPageResponse(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                page.isFirst(), page.isLast(), query.sort().stream().map(CatalogSort::externalValue).toList());
    }

    public GameResponse get(@NotNull @Positive Long id) {
        return games.findDetailedById(id).map(details::response).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "GAME_NOT_FOUND", "Game not found"));
    }
}
