package com.smartfurniture.entity;

import com.smartfurniture.entity.enums.OrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Đơn hàng: người mua, nơi giao, phí vận chuyển và trạng thái xử lý. */
@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // Nhân viên lập đơn tại cửa hàng, để trống nếu khách tự đặt trên website
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id")
    private Staff staff;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_id")
    private Voucher voucher;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    // Mã in trên hóa đơn để kiểm tra hóa đơn thật hay giả
    @Column(nullable = false, unique = true, columnDefinition = "CHAR(64)")
    private String verifyCode;

    // Người nhận hàng, để trống nếu chính khách đặt hàng nhận
    @Column(length = 100)
    private String receiverName;

    @Column(length = 15)
    private String receiverPhone;

    @Column(nullable = false)
    private String addressText;

    // Lời dặn của khách khi giao, ví dụ "Gọi trước 30 phút"
    private String note;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ward_code", nullable = false)
    private Ward ward;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal lat;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal lng;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal shippingFee;

    @Column(nullable = false)
    private LocalDateTime estimatedArrivalAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    // Tài khoản khách muốn nhận tiền hoàn, để trống nếu khách chưa nhập
    @Column(length = 100)
    private String refundBank;

    @Column(length = 30)
    private String refundAccountNumber;

    @Column(length = 100)
    private String refundAccountName;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();
}
