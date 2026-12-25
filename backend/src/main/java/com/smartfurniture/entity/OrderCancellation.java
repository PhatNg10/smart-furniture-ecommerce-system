package com.smartfurniture.entity;

import com.smartfurniture.entity.enums.CancelReason;
import com.smartfurniture.entity.enums.CancelledBy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Thông tin hủy của một đơn hàng: ai hủy, lý do gì. */
@Entity
@Table(name = "order_cancellation")
@Getter
@Setter
@NoArgsConstructor
public class OrderCancellation {

    @Id
    private Long orderId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // Để trống nếu người hủy không chọn lý do
    @Enumerated(EnumType.STRING)
    private CancelReason reason;

    // Bắt buộc ghi khi chọn "Lý do khác"
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CancelledBy cancelledBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
