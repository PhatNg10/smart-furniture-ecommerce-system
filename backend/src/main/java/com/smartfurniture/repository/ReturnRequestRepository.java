package com.smartfurniture.repository;

import com.smartfurniture.entity.ReturnRequest;
import com.smartfurniture.entity.enums.ReturnStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Đọc ghi yêu cầu hoàn trả. Ảnh và video được lưu theo yêu cầu. */
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    List<ReturnRequest> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    // Khóa yêu cầu lại để hai nhân viên không cùng duyệt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReturnRequest r where r.id = :id")
    Optional<ReturnRequest> findByIdForUpdate(Long id);

    // Kiểm tra đơn đang có yêu cầu chờ duyệt hay không
    boolean existsByOrderIdAndStatus(Long orderId, ReturnStatus status);

    // Nhân viên xem yêu cầu theo trạng thái và tìm theo đơn, từ khóa để trống thì bỏ qua
    @EntityGraph(attributePaths = "order.customer")
    @Query("""
            select r from ReturnRequest r join r.order o join o.customer c
            where r.status = :status
              and (:keyword is null
                   or o.orderCode like concat('%', :keyword, '%')
                   or c.fullName like concat('%', :keyword, '%')
                   or c.phone like concat('%', :keyword, '%')
                   or o.receiverName like concat('%', :keyword, '%')
                   or o.receiverPhone like concat('%', :keyword, '%'))
            order by r.createdAt
            """)
    Page<ReturnRequest> search(ReturnStatus status, String keyword, Pageable pageable);
}
