package com.smartfurniture.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** Cấu hình riêng của hệ thống, đọc từ phần app trong application.yml. */
@ConfigurationProperties("app")
public record AppProperties(
        String frontendUrl,
        String frontendDir,
        String uploadDir,
        String mailFrom,
        boolean jobsEnabled,
        Store store,
        Sepay sepay,
        String orsApiKey,
        FirstAdmin firstAdmin
) {

    public record Store(String name, String address, String phone, double lat, double lng) {
    }

    // demoAmount: số tiền chuyển thử thay cho số tiền thật của đơn, để trống thì chuyển đúng số tiền của đơn
    public record Sepay(String bank, String accountNumber, String accountName, String webhookSecret,
                        BigDecimal demoAmount) {
    }

    public record FirstAdmin(String email, String username, String password) {
    }
}
