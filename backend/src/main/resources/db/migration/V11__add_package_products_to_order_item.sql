-- Mua gói thì đơn có một dòng của gói (có giá) và mỗi món trong gói một dòng (có cả hai mã, không có giá).
-- quantity của món đã nhân với số gói khách mua
ALTER TABLE order_item
    MODIFY unit_price DECIMAL(12,0) NULL,
    MODIFY discount_percent TINYINT NULL,
    MODIFY voucher_discount DECIMAL(12,0) NULL,
    MODIFY line_total DECIMAL(12,0) NULL;

-- Đơn đã đặt trước đây lấy theo sản phẩm đang có trong gói
INSERT INTO order_item (order_id, product_id, package_id, quantity, unit_price, discount_percent, voucher_discount, line_total)
SELECT i.order_id, r.product_id, i.package_id, SUM(r.quantity) * i.quantity, NULL, NULL, NULL, NULL
FROM order_item i
JOIN package_room p ON p.package_id = i.package_id
JOIN room_item r ON r.room_id = p.id
GROUP BY i.id, i.order_id, i.package_id, i.quantity, r.product_id;

ALTER TABLE order_item ADD CONSTRAINT ck_order_item_price CHECK (
    (product_id IS NOT NULL AND package_id IS NOT NULL
        AND unit_price IS NULL AND discount_percent IS NULL AND voucher_discount IS NULL AND line_total IS NULL)
    OR ((product_id IS NULL) <> (package_id IS NULL)
        AND unit_price IS NOT NULL AND discount_percent IS NOT NULL AND voucher_discount IS NOT NULL AND line_total IS NOT NULL)
);
