package ru.coursework.gameselector.catalog.application;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameEntity;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreEntity;

@Component
public class GameMapper {
    public void replace(GameEntity game, GameWriteRequest request, Collection<GenreEntity> genres) {
        game.setTitle(request.getTitle().strip());
        game.setDescription(request.getDescription());
        game.setReleaseYear(request.getReleaseYear());
        game.setDeveloper(request.getDeveloper());
        game.setPublisher(request.getPublisher());
        game.setCoverUrl(request.getCoverUrl());
        game.setSourceUrl(request.getSourceUrl());
        game.setPriceRub(request.getPriceRub());
        game.setPlayerRating(request.getPlayerRating());
        game.setCriticRating(request.getCriticRating(), request.getCriticRatingSource() == null
                ? null : request.getCriticRatingSource().strip(), request.getCriticRatingUpdatedAt());
        game.setMainStoryHours(request.getMainStoryHours());
        game.setDifficulty(request.getDifficulty());
        game.setDiskGb(request.getDiskGb());
        game.setMinSystemRequirements(request.getMinSystemRequirements());
        game.setAgeRating(request.getAgeRating());
        game.setDataSource(request.getDataSource().strip());
        game.setDataUpdatedAt(request.getDataUpdatedAt());
        game.setDemo(request.getDemo());
        new HashSet<>(game.getGenres()).forEach(game::removeGenre);
        genres.forEach(game::addGenre);
        new HashSet<>(game.getLanguages()).forEach(game::removeLanguage);
        request.getLanguages().forEach(game::addLanguage);
        new HashSet<>(game.getPlatforms()).forEach(game::removePlatform);
        request.getPlatforms().forEach(game::addPlatform);
        new HashSet<>(game.getModes()).forEach(game::removeMode);
        request.getModes().forEach(game::addMode);
    }

    public GameResponse response(GameEntity game) {
        List<GenreResponse> genres = game.getGenres().stream()
                .sorted(Comparator.comparing(GenreEntity::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(GenreEntity::getId))
                .map(genre -> new GenreResponse(genre.getId(), genre.getName(), genre.getVersion())).toList();
        return new GameResponse(game.getId(), game.getVersion(), game.getTitle(), game.getDescription(), game.getReleaseYear(),
                game.getDeveloper(), game.getPublisher(), game.getCoverUrl(), game.getSourceUrl(), game.getPriceRub(),
                game.getPlayerRating(), game.getCriticRating(), game.getCriticRatingSource(), game.getCriticRatingUpdatedAt(),
                game.getMainStoryHours(), game.getDifficulty(), game.getDiskGb(), game.getMinSystemRequirements(),
                game.getPlatforms().stream().sorted().toList(), game.getLanguages().stream().sorted().toList(), genres,
                game.getModes().stream().sorted().toList(), game.getAgeRating(), game.getDataSource(), game.getDataUpdatedAt(),
                game.isDemo(), game.getAudit().getCreatedAt(), game.getAudit().getUpdatedAt());
    }
}
