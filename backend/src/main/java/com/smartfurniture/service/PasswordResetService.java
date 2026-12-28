package com.smartfurniture.service;

import com.smartfurniture.dto.auth.RequestResetPassword;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.LoginSessionManager;
import com.smartfurniture.security.UserRole;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Khách quên mật khẩu: gửi mã 6 số qua email rồi cho đặt mật khẩu mới. Mã được giữ trong phiên, không lưu CSDL. */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final String SESSION_KEY = "PASSWORD_RESET";
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    private static final Duration RESEND_WAIT = Duration.ofSeconds(60);
    private static final int MAX_TRIES = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginSessionManager loginSessionManager;
    private final EmailService emailService;
    private final AuditLogService auditLogService;

    // Lần gửi mã gần nhất của từng email, để không ai làm đầy hộp thư của người khác
    private final Map<String, Instant> lastSentTimes = new ConcurrentHashMap<>();

    // Số lần đã thử của từng mã. Đếm ở đây thay vì trong phiên, vì nhiều yêu cầu gửi cùng lúc sẽ đọc cùng một số đếm cũ
    private final Map<String, Tries> tries = new ConcurrentHashMap<>();

    /** Gửi mã. Email không có tài khoản cũng trả lời như bình thường, để người ngoài không dò được. */
    public void sendCode(String email, HttpSession session) {
        String key = email.toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        lastSentTimes.values().removeIf(time -> time.plus(RESEND_WAIT).isBefore(now));
        tries.values().removeIf(item -> item.expiresAt().isBefore(now));
        if (lastSentTimes.putIfAbsent(key, now) != null) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Mã vừa được gửi, hãy đợi 1 phút rồi thử lại");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        Customer customer = customerRepository.findByEmail(email).filter(Customer::isActive).orElse(null);
        session.setAttribute(SESSION_KEY, new ResetCode(customer == null ? null : customer.getId(),
                passwordEncoder.encode(code), now.plus(CODE_LIFETIME)));
        if (customer != null) {
            emailService.sendResetCode(customer.getEmail(), code);
        }
    }

    /** Đặt mật khẩu mới rồi đăng xuất tài khoản khỏi mọi thiết bị. */
    @Transactional
    public void reset(RequestResetPassword form, HttpSession session) {
        ResetCode saved = session == null ? null : (ResetCode) session.getAttribute(SESSION_KEY);
        if (saved == null || saved.expiresAt().isBefore(Instant.now())) {
            throw codeExpired();
        }
        int count = tries.merge(saved.codeHash(), new Tries(1, saved.expiresAt()),
                (old, added) -> new Tries(old.count() + 1, old.expiresAt())).count();
        if (count > MAX_TRIES) {
            throw codeExpired();
        }
        if (saved.customerId() == null || !passwordEncoder.matches(form.code(), saved.codeHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "code", "Mã không đúng");
        }
        session.removeAttribute(SESSION_KEY);
        Customer customer = customerRepository.findById(saved.customerId()).orElseThrow();
        customer.setPasswordHash(passwordEncoder.encode(form.newPassword()));
        auditLogService.write(AuditAction.RESET_PASSWORD,
                new CurrentUser(customer.getId(), customer.getUsername(), UserRole.CUSTOMER), null, null, null);
        loginSessionManager.closeAll(CurrentUser.customerName(customer.getId()));
    }

    private ApiException codeExpired() {
        return new ApiException(HttpStatus.BAD_REQUEST, "code", "Mã đã hết hiệu lực, hãy yêu cầu mã mới");
    }

    /** Mã đang chờ nhập. customerId để trống khi email không có tài khoản. */
    private record ResetCode(Long customerId, String codeHash, Instant expiresAt) implements Serializable {
    }

    private record Tries(int count, Instant expiresAt) {
    }
}
