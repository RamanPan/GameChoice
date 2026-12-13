package ru.coursework.gameselector.mapper.profile;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.form.profile.ProfileForm;
import ru.coursework.gameselector.dto.request.profile.ProfilePatch;
import ru.coursework.gameselector.dto.response.profile.ProfileResponse;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Преобразует данные между формой редактирования и запросами профиля. */
@Mapper(config = MappingConfig.class)
public interface ProfileFormMapper {
    @Mapping(target = "computerCharacteristics", ignore = true)
    ProfileForm fromResponse(ProfileResponse response);

    @Mapping(target = "computerCharacteristics", ignore = true)
    ProfilePatch toPatch(ProfileForm form);
}
