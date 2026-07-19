package com.concert.msa.project.domain.user.mapper;

import com.concert.msa.project.domain.user.dto.response.LoginResponse;
import com.concert.msa.project.domain.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(source = "id", target = "userId")
    LoginResponse toLoginResponse(User user);
}
