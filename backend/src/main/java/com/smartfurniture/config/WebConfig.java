package com.smartfurniture.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;

/** Cho phép xem các file đã tải lên qua đường dẫn /uploads. */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AppProperties properties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(Path.of(properties.uploadDir()).toAbsolutePath().toUri() + "/")
                // Tên file không bao giờ dùng lại nên trình duyệt được giữ bản đã tải trong 30 ngày
                .setCachePeriod((int) Duration.ofDays(30).toSeconds());
    }
}
