package com.smartfurniture.exception;

import com.smartfurniture.dto.common.ResponseError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/** Chuyển mọi lỗi thành ResponseError. Không ghi giá trị người dùng nhập vào log vì có thể chứa mật khẩu. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Object> handleApiException(ApiException exception) {
        Map<String, String> fieldErrors = exception.getField() == null
                ? Map.of()
                : Map.of(exception.getField(), exception.getMessage());
        return ResponseEntity.status(exception.getStatus())
                .body(new ResponseError(exception.getMessage(), fieldErrors));
    }

    // Hai yêu cầu cùng lúc có thể cùng qua bước kiểm tra trùng, khi đó MySQL chặn yêu cầu đến sau
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleDataConflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ResponseError("Dữ liệu bị trùng hoặc không hợp lệ, hãy kiểm tra lại", Map.of()));
    }

    // Hai yêu cầu cùng sửa một dữ liệu, MySQL đã hủy một yêu cầu để yêu cầu kia chạy tiếp
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<Object> handleConcurrentChange() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ResponseError("Dữ liệu vừa được thay đổi ở nơi khác, hãy thử lại", Map.of()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception exception) {
        log.error("Lỗi chưa được xử lý", exception);
        return ResponseEntity.internalServerError()
                .body(new ResponseError("Hệ thống gặp lỗi, hãy thử lại sau", Map.of()));
    }

    // Dữ liệu gửi lên không đạt quy tắc ghi trong DTO
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.status(status).body(new ResponseError("Thông tin nhập chưa hợp lệ", fieldErrors));
    }

    // Các lỗi còn lại của Spring, ví dụ sai đường dẫn hoặc JSON viết sai
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        String message = status.value() == 404 ? "Không tìm thấy nội dung yêu cầu" : "Yêu cầu không hợp lệ";
        return ResponseEntity.status(status).headers(headers).body(new ResponseError(message, Map.of()));
    }
}
