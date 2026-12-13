package ru.coursework.gameselector.mapper.catalog;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.mapper.MappingConfig;
import ru.coursework.gameselector.repository.projection.catalog.GameGenreRow;

/** Преобразует данные жанров в представление для клиента. */
@Mapper(config = MappingConfig.class)
public interface GenreMapper {
    GenreResponse response(GenreEntity genre);

    @Mapping(target = "id", source = "genreId")
    GenreResponse response(GameGenreRow row);
}
