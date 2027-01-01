package com.smartfurniture.service;

import com.smartfurniture.client.Route;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Tính phí vận chuyển và giờ dự kiến đến. */
@Service
public class ShippingService {

    private static final long FIRST_KM = 4;
    private static final long NEAR_KM = 10;
    private static final long FIRST_KM_FEE = 180_000;
    private static final long NEAR_FEE_PER_KM = 14_000;
    private static final long FAR_FEE_PER_KM = 11_000;

    private static final LocalTime START_WORK = LocalTime.of(7, 0);
    // Mỗi ngày làm từ 7 giờ đến 18 giờ
    private static final long WORK_MINUTES = 11 * 60;
    // Thời gian dự phòng cho việc chất hàng và kẹt xe
    private static final long EXTRA_MINUTES = 120;

    /** 4 km đầu 180.000 đ, từ km 5 đến km 10 mỗi km 14.000 đ, từ km 11 mỗi km 11.000 đ. Km lẻ tính tròn lên. */
    public BigDecimal calculateFee(BigDecimal distanceKm) {
        long km = distanceKm.setScale(0, RoundingMode.CEILING).longValueExact();
        long nearKm = Math.max(0, Math.min(km, NEAR_KM) - FIRST_KM);
        long farKm = Math.max(0, km - NEAR_KM);
        return BigDecimal.valueOf(FIRST_KM_FEE + nearKm * NEAR_FEE_PER_KM + farKm * FAR_FEE_PER_KM);
    }

    /**
     * Ngày sớm nhất có thể giao tới nơi. Xe xuất phát từ 7 giờ ngày mai, chỉ chạy trong giờ làm và nghỉ thứ hai,
     * nên nơi xa phải đi nhiều ngày.
     */
    public LocalDate earliestInstallDate(LocalDate today, Route route) {
        long daysLeft = travelDays(route);
        LocalDate date = today;
        while (daysLeft > 0) {
            date = date.plusDays(1);
            if (date.getDayOfWeek() != DayOfWeek.MONDAY) {
                daysLeft--;
            }
        }
        return date;
    }

    /** Giờ dự kiến tới trong ngày lắp, là 7 giờ cộng với phần đường còn lại của ngày cuối. */
    public LocalDateTime estimateArrival(LocalDate installDate, Route route) {
        long lastDayMinutes = totalMinutes(route) - (travelDays(route) - 1) * WORK_MINUTES;
        return installDate.atTime(START_WORK).plusMinutes(lastDayMinutes);
    }

    private long totalMinutes(Route route) {
        return route.travelMinutes() + EXTRA_MINUTES;
    }

    private long travelDays(Route route) {
        return Math.ceilDiv(totalMinutes(route), WORK_MINUTES);
    }
}
