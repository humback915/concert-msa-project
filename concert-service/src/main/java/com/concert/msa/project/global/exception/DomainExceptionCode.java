package com.concert.msa.project.global.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public enum DomainExceptionCode {

    // Venue
    NOT_FOUND_VENUE(HttpStatus.NOT_FOUND, "공연장을 찾을 수 없습니다."),
    NOT_FOUND_VENUE_SEAT(HttpStatus.NOT_FOUND, "공연장 좌석을 찾을 수 없습니다."),
    VENUE_HAS_CONCERTS(HttpStatus.BAD_REQUEST, "연결된 콘서트가 존재하여 삭제할 수 없습니다."),

    // Concert
    NOT_FOUND_CONCERT(HttpStatus.NOT_FOUND, "콘서트를 찾을 수 없습니다."),
    CONCERT_HAS_SCHEDULES(HttpStatus.BAD_REQUEST, "연결된 회차가 존재하여 삭제할 수 없습니다."),

    // ConcertSchedule
    NOT_FOUND_SCHEDULE(HttpStatus.NOT_FOUND, "회차를 찾을 수 없습니다."),

    // Seat
    NOT_FOUND_SEAT(HttpStatus.NOT_FOUND, "좌석을 찾을 수 없습니다."),
    SEAT_NOT_AVAILABLE(HttpStatus.CONFLICT, "선택할 수 없는 좌석입니다."),
    SEAT_NOT_HELD(HttpStatus.BAD_REQUEST, "임시 선점 상태가 아닌 좌석입니다."),
    SEAT_NOT_SOLD(HttpStatus.BAD_REQUEST, "판매 완료 상태가 아닌 좌석입니다."),

    // ConcertCategory
    NOT_FOUND_CATEGORY(HttpStatus.NOT_FOUND, "카테고리를 찾을 수 없습니다."),
    CATEGORY_HAS_CHILDREN(HttpStatus.BAD_REQUEST, "하위 카테고리가 존재하여 삭제할 수 없습니다."),
    CATEGORY_HAS_CONCERTS(HttpStatus.BAD_REQUEST, "연결된 콘서트가 존재하여 삭제할 수 없습니다.");

    final HttpStatus status;
    final String message;
}
