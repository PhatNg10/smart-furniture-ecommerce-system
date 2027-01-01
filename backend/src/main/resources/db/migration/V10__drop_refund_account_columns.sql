-- Nhân viên liên hệ khách để hỏi tài khoản nhận tiền hoàn, web không lưu nữa
ALTER TABLE orders
    DROP COLUMN refund_bank,
    DROP COLUMN refund_account_number,
    DROP COLUMN refund_account_name;
