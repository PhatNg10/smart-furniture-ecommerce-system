package com.smartfurniture.repository;

import com.smartfurniture.entity.Customer;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Đọc ghi tài khoản khách hàng. */
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // Tìm khi đăng nhập, khách nhập email hoặc tên đăng nhập đều được
    @Query("select c from Customer c where c.email = :login or c.username = :login")
    Optional<Customer> findByLogin(String login);

    // Khóa dòng của khách lại, để hai yêu cầu cùng lúc của một khách phải chạy lần lượt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findByIdForUpdate(Long id);

    Optional<Customer> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    // Nhân viên tìm tài khoản của khách, để trống từ khóa thì lấy tất cả
    @Query("""
            select c from Customer c
            where :keyword is null
               or c.email like concat('%', :keyword, '%')
               or c.username like concat('%', :keyword, '%')
               or c.fullName like concat('%', :keyword, '%')
               or c.phone like concat('%', :keyword, '%')
            """)
    Page<Customer> search(String keyword, Pageable pageable);

    // Khách đồng ý nhận email và chưa được báo về voucher này
    @Query("""
            select c from Customer c
            where c.emailOptIn = true and c.active = true
              and not exists (select 1 from VoucherEmail e where e.customer = c and e.voucher.id = :voucherId)
            order by c.id
            """)
    List<Customer> findToNotifyVoucher(Integer voucherId);
}
