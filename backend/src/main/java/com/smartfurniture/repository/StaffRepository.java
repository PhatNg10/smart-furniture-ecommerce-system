package com.smartfurniture.repository;

import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.StaffType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Đọc ghi tài khoản nhân viên và quản trị viên. */
public interface StaffRepository extends JpaRepository<Staff, Long> {

    // Tìm khi đăng nhập, nhập email hoặc tên đăng nhập đều được
    @Query("select s from Staff s where s.email = :login or s.username = :login")
    Optional<Staff> findByLogin(String login);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByType(StaffType type);

    // Những nhân viên đang trực chat, kể cả người đang tiếp khách
    List<Staff> findByChatQueueAtIsNotNull();

    boolean existsByChatQueueAtIsNotNullAndActiveTrue();

    // Hàng đợi nhận chat: nhân viên đang trực và chưa tiếp khách, ai chờ lâu nhất đứng đầu
    @Query("""
            select s from Staff s
            where s.type = STAFF and s.active = true and s.chatQueueAt is not null
              and not exists (select 1 from ChatSession c where c.staff = s and c.status = ACTIVE)
            order by s.chatQueueAt, s.id
            """)
    List<Staff> findChatQueue();
}
