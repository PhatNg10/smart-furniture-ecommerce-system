package com.smartfurniture.config;

import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.StaffType;
import com.smartfurniture.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Tạo quản trị viên đầu tiên khi khởi động, lấy thông tin từ file .env. Đã có quản trị viên thì không làm gì. */
@Slf4j
@Component
@RequiredArgsConstructor
public class FirstAdminCreator implements ApplicationRunner {

    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        if (staffRepository.existsByType(StaffType.ADMIN)) {
            return;
        }
        AppProperties.FirstAdmin info = properties.firstAdmin();
        if (info.email().isBlank() || info.username().isBlank() || info.password().isBlank()) {
            log.warn("Chưa có quản trị viên. Điền ADMIN_EMAIL, ADMIN_USERNAME, ADMIN_PASSWORD trong file .env rồi chạy lại");
            return;
        }

        Staff admin = new Staff();
        admin.setEmail(info.email());
        admin.setUsername(info.username());
        admin.setPasswordHash(passwordEncoder.encode(info.password()));
        admin.setFullName("Quản trị viên");
        admin.setPhone("0000000000");
        admin.setAddress("Chưa cập nhật");
        admin.setType(StaffType.ADMIN);
        staffRepository.save(admin);
        log.info("Đã tạo quản trị viên đầu tiên: {}", info.username());
    }
}
