package com.smartfurniture.entity;

import java.io.Serializable;

/** Khóa chính của VoucherEmail, gồm voucher và khách hàng. */
public record VoucherEmailId(Integer voucher, Long customer) implements Serializable {
}
