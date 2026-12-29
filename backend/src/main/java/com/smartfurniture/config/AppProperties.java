package com.smartfurniture.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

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

    public record Sepay(String bank, String accountNumber, String accountName, String webhookSecret) {
    }

    public record FirstAdmin(String email, String username, String password) {
    }
}
