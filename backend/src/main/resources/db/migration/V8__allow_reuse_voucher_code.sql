-- Mã voucher đã tắt hoặc hết hạn thì được tạo lại, nên mã không còn là duy nhất trong bảng.
-- VoucherService bảo đảm mỗi mã chỉ có một voucher đang bật và còn hạn
ALTER TABLE voucher
    DROP INDEX uq_voucher_code,
    ADD INDEX ix_voucher_code (code);
