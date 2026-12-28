package com.smartfurniture.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Lỗi có thông báo cho người dùng. Service ném ra, GlobalExceptionHandler chuyển thành phản hồi. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    // Trường nhập bị lỗi, để trống nếu lỗi không thuộc trường nào
    private final String field;

    public ApiException(HttpStatus status, String message) {
        this(status, null, message);
    }

    public ApiException(HttpStatus status, String field, String message) {
        super(message);
        this.status = status;
        this.field = field;
    }
}
