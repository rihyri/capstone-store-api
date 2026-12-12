package com.sparta.store_api.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.sparta.store_api.global.exception.ErrorCode;

@JsonInclude(Include.NON_NULL)
public record ApiResponse<T> (T data, ErrorDetail error) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(data, null);
    }

    public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(null, new ErrorDetail(errorCode.name(), message));
    }

    public record ErrorDetail(String errorCode, String errorMessage) {
    }
}
