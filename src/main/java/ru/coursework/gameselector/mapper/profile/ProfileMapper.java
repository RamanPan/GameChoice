package ru.coursework.gameselector.mapper.profile;

import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.profile.ComputerCharacteristics;
import ru.coursework.gameselector.dto.response.profile.ProfileResponse;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Подготавливает данные профиля и предпочтений для ответа клиенту. */
@Mapper(config = MappingConfig.class)
public interface ProfileMapper {
    @Mapping(target = "userId", source = "profile.id")
    @Mapping(target = "preferredLanguages", source = "languages")
    @Mapping(target = "preferredPlatforms", source = "platforms")
    @Mapping(target = "preferredGenreIds", source = "profile.preferredGenres")
    @Mapping(target = "computerCharacteristics", source = "computerCharacteristics")
    ProfileResponse response(
            UserProfileEntity profile,
            Set<String> languages,
            Set<String> platforms,
            ComputerCharacteristics computerCharacteristics);

    default Long genreId(GenreEntity genre) {
        return genre.getId();
    }
}
