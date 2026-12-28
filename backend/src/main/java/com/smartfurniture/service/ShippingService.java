package com.smartfurniture.service;

import com.smartfurniture.client.Route;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
    private static final LocalTime END_WORK = LocalTime.of(18, 0);
    // Thời gian dự phòng cho việc chất hàng và kẹt xe
    private static final long EXTRA_MINUTES = 120;

    /** 4 km đầu 180.000 đ, từ km 5 đến km 10 mỗi km 14.000 đ, từ km 11 mỗi km 11.000 đ. Km lẻ tính tròn lên. */
    public BigDecimal calculateFee(BigDecimal distanceKm) {
        long km = distanceKm.setScale(0, RoundingMode.CEILING).longValueExact();
        long nearKm = Math.max(0, Math.min(km, NEAR_KM) - FIRST_KM);
        long farKm = Math.max(0, km - NEAR_KM);
        return BigDecimal.valueOf(FIRST_KM_FEE + nearKm * NEAR_FEE_PER_KM + farKm * FAR_FEE_PER_KM);
    }

    /** Đội lắp xuất phát lúc 7 giờ. Nơi quá xa thì lấy mốc cuối giờ làm của ngày lắp. */
    public LocalDateTime estimateArrival(LocalDate installDate, Route route) {
        LocalDateTime arrival = installDate.atTime(START_WORK).plusMinutes(route.travelMinutes() + EXTRA_MINUTES);
        LocalDateTime endOfWork = installDate.atTime(END_WORK);
        return arrival.isAfter(endOfWork) ? endOfWork : arrival;
    }
}
