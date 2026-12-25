-- Tách hoàn trả hàng khỏi hủy đơn: khách gửi yêu cầu kèm ảnh, video và nhân viên duyệt.
-- Lý do hủy và lý do hoàn trả chuyển từ bảng cancel_reason thành ENUM.

-- Đơn hủy
ALTER TABLE order_cancellation
    DROP FOREIGN KEY fk_order_cancellation_reason_id,
    DROP COLUMN reason_id,
    DROP COLUMN type,
    ADD COLUMN reason ENUM('CHANGED_MIND', 'WRONG_ORDER', 'BETTER_PRICE', 'DELIVERY_TIME', 'UNREACHABLE', 'OTHER') NULL AFTER order_id;

DROP TABLE cancel_reason;

-- Yêu cầu hoàn trả
CREATE TABLE return_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    staff_id BIGINT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL,
    reason ENUM('DAMAGED', 'DEFECTIVE', 'WRONG_ITEM', 'MISSING_PARTS', 'NOT_AS_DESCRIBED', 'OTHER') NOT NULL,
    note VARCHAR(255) NULL,
    reject_reason VARCHAR(255) NULL,
    created_at DATETIME NOT NULL,
    resolved_at DATETIME NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_return_request_order_id FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_return_request_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Ảnh, video kèm yêu cầu hoàn trả
CREATE TABLE return_media (
    id BIGINT NOT NULL AUTO_INCREMENT,
    return_request_id BIGINT NOT NULL,
    type ENUM('IMAGE', 'VIDEO') NOT NULL,
    url VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_return_media_return_request_id FOREIGN KEY (return_request_id) REFERENCES return_request (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
