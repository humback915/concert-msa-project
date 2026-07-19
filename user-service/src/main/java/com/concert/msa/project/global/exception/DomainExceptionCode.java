package com.concert.msa.project.global.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public enum DomainExceptionCode {

    EXISTS_EMAIL(HttpStatus.CONFLICT, "이미 존재하는 이메일입니다."),
    NOT_FOUND_USER(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    INVALID_PASSWORD(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다."),
    DELETED_USER(HttpStatus.FORBIDDEN, "탈퇴한 사용자입니다."),
    NOT_FOUND_USER_SESSION(HttpStatus.NOT_FOUND, "사용자의 세션을 찾을 수 없습니다.");

    final HttpStatus status;
    final String message;
}
