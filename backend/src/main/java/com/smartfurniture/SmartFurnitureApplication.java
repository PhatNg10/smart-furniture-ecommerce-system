package com.smartfurniture;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

import java.util.TimeZone;

// Bỏ tài khoản "user" mặc định của Spring Security, vì hệ thống có bảng tài khoản riêng
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class SmartFurnitureApplication {

    public static void main(String[] args) {
        // Mọi thời điểm trong hệ thống là giờ Việt Nam, dù chạy trên máy ở múi giờ khác
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        SpringApplication.run(SmartFurnitureApplication.class, args);
    }
}
