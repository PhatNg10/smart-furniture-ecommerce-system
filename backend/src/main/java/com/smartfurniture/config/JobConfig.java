package com.smartfurniture.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Bật các tác vụ hẹn giờ. Khi chạy test thì tắt. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("app.jobs-enabled")
public class JobConfig {
}
