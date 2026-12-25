package com.smartfurniture.dto.customer;

/** Hồ sơ của khách, trả về cho chính khách đó xem. */
public record ResponseProfile(
        String email,
        String username,
        String fullName,
        String phone,
        boolean emailOptIn
) {
}
