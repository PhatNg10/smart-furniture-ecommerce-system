-- Đã nhắc khách ngày giao và lắp đặt lúc nào, để trống nếu chưa nhắc
ALTER TABLE install_slot ADD COLUMN reminded_at DATETIME NULL;

-- Khách đã nhận email báo voucher sắp có hiệu lực, để không gửi trùng
CREATE TABLE voucher_email (
    voucher_id INT NOT NULL,
    customer_id BIGINT NOT NULL,
    sent_at DATETIME NOT NULL,
    PRIMARY KEY (voucher_id, customer_id),
    CONSTRAINT fk_voucher_email_voucher_id FOREIGN KEY (voucher_id) REFERENCES voucher (id),
    CONSTRAINT fk_voucher_email_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
