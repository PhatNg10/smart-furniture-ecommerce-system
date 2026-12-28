package com.smartfurniture.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Cho phép chạy việc chậm ở nền, ví dụ gửi email. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
