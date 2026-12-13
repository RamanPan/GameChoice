package ru.coursework.gameselector.mapper.catalog;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import ru.coursework.gameselector.dto.request.catalog.GameWriteRequest;
import ru.coursework.gameselector.dto.response.catalog.GameCardResponse;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Заполняет поля сущности игры и формирует краткие и подробные представления каталога. */
@Mapper(config = MappingConfig.class, uses = GenreMapper.class)
public abstract class GameMapper {
    @Mapping(target = "createdAt", source = "audit.createdAt")
    @Mapping(target = "updatedAt", source = "audit.updatedAt")
    @Mapping(target = "platforms", source = "platforms", qualifiedByName = "sortedCodes")
    @Mapping(target = "languages", source = "languages", qualifiedByName = "sortedCodes")
    @Mapping(target = "modes", source = "modes", qualifiedByName = "sortedCodes")
    @Mapping(target = "genres", source = "genres", qualifiedByName = "sortedGenres")
    public abstract GameResponse response(GameEntity game);

    @Mapping(target = "genres", source = "genres", qualifiedByName = "sortedGenreResponses")
    @Mapping(target = "platforms", source = "platforms", qualifiedByName = "sortedPlatformResponses")
    public abstract GameCardResponse card(GameEntity game, List<GenreResponse> genres, List<String> platforms);

    @Mapping(target = "title", expression = "java(request.getTitle().strip())")
    @Mapping(target = "dataSource", expression = "java(request.getDataSource().strip())")
    @Mapping(target = "genres", ignore = true)
    @Mapping(target = "languages", ignore = true)
    @Mapping(target = "platforms", ignore = true)
    @Mapping(target = "modes", ignore = true)
    public abstract void updateScalars(GameWriteRequest request, @MappingTarget GameEntity game);

    protected abstract List<GenreResponse> genreResponses(Set<GenreEntity> genres);

    @Named("sortedGenres")
    protected List<GenreResponse> sortedGenres(Set<GenreEntity> genres) {
        return sortedGenreResponses(genreResponses(genres));
    }

    @Named("sortedGenreResponses")
    protected List<GenreResponse> sortedGenreResponses(List<GenreResponse> genres) {
        return genres.stream()
                .sorted(
                        Comparator.comparing(GenreResponse::name, String.CASE_INSENSITIVE_ORDER)
                                .thenComparing(GenreResponse::id))
                .toList();
    }

    @Named("sortedPlatformResponses")
    protected List<String> sortedPlatformResponses(List<String> codes) {
        return codes.stream().sorted().toList();
    }

    @Named("sortedCodes")
    protected List<String> sortedCodes(Set<String> codes) {
        return codes.stream().sorted().toList();
    }
}
