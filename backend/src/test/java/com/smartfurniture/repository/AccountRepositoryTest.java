package com.smartfurniture.repository;

import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.ChatSessionStatus;
import com.smartfurniture.entity.enums.StaffType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test tài khoản khách hàng và nhân viên. */
class AccountRepositoryTest extends RepositoryTest {

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    StaffRepository staffRepository;

    @Test
    @DisplayName("Đăng nhập được bằng email hoặc tên đăng nhập")
    void loginByEmailOrUsername() {
        customer("an");
        staff("nv1", StaffType.STAFF, null);
        saveAndClear();

        assertTrue(customerRepository.findByLogin("an").isPresent());
        assertTrue(customerRepository.findByLogin("an@gmail.com").isPresent());
        assertTrue(customerRepository.findByLogin("khong-co").isEmpty());
        assertTrue(staffRepository.findByLogin("nv1@shop.vn").isPresent());
    }

    @Test
    @DisplayName("Kiểm tra trùng email và tên đăng nhập")
    void checkDuplicate() {
        customer("an");
        staff("nv1", StaffType.STAFF, null);

        assertTrue(customerRepository.existsByEmail("an@gmail.com"));
        assertFalse(customerRepository.existsByUsername("binh"));
        assertTrue(staffRepository.existsByUsername("nv1"));
        assertFalse(staffRepository.existsByEmail("nv2@shop.vn"));
    }

    @Test
    @DisplayName("Nhân viên tìm khách theo từ khóa, để trống thì ra tất cả")
    void searchCustomer() {
        customer("an");
        customer("binh");

        assertEquals(1, customerRepository.search("binh", FIRST_PAGE).getTotalElements());
        assertEquals(2, customerRepository.search(null, FIRST_PAGE).getTotalElements());
    }

    @Test
    @DisplayName("Hàng đợi chat: chờ lâu nhất đứng đầu, bỏ người đang tiếp khách, người nghỉ và admin")
    void chatQueue() {
        Staff second = staff("nv1", StaffType.STAFF, NOW.minusHours(1));
        Staff first = staff("nv2", StaffType.STAFF, NOW.minusHours(2));
        Staff busy = staff("nv3", StaffType.STAFF, NOW.minusHours(3));
        staff("nv4", StaffType.STAFF, null);
        staff("admin", StaffType.ADMIN, NOW.minusHours(4));
        chat(customer("an"), busy, null, ChatSessionStatus.ACTIVE);

        assertEquals(List.of(first, second), staffRepository.findChatQueue());
    }
}
