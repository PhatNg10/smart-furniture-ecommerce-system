package com.smartfurniture.service;

import com.smartfurniture.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Gửi email, nội dung lấy từ các file trong templates/email. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    // Tên miền của tài khoản mẫu, không có hộp thư thật nên gửi đi sẽ bị trả lại
    private static final String SAMPLE_DOMAIN = "@example.com";

    private final JavaMailSender mailSender;
    private final ITemplateEngine templateEngine;
    private final AppProperties properties;

    /** Gửi mã đặt lại mật khẩu. Chạy ở nền để thời gian trả lời không cho biết email có tài khoản hay không. */
    @Async
    public void sendResetCode(String email, String code) {
        send(email, "Mã đặt lại mật khẩu", "email/reset-password", Map.of("code", code));
    }

    /** Trả về false khi máy chủ email đang lỗi, nên gửi lại sau. Địa chỉ không có thật thì bỏ qua, không gửi lại. */
    public boolean send(String to, String subject, String template, Map<String, Object> variables) {
        if (to.endsWith(SAMPLE_DOMAIN)) {
            log.debug("Bỏ qua email \"{}\" của tài khoản mẫu", subject);
            return true;
        }
        Context context = new Context();
        context.setVariables(variables);
        context.setVariable("storeName", properties.store().name());
        context.setVariable("storeAddress", properties.store().address());
        context.setVariable("storePhone", properties.store().phone());
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.mailFrom(), properties.store().name());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(templateEngine.process(template, context), true);
            mailSender.send(message);
            return true;
        } catch (MailException | MessagingException | UnsupportedEncodingException exception) {
            log.warn("Không gửi được email \"{}\": {}", subject, exception.getMessage());
            return isWrongAddress(exception);
        }
    }

    private boolean isWrongAddress(Exception exception) {
        return exception instanceof MailSendException failed && failed.getFailedMessages().values().stream()
                .anyMatch(cause -> cause instanceof SendFailedException refused
                        && refused.getInvalidAddresses() != null && refused.getInvalidAddresses().length > 0);
    }
}
