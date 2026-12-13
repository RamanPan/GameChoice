package ru.coursework.gameselector.mapper.catalog;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.form.catalog.GameForm;
import ru.coursework.gameselector.dto.request.catalog.GameCreateRequest;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Связывает форму администратора с данными карточки игры и запросами на запись. */
@Mapper(config = MappingConfig.class)
public interface GameFormMapper {
    @Mapping(target = "genreIds", source = "genres")
    GameForm fromResponse(GameResponse source);

    GameCreateRequest toCreateRequest(GameForm form);

    default Long genreId(GenreResponse genre) {
        return genre.id();
    }
}
