package com.sparta.store_api.global.exception;

import jakarta.servlet.http.HttpSession;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 리소스를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),

    // 인증 · 권한
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "만료된 토큰입니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 Refresh Token 입니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "로그인 시도 횟수를 초과했습니다."),
    CANNOT_CHANGE_OWN_ROLE(HttpStatus.BAD_REQUEST, "자기 자신의 권한은 변경할 수 없습니다."),

    // 회원
    NOT_FOUND_USER(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),

    // 상품 · 주문 · 포인트 · 쿠폰
    NOT_FOUND_PRODUCT(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
    OUT_OF_STOCK(HttpStatus.CONFLICT, "재고가 부족합니다."),
    INSUFFICIENT_POINT(HttpStatus.CONFLICT, "포인트 잔액이 부족합니다."),
    CANCEL_NOT_ALLOWED(HttpStatus.CONFLICT, "취소할 수 없는 주문 상태입니다."),
    COUPON_NOT_APPLICABLE(HttpStatus.BAD_REQUEST, "적용할 수 없는 쿠폰입니다."),
    INVALID_PRODUCT_OPTION(HttpStatus.BAD_REQUEST, "상품 옵션 형식이 올바르지 않습니다."),
    NOT_FOUND_POINT_CHARGE(HttpStatus.NOT_FOUND, "포인트 충전 신청을 찾을 수 없습니다."),
    ALREADY_PROCESSED_CHARGE(HttpStatus.CONFLICT, "이미 처리된 충전 신청입니다."),
    INVALID_COUPON_POLICY(HttpStatus.BAD_REQUEST, "쿠폰 정책이 올바르지 않습니다."),
    NOT_FOUND_COUPON(HttpStatus.NOT_FOUND, "쿠폰을 찾을 수 없습니다."),
    COUPON_NOT_ISSUABLE(HttpStatus.CONFLICT, "발급이 종료된 쿠폰입니다."),
    COUPON_SOLD_OUT(HttpStatus.CONFLICT, "쿠폰이 모두 소진되었습니다."),
    ALREADY_ISSUED_COUPON(HttpStatus.CONFLICT, "이미 발급받은 쿠폰입니다."),
    NOT_FOUND_SKU(HttpStatus.NOT_FOUND, "상품 옵션을 찾을 수 없습니다."),
    PRODUCT_NOT_PURCHASABLE(HttpStatus.CONFLICT, "현재 구매할 수 없는 상품입니다."),
    DUPLICATE_ORDER(HttpStatus.CONFLICT, "이미 처리된 주문 요청입니다.");

    private final HttpStatus status;
    private final String message;
}