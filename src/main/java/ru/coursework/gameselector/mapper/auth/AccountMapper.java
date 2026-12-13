package ru.coursework.gameselector.mapper.auth;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.response.auth.AccountResponse;
import ru.coursework.gameselector.entity.auth.RoleEntity;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Формирует представление учётной записи без пароля и его хеша. */
@Mapper(config = MappingConfig.class)
public interface AccountMapper {
    @Mapping(target = "email", source = "normalizedEmail")
    AccountResponse response(UserEntity user);

    default RoleCode roleCode(RoleEntity role) {
        return role.getCode();
    }
}
