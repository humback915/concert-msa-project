package com.concert.msa.project.domain.user.dto.response;

import com.concert.msa.project.global.enums.UserRole;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoginResponse {

    Long userId;
    String email;
    String name;
    UserRole role;
}
