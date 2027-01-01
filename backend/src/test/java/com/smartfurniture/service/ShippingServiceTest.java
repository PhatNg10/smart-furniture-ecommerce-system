package com.smartfurniture.service;

import com.smartfurniture.client.Route;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Test ngày giao sớm nhất và giờ dự kiến tới. */
class ShippingServiceTest {

    // Thứ tư
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 12, 30);

    private final ShippingService service = new ShippingService();

    @Test
    @DisplayName("Nơi gần giao được từ ngày mai, trừ thứ hai")
    void nearPlace() {
        assertEquals(LocalDate.of(2026, 12, 31), earliest(WEDNESDAY, 30));
        assertEquals(LocalDate.of(2027, 1, 5), earliest(LocalDate.of(2027, 1, 3), 30));
        assertEquals(WEDNESDAY.atTime(9, 30), service.estimateArrival(WEDNESDAY, route(30)));
    }

    @Test
    @DisplayName("Đi vừa đủ một ngày làm thì tới lúc 18 giờ, thêm một phút thì sang ngày sau")
    void fullDay() {
        assertEquals(LocalDate.of(2026, 12, 31), earliest(WEDNESDAY, 540));
        assertEquals(WEDNESDAY.atTime(18, 0), service.estimateArrival(WEDNESDAY, route(540)));
        assertEquals(LocalDate.of(2027, 1, 1), earliest(WEDNESDAY, 541));
        assertEquals(WEDNESDAY.atTime(7, 1), service.estimateArrival(WEDNESDAY, route(541)));
    }

    @Test
    @DisplayName("Đi 5 ngày làm thì bỏ qua thứ hai")
    void farPlace() {
        // 31/12, 1/1, 2/1, 3/1, nghỉ thứ hai 4/1, tới ngày 5/1
        assertEquals(LocalDate.of(2027, 1, 5), earliest(WEDNESDAY, 4 * 660 + 60));
        assertEquals(WEDNESDAY.atTime(10, 0), service.estimateArrival(WEDNESDAY, route(4 * 660 + 60)));
    }

    private LocalDate earliest(LocalDate today, long minutes) {
        return service.earliestInstallDate(today, route(minutes));
    }

    private Route route(long minutes) {
        return new Route(BigDecimal.TEN, minutes);
    }
}
