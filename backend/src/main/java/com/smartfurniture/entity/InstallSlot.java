package com.smartfurniture.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Lịch làm việc của đội lắp đặt: một đội nhận một đơn trong một ngày. */
@Entity
@Table(name = "install_slot", uniqueConstraints = @UniqueConstraint(columnNames = {"work_date", "team_id"}))
@Getter
@Setter
@NoArgsConstructor
public class InstallSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate workDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private InstallTeam team;

    // Đơn hàng đã đặt lịch, để trống nếu đội còn rảnh ngày đó
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", unique = true)
    private Order order;

    // Lúc gửi email nhắc khách, để trống nếu chưa gửi
    private LocalDateTime remindedAt;
}
