-- 30 bảng của hệ thống theo docs/erd/ERD_noi_that.drawio

-- Khách hàng
CREATE TABLE customer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NULL,
    phone VARCHAR(15) NULL,
    email_opt_in BOOLEAN NOT NULL,
    is_active BOOLEAN NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_customer_email UNIQUE (email),
    CONSTRAINT uq_customer_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Nhân viên
CREATE TABLE staff (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    address VARCHAR(255) NOT NULL,
    type ENUM('ADMIN', 'STAFF') NOT NULL,
    is_active BOOLEAN NOT NULL,
    chat_queue_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_staff_email UNIQUE (email),
    CONSTRAINT uq_staff_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Sản phẩm
CREATE TABLE product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL,
    type ENUM('SOFA', 'BED', 'DINING_TABLE', 'DESK', 'CHAIR', 'WARDROBE', 'SHELF', 'MIRROR', 'LAMP', 'DECOR') NOT NULL,
    price DECIMAL(12,0) NOT NULL,
    length_cm DECIMAL(6,1) NOT NULL,
    width_cm DECIMAL(6,1) NOT NULL,
    height_cm DECIMAL(6,1) NOT NULL,
    material VARCHAR(100) NOT NULL,
    color VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    model_url VARCHAR(255) NULL,
    stock_qty INT NOT NULL,
    requires_deposit BOOLEAN NOT NULL,
    is_active BOOLEAN NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_product_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Ảnh sản phẩm
CREATE TABLE product_image (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    url VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_product_image_product_id FOREIGN KEY (product_id) REFERENCES product (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Giảm giá sản phẩm
CREATE TABLE sale_product (
    id INT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    discount_percent TINYINT NOT NULL,
    start_at DATETIME NOT NULL,
    end_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sale_product_product_id FOREIGN KEY (product_id) REFERENCES product (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Gói căn hộ mẫu
CREATE TABLE package (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL,
    apartment_type ENUM('STUDIO', 'ONE_BEDROOM', 'TWO_BEDROOM', 'THREE_BEDROOM') NOT NULL,
    area_m2 DECIMAL(6,1) NOT NULL,
    package_price DECIMAL(12,0) NOT NULL,
    description TEXT NOT NULL,
    image_url VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_package_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Giảm giá gói
CREATE TABLE sale_package (
    id INT NOT NULL AUTO_INCREMENT,
    package_id INT NOT NULL,
    discount_percent TINYINT NOT NULL,
    start_at DATETIME NOT NULL,
    end_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sale_package_package_id FOREIGN KEY (package_id) REFERENCES package (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Phòng mẫu
CREATE TABLE package_room (
    id INT NOT NULL AUTO_INCREMENT,
    package_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    length_cm INT NOT NULL,
    width_cm INT NOT NULL,
    height_cm INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_package_room_package_id FOREIGN KEY (package_id) REFERENCES package (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Chi tiết phòng
CREATE TABLE room_item (
    room_id INT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (room_id, product_id),
    CONSTRAINT fk_room_item_room_id FOREIGN KEY (room_id) REFERENCES package_room (id),
    CONSTRAINT fk_room_item_product_id FOREIGN KEY (product_id) REFERENCES product (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Đánh giá
CREATE TABLE review (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    is_positive BOOLEAN NOT NULL,
    comment TEXT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_review_customer_id_product_id UNIQUE (customer_id, product_id),
    CONSTRAINT fk_review_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_review_product_id FOREIGN KEY (product_id) REFERENCES product (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Wishlist
CREATE TABLE wishlist (
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    added_at DATETIME NOT NULL,
    notified_at DATETIME NULL,
    PRIMARY KEY (customer_id, product_id),
    CONSTRAINT fk_wishlist_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_wishlist_product_id FOREIGN KEY (product_id) REFERENCES product (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Giỏ hàng
CREATE TABLE cart (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_cart_customer_id UNIQUE (customer_id),
    CONSTRAINT fk_cart_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Chi tiết giỏ hàng
CREATE TABLE cart_item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cart_id BIGINT NOT NULL,
    product_id BIGINT NULL,
    package_id INT NULL,
    quantity INT NOT NULL,
    added_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cart_item_cart_id FOREIGN KEY (cart_id) REFERENCES cart (id),
    CONSTRAINT fk_cart_item_product_id FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_cart_item_package_id FOREIGN KEY (package_id) REFERENCES package (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Voucher policy
CREATE TABLE voucher_policy (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    discount_percent TINYINT NOT NULL,
    min_order_value DECIMAL(12,0) NOT NULL,
    max_discount_amount DECIMAL(12,0) NULL,
    product_type ENUM('SOFA', 'BED', 'DINING_TABLE', 'DESK', 'CHAIR', 'WARDROBE', 'SHELF', 'MIRROR', 'LAMP', 'DECOR') NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Lý do hủy/hoàn trả
CREATE TABLE cancel_reason (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    type ENUM('CANCEL', 'RETURN') NOT NULL,
    is_active BOOLEAN NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Đội lắp đặt
CREATE TABLE install_team (
    id TINYINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    is_active BOOLEAN NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tỉnh/thành
CREATE TABLE province (
    code VARCHAR(10) NOT NULL,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Phường/xã
CREATE TABLE ward (
    code VARCHAR(10) NOT NULL,
    province_code VARCHAR(10) NOT NULL,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (code),
    CONSTRAINT fk_ward_province_code FOREIGN KEY (province_code) REFERENCES province (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Chiến dịch
CREATE TABLE campaign (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    channel ENUM('GOOGLE_ADS', 'PINTEREST', 'FACEBOOK', 'EMAIL') NOT NULL,
    utm_campaign VARCHAR(100) NOT NULL,
    package_id INT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    budget DECIMAL(12,0) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_campaign_utm_campaign UNIQUE (utm_campaign),
    CONSTRAINT fk_campaign_package_id FOREIGN KEY (package_id) REFERENCES package (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Voucher
CREATE TABLE voucher (
    id INT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    policy_id INT NOT NULL,
    campaign_id INT NULL,
    start_at DATETIME NOT NULL,
    end_at DATETIME NOT NULL,
    usage_limit INT NOT NULL,
    used_count INT NOT NULL,
    is_active BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_voucher_code UNIQUE (code),
    CONSTRAINT fk_voucher_policy_id FOREIGN KEY (policy_id) REFERENCES voucher_policy (id),
    CONSTRAINT fk_voucher_campaign_id FOREIGN KEY (campaign_id) REFERENCES campaign (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Đơn hàng
CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_code VARCHAR(20) NOT NULL,
    customer_id BIGINT NOT NULL,
    staff_id BIGINT NULL,
    voucher_id INT NULL,
    status ENUM('PENDING_PAYMENT', 'DEPOSITED', 'CONFIRMED', 'DELIVERING', 'COMPLETED', 'RETURNED', 'CANCELLED', 'EXPIRED') NOT NULL,
    verify_code CHAR(64) NOT NULL,
    receiver_name VARCHAR(100) NULL,
    receiver_phone VARCHAR(15) NULL,
    address_text VARCHAR(255) NOT NULL,
    ward_code VARCHAR(10) NOT NULL,
    lat DECIMAL(9,6) NOT NULL,
    lng DECIMAL(9,6) NOT NULL,
    shipping_fee DECIMAL(12,0) NOT NULL,
    estimated_arrival_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_orders_order_code UNIQUE (order_code),
    CONSTRAINT uq_orders_verify_code UNIQUE (verify_code),
    CONSTRAINT fk_orders_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_orders_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id),
    CONSTRAINT fk_orders_voucher_id FOREIGN KEY (voucher_id) REFERENCES voucher (id),
    CONSTRAINT fk_orders_ward_code FOREIGN KEY (ward_code) REFERENCES ward (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Chi tiết đơn hàng
CREATE TABLE order_item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NULL,
    package_id INT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(12,0) NOT NULL,
    discount_percent TINYINT NOT NULL,
    line_total DECIMAL(12,0) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_item_order_id FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_item_product_id FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_order_item_package_id FOREIGN KEY (package_id) REFERENCES package (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Đơn hủy/hoàn trả
CREATE TABLE order_cancellation (
    order_id BIGINT NOT NULL,
    type ENUM('CANCEL', 'RETURN') NOT NULL,
    reason_id INT NULL,
    note VARCHAR(255) NULL,
    cancelled_by ENUM('CUSTOMER', 'STAFF') NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (order_id),
    CONSTRAINT fk_order_cancellation_order_id FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_cancellation_reason_id FOREIGN KEY (reason_id) REFERENCES cancel_reason (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Thanh toán
CREATE TABLE payment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    type ENUM('DEPOSIT', 'FINAL', 'REFUND') NOT NULL,
    method ENUM('VIETQR', 'CASH', 'BANK_TRANSFER') NOT NULL,
    amount DECIMAL(12,0) NOT NULL,
    transfer_content VARCHAR(50) NULL,
    bank_txn_id VARCHAR(50) NULL,
    status ENUM('PENDING', 'PAID', 'EXPIRED', 'FAILED') NOT NULL,
    expires_at DATETIME NULL,
    paid_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_payment_transfer_content UNIQUE (transfer_content),
    CONSTRAINT uq_payment_bank_txn_id UNIQUE (bank_txn_id),
    CONSTRAINT fk_payment_order_id FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Chỗ lắp
CREATE TABLE install_slot (
    id BIGINT NOT NULL AUTO_INCREMENT,
    work_date DATE NOT NULL,
    team_id TINYINT NOT NULL,
    order_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_install_slot_order_id UNIQUE (order_id),
    CONSTRAINT uq_install_slot_work_date_team_id UNIQUE (work_date, team_id),
    CONSTRAINT fk_install_slot_team_id FOREIGN KEY (team_id) REFERENCES install_team (id),
    CONSTRAINT fk_install_slot_order_id FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Chi phí theo ngày
CREATE TABLE campaign_daily_cost (
    campaign_id INT NOT NULL,
    stat_date DATE NOT NULL,
    impressions INT NOT NULL,
    cost DECIMAL(12,0) NOT NULL,
    PRIMARY KEY (campaign_id, stat_date),
    CONSTRAINT fk_campaign_daily_cost_campaign_id FOREIGN KEY (campaign_id) REFERENCES campaign (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Event log
CREATE TABLE event_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id VARCHAR(64) NOT NULL,
    customer_id BIGINT NULL,
    event_name ENUM('PAGE_VIEW', 'PRODUCT_VIEW', 'ADD_TO_CART', 'BEGIN_CHECKOUT', 'PURCHASE') NOT NULL,
    page_url VARCHAR(255) NOT NULL,
    product_id BIGINT NULL,
    package_id INT NULL,
    order_id BIGINT NULL,
    utm_source VARCHAR(50) NULL,
    utm_campaign VARCHAR(100) NULL,
    referrer VARCHAR(255) NULL,
    device_type ENUM('MOBILE', 'TABLET', 'DESKTOP') NOT NULL,
    ip_address VARCHAR(45) NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_event_log_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_event_log_product_id FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_event_log_package_id FOREIGN KEY (package_id) REFERENCES package (id),
    CONSTRAINT fk_event_log_order_id FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Log thao tác nhạy cảm
CREATE TABLE audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NULL,
    staff_id BIGINT NULL,
    action VARCHAR(50) NOT NULL,
    target_type VARCHAR(30) NULL,
    target_id BIGINT NULL,
    detail JSON NULL,
    ip_address VARCHAR(45) NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_log_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_audit_log_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Phiên chat
CREATE TABLE chat_session (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    staff_id BIGINT NULL,
    product_id BIGINT NULL,
    package_id INT NULL,
    status ENUM('WAITING', 'ACTIVE', 'CLOSED', 'MISSED') NOT NULL,
    created_at DATETIME NOT NULL,
    accepted_at DATETIME NULL,
    closed_at DATETIME NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_chat_session_customer_id FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_chat_session_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id),
    CONSTRAINT fk_chat_session_product_id FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_chat_session_package_id FOREIGN KEY (package_id) REFERENCES package (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tin nhắn
CREATE TABLE chat_message (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    sender ENUM('CUSTOMER', 'STAFF') NOT NULL,
    content TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_chat_message_session_id FOREIGN KEY (session_id) REFERENCES chat_session (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
