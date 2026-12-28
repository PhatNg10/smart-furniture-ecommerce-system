package com.smartfurniture.client;

import java.math.BigDecimal;

/** Quãng đường từ cửa hàng đến nơi giao. */
public record Route(
        BigDecimal distanceKm,
        long travelMinutes
) {
}
