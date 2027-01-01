package com.smartfurniture.client;

import com.smartfurniture.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Hỏi openrouteservice quãng đường lái xe từ cửa hàng đến nơi giao. */
@Slf4j
@Component
public class OpenRouteServiceClient {

    private static final double EARTH_RADIUS_KM = 6371;
    // Dùng khi không gọi được dịch vụ: đường đi thật thường dài hơn đường chim bay khoảng 30%
    private static final double ROAD_FACTOR = 1.3;
    private static final double AVERAGE_SPEED_KMH = 30;

    private final AppProperties properties;
    private final RestClient restClient;

    public OpenRouteServiceClient(AppProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder()
                .baseUrl("https://api.heigit.org/openrouteservice")
                .requestFactory(requestFactory)
                .build();
    }

    /** Tính quãng đường. Dịch vụ bị lỗi thì ước tính, để khách vẫn đặt hàng được. */
    public Route findRoute(BigDecimal lat, BigDecimal lng) {
        if (properties.orsApiKey().isBlank()) {
            return estimate(lat.doubleValue(), lng.doubleValue());
        }
        try {
            return callService(lat, lng);
        } catch (RestClientException exception) {
            log.warn("Không gọi được openrouteservice, dùng quãng đường ước tính: {}", exception.getMessage());
            return estimate(lat.doubleValue(), lng.doubleValue());
        }
    }

    private Route callService(BigDecimal lat, BigDecimal lng) {
        // Dịch vụ này nhận kinh độ trước, vĩ độ sau
        List<List<Number>> coordinates = List.of(
                List.of(properties.store().lng(), properties.store().lat()), List.of(lng, lat));
        JsonNode body = restClient.post()
                .uri("/v2/directions/driving-car")
                .header("Authorization", properties.orsApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("coordinates", coordinates))
                .retrieve()
                .body(JsonNode.class);
        JsonNode summary = body == null ? null : body.at("/routes/0/summary");
        if (summary == null || !summary.path("distance").isNumber()) {
            throw new RestClientException("Kết quả trả về không có quãng đường");
        }
        return newRoute(summary.path("distance").asDouble() / 1000, summary.path("duration").asDouble() / 60);
    }

    private Route estimate(double lat, double lng) {
        double distanceKm = straightDistanceKm(lat, lng) * ROAD_FACTOR;
        return newRoute(distanceKm, distanceKm / AVERAGE_SPEED_KMH * 60);
    }

    // Công thức haversine: khoảng cách giữa hai tọa độ trên mặt cầu
    private double straightDistanceKm(double lat, double lng) {
        double storeLat = Math.toRadians(properties.store().lat());
        double targetLat = Math.toRadians(lat);
        double halfLat = (targetLat - storeLat) / 2;
        double halfLng = Math.toRadians(lng - properties.store().lng()) / 2;
        double value = Math.pow(Math.sin(halfLat), 2)
                + Math.cos(storeLat) * Math.cos(targetLat) * Math.pow(Math.sin(halfLng), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(value));
    }

    private Route newRoute(double distanceKm, double minutes) {
        return new Route(BigDecimal.valueOf(distanceKm).setScale(2, RoundingMode.HALF_UP), (long) Math.ceil(minutes));
    }
}
