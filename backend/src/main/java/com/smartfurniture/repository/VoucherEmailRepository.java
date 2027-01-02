package com.smartfurniture.repository;

import com.smartfurniture.entity.VoucherEmail;
import com.smartfurniture.entity.VoucherEmailId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Ghi lại khách nào đã nhận email báo voucher. */
public interface VoucherEmailRepository extends JpaRepository<VoucherEmail, VoucherEmailId> {
}
