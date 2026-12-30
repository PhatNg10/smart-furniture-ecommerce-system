-- Mỗi voucher tự quyết định giảm bao nhiêu phần trăm.
-- Chính sách giữ đơn tối thiểu, số tiền giảm tối đa và loại sản phẩm được áp dụng
ALTER TABLE voucher ADD discount_percent TINYINT NULL AFTER campaign_id;

UPDATE voucher v JOIN voucher_policy p ON p.id = v.policy_id SET v.discount_percent = p.discount_percent;

ALTER TABLE voucher MODIFY discount_percent TINYINT NOT NULL;

ALTER TABLE voucher_policy DROP COLUMN discount_percent;

-- Tên chính sách mẫu không còn nhắc tới phần trăm
UPDATE voucher_policy SET name = 'Mọi đơn, giảm tối đa 1 triệu' WHERE name = 'Giảm 5% cho mọi đơn';
UPDATE voucher_policy SET name = 'Đơn từ 20 triệu, giảm tối đa 3 triệu' WHERE name = 'Giảm 10% đơn từ 20 triệu';
UPDATE voucher_policy SET name = 'Đèn, đơn từ 1 triệu' WHERE name = 'Giảm 15% đèn trang trí';
