package com.smartfurniture.repository;

import com.smartfurniture.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Đọc ghi các khoản tiền của đơn hàng. */
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Tìm khoản tiền theo nội dung chuyển khoản khi ngân hàng báo có tiền vào
    Optional<Payment> findByTransferContent(String transferContent);

    // Tìm đơn trước khi khóa, chỉ lấy id để không giữ lại dữ liệu cũ của khoản tiền
    @Query("select p.order.id from Payment p where p.transferContent = :transferContent")
    Optional<Long> findOrderIdByTransferContent(String transferContent);

    // Giao dịch này đã được ghi nhận chưa, tránh ghi hai lần khi SePay gửi lại
    boolean existsByBankTxnId(String bankTxnId);

    List<Payment> findByOrderIdOrderById(Long orderId);

    List<Payment> findByOrderIdInOrderById(Collection<Long> orderIds);
}
