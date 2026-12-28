package com.smartfurniture.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

/** Tài khoản của khách hàng, dùng để đăng nhập, mua hàng và chat tư vấn. */
// Chỉ ghi các cột có thay đổi, để hai người sửa hai cột khác nhau cùng lúc không ghi đè nhau
@DynamicUpdate
@Entity
@Table(name = "customer")
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    // Để trống khi mới đăng ký, khách điền khi đặt hàng lần đầu
    @Column(length = 100)
    private String fullName;

    @Column(length = 15)
    private String phone;

    @Column(nullable = false)
    private boolean emailOptIn;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
