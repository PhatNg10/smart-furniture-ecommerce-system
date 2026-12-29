-- Ghi chú của khách cho người giao và tài khoản khách muốn nhận tiền hoàn
ALTER TABLE orders
    ADD note VARCHAR(255) NULL AFTER address_text,
    ADD refund_bank VARCHAR(100) NULL,
    ADD refund_account_number VARCHAR(30) NULL,
    ADD refund_account_name VARCHAR(100) NULL;

-- Phần voucher đã trừ vào từng món. Đơn cũ không tách ra được nên để 0
ALTER TABLE order_item ADD voucher_discount DECIMAL(12,0) NOT NULL DEFAULT 0 AFTER discount_percent;
