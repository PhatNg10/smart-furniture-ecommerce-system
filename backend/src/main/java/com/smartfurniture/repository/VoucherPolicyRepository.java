package com.smartfurniture.repository;

import com.smartfurniture.entity.VoucherPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

/** Đọc ghi chính sách voucher. */
public interface VoucherPolicyRepository extends JpaRepository<VoucherPolicy, Integer> {
}
