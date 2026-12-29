package com.smartfurniture.service;

import com.smartfurniture.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Chặn dò mật khẩu: sai 5 lần thì phải đợi 15 phút, tính theo tên đăng nhập và địa chỉ IP. */
@Service
@RequiredArgsConstructor
public class LoginLimitService {

    private static final int MAX_TRIES = 5;
    private static final Duration WAIT = Duration.ofMinutes(15);

    // Yêu cầu đang xử lý, Spring tự đưa vào đúng yêu cầu của từng người
    private final HttpServletRequest request;

    // Giữ trong bộ nhớ, khởi động lại backend thì đếm lại từ đầu
    private final Map<String, Tries> tries = new ConcurrentHashMap<>();

    /** Đếm một lần thử trước khi so mật khẩu, để nhiều yêu cầu gửi cùng lúc không vượt được giới hạn. */
    public void countTry(String accountType, String login) {
        Instant now = Instant.now();
        tries.values().removeIf(item -> item.expiresAt().isBefore(now));
        Tries current = tries.compute(key(accountType, login), (key, old) -> {
            if (old == null) {
                return new Tries(1, now.plus(WAIT));
            }
            // Đã bị chặn thì giữ nguyên thời hạn, để thử tiếp không làm chặn lâu thêm
            return new Tries(old.count() + 1, old.count() < MAX_TRIES ? now.plus(WAIT) : old.expiresAt());
        });
        if (current.count() > MAX_TRIES) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Đăng nhập sai quá nhiều lần, hãy thử lại sau 15 phút");
        }
    }

    /** Đăng nhập đúng thì xóa số lần sai trước đó. */
    public void clear(String accountType, String login) {
        tries.remove(key(accountType, login));
    }

    private String key(String accountType, String login) {
        return accountType + "|" + login.strip().toLowerCase(Locale.ROOT) + "|" + request.getRemoteAddr();
    }

    private record Tries(int count, Instant expiresAt) {
    }
}
