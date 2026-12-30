"""Sinh dữ liệu mô phỏng cho hệ thống, ghi ra file sample_data.sql.

Chạy: python generate_sample_data.py
Chỉ dùng thư viện có sẵn của Python. Ngày tháng được tính lùi từ hôm nay, nên muốn số liệu mới thì chạy lại.
Sản phẩm, ảnh và mô hình 3D lấy từ Amazon Berkeley Objects (xem README.md); mọi dữ liệu khác là ngẫu nhiên.
"""

import csv
import json
import math
import random
import re
import unicodedata
from collections import Counter, defaultdict
from datetime import date, datetime, time, timedelta
from pathlib import Path

from chat_samples import chat_messages

FOLDER = Path(__file__).parent
NOW = datetime.now().replace(microsecond=0)
TODAY = NOW.date()
DAYS = 150
ORDER_COUNT = 380
CUSTOMER_COUNT = 160
OTHER_VISITS = 2600
# Mật khẩu của mọi tài khoản mẫu là matkhau123
PASSWORD_HASH = "$2a$10$nwo6RGTXI6x8p/O/6kmzAODARaYEcgD8sFQIXdDj9hdaejpqly/82"
STORE = (10.850600, 106.771900)

# Cùng một số khởi đầu thì lần nào cũng sinh ra dữ liệu giống nhau
rng = random.Random(2026)

# Mã phường, tọa độ gần trung tâm phường, mức độ hay gặp
WARDS = [
    ("26824", 10.8490, 106.7720, 9), ("26800", 10.8700, 106.7780, 6), ("26809", 10.8330, 106.7270, 6),
    ("26842", 10.8420, 106.7900, 7), ("26848", 10.8230, 106.7710, 6), ("26743", 10.7720, 106.6980, 5),
    ("26740", 10.7800, 106.7010, 4), ("26737", 10.7900, 106.6900, 4), ("26929", 10.8030, 106.7070, 7),
    ("26884", 10.8330, 106.6700, 7), ("27004", 10.7980, 106.6530, 5), ("27073", 10.7990, 106.6800, 5),
    ("27094", 10.7870, 106.7500, 8), ("27097", 10.7860, 106.7700, 6), ("27112", 10.7690, 106.7850, 4),
    ("27343", 10.7530, 106.6600, 3), ("27442", 10.7650, 106.6040, 4), ("27475", 10.7430, 106.7010, 6),
    ("25942", 10.9060, 106.7690, 5), ("25747", 10.9800, 106.6520, 4), ("26506", 10.3460, 107.0840, 2),
    ("26041", 10.9500, 106.8220, 4), ("26068", 10.9280, 106.8100, 3), ("27694", 10.5350, 106.4110, 2),
    ("28261", 10.3600, 106.3600, 1),
]
STREETS = ["Lê Lợi", "Nguyễn Huệ", "Trần Hưng Đạo", "Võ Văn Ngân", "Hai Bà Trưng", "Lý Thường Kiệt", "Phan Đình Phùng",
           "Nguyễn Trãi", "Hoàng Diệu", "Kha Vạn Cân", "Điện Biên Phủ", "Lê Văn Việt", "Nguyễn Văn Cừ", "Đỗ Xuân Hợp"]
LAST_NAMES = ["Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ", "Võ", "Đặng", "Bùi", "Đỗ", "Hồ", "Ngô"]
MIDDLE_NAMES = ["Văn", "Thị", "Minh", "Ngọc", "Thanh", "Quốc", "Gia", "Hoài", "Đức", "Thu", "Anh", "Bảo"]
FIRST_NAMES = ["An", "Bình", "Châu", "Dũng", "Giang", "Hà", "Hải", "Hạnh", "Hiếu", "Hoa", "Huy", "Khánh", "Lan", "Linh",
               "Long", "Mai", "Nam", "Nga", "Nhung", "Phong", "Phúc", "Quân", "Quỳnh", "Sơn", "Tâm", "Thảo", "Trang", "Tú", "Vy", "Yến"]

TYPE_NAMES = {
    "SOFA": "phòng khách", "BED": "phòng ngủ", "DINING_TABLE": "phòng ăn", "DESK": "góc làm việc",
    "CHAIR": "phòng khách, phòng ăn hoặc góc làm việc", "WARDROBE": "phòng ngủ", "SHELF": "phòng khách hoặc phòng làm việc",
    "MIRROR": "phòng ngủ hoặc lối vào", "LAMP": "góc đọc sách hoặc đầu giường", "DECOR": "mọi căn phòng",
}
# Loại nào bán chạy hơn thì số lớn hơn
TYPE_WEIGHTS = {"SOFA": 10, "BED": 8, "DINING_TABLE": 7, "DESK": 9, "CHAIR": 13, "WARDROBE": 7, "SHELF": 9,
                "MIRROR": 7, "LAMP": 13, "DECOR": 14}

# Tên gói, loại căn hộ, diện tích, giảm so với mua lẻ, sản phẩm lấy ảnh bìa,
# các phòng: tên, dài, rộng, cao (cm) và sản phẩm kèm số lượng
PACKAGES = [
    ("Gói Studio Tối Giản", "STUDIO", 28, 8, "Sofa đôi Goodwin", [
        ("Phòng ngủ kết hợp phòng khách", 600, 380, 270, [
            ("Giường Constance nâng nệm có hộc chứa đồ", 1), ("Sofa đôi Goodwin", 1), ("Bàn vi tính Retro chân vàng", 1),
            ("Ghế xoay bọc vải Modern", 1), ("Tủ quần áo Hulio 2 cánh", 1), ("Đèn sàn Slim", 1)])]),
    ("Gói Studio Ấm Cúng", "STUDIO", 32, 8, "Giường đơn gỗ thông Arden", [
        ("Phòng ngủ kết hợp phòng khách", 650, 400, 270, [
            ("Giường đơn gỗ thông Arden", 1), ("Ghế bành nhung Eva", 1), ("Bàn ăn tròn nhỏ Loft", 1),
            ("Ghế ăn lưng cong Alfred", 2), ("Tủ quần áo gỗ thông Corona 1 cánh", 1), ("Thảm lông Morocco", 1)])]),
    ("Gói Một Phòng Ngủ Hiện Đại", "ONE_BEDROOM", 48, 10, "Sofa băng Canton 3 chỗ", [
        ("Phòng khách", 480, 380, 280, [
            ("Sofa băng Canton 3 chỗ", 1), ("Kệ trưng bày Davenport", 1), ("Đèn sàn ba chân Tripod", 1), ("Thảm len Vero", 1)]),
        ("Phòng ngủ", 400, 360, 280, [
            ("Giường bọc vải Dorffel", 1), ("Tủ quần áo Inari 2 cánh 2 ngăn kéo", 1), ("Đèn bàn gốm Geometric", 2)])]),
    ("Gói Một Phòng Ngủ Gỗ Mộc", "ONE_BEDROOM", 52, 10, "Giường gỗ mộc Fisher", [
        ("Phòng khách", 500, 380, 280, [
            ("Sofa Isabelle chân gỗ thuôn", 1), ("Kệ sách 5 tầng Oak", 1), ("Bàn ăn tròn gỗ xoài Gunmetal", 1), ("Ghế ăn Wishbone", 4)]),
        ("Phòng ngủ", 420, 380, 280, [
            ("Giường gỗ mộc Fisher", 1), ("Tủ quần áo gỗ thông Corona 3 cánh", 1), ("Gương tròn viền gỗ mộc", 1)])]),
    ("Gói Hai Phòng Ngủ Gia Đình", "TWO_BEDROOM", 70, 12, "Sofa góc Dalton có ghế dài", [
        ("Phòng khách", 550, 420, 280, [
            ("Sofa góc Dalton có ghế dài", 1), ("Bàn ăn Hayes chân thép 6 chỗ", 1), ("Ghế ăn lưng cong Alfred", 6), ("Thảm len Vero", 1)]),
        ("Phòng ngủ chính", 450, 380, 280, [
            ("Giường gỗ Bateman đầu giường cao", 1), ("Tủ quần áo Morava 4 cánh có gương", 1), ("Đèn bàn quả cầu thủy tinh", 2)]),
        ("Phòng ngủ nhỏ", 360, 320, 280, [
            ("Giường đơn gỗ thông Arden", 1), ("Bàn viết gỗ thông Pine", 1), ("Ghế xoay bọc vải Modern", 1)])]),
    ("Gói Ba Phòng Ngủ Cao Cấp", "THREE_BEDROOM", 98, 15, "Sofa da Bradbury Chesterfield", [
        ("Phòng khách", 650, 450, 290, [
            ("Sofa da Bradbury Chesterfield", 1), ("Ghế bành chần nút Hawthorne", 2), ("Bàn ăn gỗ linh sam Forest", 1),
            ("Ghế ăn Wishbone", 6), ("Đèn sàn Olive có kệ gỗ", 1)]),
        ("Phòng ngủ chính", 500, 420, 290, [
            ("Giường gỗ keo Rylee", 1), ("Tủ quần áo Cinca 5 cánh có gương", 1), ("Tủ ngăn kéo Ventura", 1)]),
        ("Phòng ngủ hai", 400, 360, 290, [
            ("Giường khung kim loại Nova", 1), ("Tủ quần áo cửa lùa Kolva", 1)]),
        ("Phòng làm việc", 360, 320, 290, [
            ("Bàn làm việc Anne", 1), ("Ghế văn phòng lưng cao Executive", 1), ("Kệ sách cao Bryson 3 ngăn kéo", 1)])]),
]

# Tên, kênh, mã, số thứ tự gói, bắt đầu và kết thúc (số ngày trước hôm nay), ngân sách, mức độ hiệu quả
CAMPAIGNS = [
    ("Gói Studio cho người ở một mình", "GOOGLE_ADS", "goi-studio-toi-gian", 1, 140, 95, 18_000_000, 9),
    ("Góc nhà đẹp trên Pinterest", "PINTEREST", "goc-nha-dep", None, 125, 60, 12_000_000, 6),
    ("Khai trương ưu đãi đầu năm học", "FACEBOOK", "uu-dai-nam-hoc", None, 115, 80, 15_000_000, 8),
    ("Căn hộ một phòng ngủ hiện đại", "GOOGLE_ADS", "goi-1pn-hien-dai", 3, 75, 20, 25_000_000, 11),
    ("Email khách cũ tháng cuối năm", "EMAIL", "email-cuoi-nam", None, 45, 5, 3_000_000, 5),
    ("Sửa nhà đón Tết", "FACEBOOK", "don-tet", 5, 30, -15, 30_000_000, 12),
]

POSITIVE_COMMENTS = ["Chắc chắn, đúng mô tả.", "Màu đẹp hơn trong ảnh.", "Đội lắp đến đúng giờ, làm gọn gàng.", "Vừa khít góc phòng.",
                     "Dùng một tháng vẫn tốt.", "Giá hợp lý so với chất lượng.", None, None]
NEGATIVE_COMMENTS = ["Màu hơi khác ảnh.", "Có vết xước nhỏ ở chân.", "Giao trễ hơn giờ hẹn.", "Hơi nhỏ so với tưởng tượng.", None]


def sql_value(value):
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return "TRUE" if value else "FALSE"
    if isinstance(value, (int, float)):
        return str(value)
    if isinstance(value, dict):
        value = json.dumps(value, ensure_ascii=False)
    return "'" + str(value).replace("\\", "\\\\").replace("'", "''") + "'"


PACKAGE_PRODUCTS_SQL = """
-- Ghi từng món trong gói cho các đơn mua gói
INSERT INTO order_item (order_id, product_id, package_id, quantity, unit_price, discount_percent, voucher_discount, line_total)
SELECT i.order_id, r.product_id, i.package_id, SUM(r.quantity) * i.quantity, NULL, NULL, NULL, NULL
FROM order_item i
JOIN package_room p ON p.package_id = i.package_id
JOIN room_item r ON r.room_id = p.id
GROUP BY i.id, i.order_id, i.package_id, i.quantity, r.product_id;
"""


class Tables:
    """Giữ các dòng của từng bảng rồi ghi thành lệnh INSERT."""

    def __init__(self):
        self.rows = defaultdict(list)

    def add(self, table, **row):
        self.rows[table].append(row)
        return row

    def write(self, path, order):
        with open(path, "w", encoding="utf-8", newline="\n") as file:
            file.write("-- File do generate_sample_data.py sinh ra ngày " + TODAY.strftime("%d/%m/%Y") + ", không sửa tay.\n")
            file.write("SET NAMES utf8mb4;\nSTART TRANSACTION;\n")
            for table in order:
                rows = self.rows[table]
                for start in range(0, len(rows), 500):
                    part = rows[start:start + 500]
                    columns = list(part[0])
                    file.write(f"\nINSERT INTO {table} ({', '.join(columns)}) VALUES\n")
                    file.write(",\n".join("(" + ", ".join(sql_value(row[c]) for c in columns) + ")" for row in part))
                    if table == "install_slot":
                        # Lịch của những ngày tới có thể đã được hệ thống tạo sẵn
                        file.write("\nON DUPLICATE KEY UPDATE order_id = VALUES(order_id)")
                    file.write(";\n")
                if table == "order_item":
                    file.write(PACKAGE_PRODUCTS_SQL)
            file.write("\nCOMMIT;\n")


tables = Tables()


def slugify(text):
    text = unicodedata.normalize("NFD", text).replace("đ", "d").replace("Đ", "D")
    text = "".join(char for char in text if not unicodedata.combining(char)).lower()
    return re.sub(r"[^a-z0-9]+", "-", text).strip("-")


def round_half_up(value):
    return math.floor(value + 0.5)


def pick(items, weights):
    return rng.choices(items, weights)[0]


def random_time(day, first_hour=8, last_hour=22):
    moment = datetime.combine(day, time(rng.randint(first_hour, last_hour), rng.randint(0, 59), rng.randint(0, 59)))
    return min(moment, NOW - timedelta(minutes=rng.randint(20, 90)))


def distance_km(lat, lng):
    a = math.sin(math.radians(lat - STORE[0]) / 2) ** 2 + math.cos(math.radians(lat)) * math.cos(
        math.radians(STORE[0])) * math.sin(math.radians(lng - STORE[1]) / 2) ** 2
    return 2 * 6371 * math.asin(math.sqrt(a)) * 1.3


def shipping_fee(km):
    km = math.ceil(km)
    return 180_000 + max(0, min(km, 10) - 4) * 14_000 + max(0, km - 10) * 11_000


def create_products():
    products = []
    with open(FOLDER / "products.csv", encoding="utf-8") as file:
        for number, row in enumerate(csv.DictReader(file, delimiter="|"), start=1):
            code = row["abo_id"].lower()
            created = datetime.combine(TODAY - timedelta(days=DAYS + 10), time(9, 0))
            product = tables.add(
                "product", id=number, name=row["name"], slug=slugify(row["name"]), type=row["type"], price=int(row["price"]),
                length_cm=float(row["length_cm"]), width_cm=float(row["width_cm"]), height_cm=float(row["height_cm"]),
                material=row["material"], color=row["color"],
                description=f"{row['name']} phù hợp với {TYPE_NAMES[row['type']]}. Chất liệu: {row['material'].lower()}, "
                            f"màu {row['color'].lower()}. Giá đã gồm công lắp đặt.",
                model_url=f"/uploads/models/{code}.glb", stock_qty=rng.randint(15, 60),
                requires_deposit=row["requires_deposit"] == "1", is_active=True, created_at=created)
            products.append(product)
            for image in range(int(row["image_count"])):
                tables.add("product_image", product_id=number, url=f"/uploads/products/{code}-{image + 1}.jpg", sort_order=image)
    return products


def create_packages(products):
    by_name = {product["name"]: product for product in products}
    images = {row["product_id"]: row["url"] for row in reversed(tables.rows["product_image"])}
    packages, room_id = [], 0
    for number, (name, kind, area, discount, cover, rooms) in enumerate(PACKAGES, start=1):
        total = 0
        for room_name, length, width, height, items in rooms:
            room_id += 1
            tables.add("package_room", id=room_id, package_id=number, name=room_name,
                       length_cm=length, width_cm=width, height_cm=height)
            for item_name, quantity in items:
                product = by_name[item_name]
                tables.add("room_item", room_id=room_id, product_id=product["id"], quantity=quantity)
                total += product["price"] * quantity
        price = round(total * (100 - discount) / 100, -5)
        packages.append(tables.add(
            "package", id=number, name=name, slug=slugify(name), apartment_type=kind, area_m2=area, package_price=int(price),
            description=f"Trọn bộ nội thất cho căn hộ khoảng {area} m2, gồm {sum(len(room[4]) for room in rooms)} loại sản phẩm, "
                        f"rẻ hơn khoảng {discount}% so với mua lẻ.",
            image_url=images[by_name[cover]["id"]], is_active=True))
    return packages


def create_people():
    staff = []
    for number, name in enumerate(["Lê Thu Hà", "Trần Quốc Huy", "Phạm Ngọc Linh"], start=101):
        username = f"nhanvien{number - 100}"
        staff.append(tables.add(
            "staff", id=number, email=f"{username}@example.com", username=username, password_hash=PASSWORD_HASH, full_name=name,
            phone=f"09{rng.randint(10_000_000, 99_999_999)}", address="1 Võ Văn Ngân, phường Thủ Đức", type="STAFF",
            is_active=True, chat_queue_at=None, created_at=datetime.combine(TODAY - timedelta(days=DAYS + 5), time(9, 0))))
    customers = []
    for number in range(1, CUSTOMER_COUNT + 1):
        name = " ".join([rng.choice(LAST_NAMES), rng.choice(MIDDLE_NAMES), rng.choice(FIRST_NAMES)])
        username = f"khach{number}"
        ward, lat, lng, _ = pick(WARDS, [item[3] for item in WARDS])
        # Khoảng một phần ba khách có sẵn từ đầu, còn lại đăng ký dần
        joined = TODAY - timedelta(days=DAYS if number < CUSTOMER_COUNT // 3 else rng.randint(3, DAYS))
        customer = tables.add(
            "customer", id=number, email=f"{username}@example.com", username=username, password_hash=PASSWORD_HASH,
            full_name=name, phone=f"09{rng.randint(10_000_000, 99_999_999)}", email_opt_in=rng.random() < 0.6,
            is_active=True, created_at=random_time(joined, 8, 9))
        customers.append({**customer, "ward": ward, "lat": round(lat + rng.uniform(-0.008, 0.008), 6),
                          "lng": round(lng + rng.uniform(-0.008, 0.008), 6),
                          "address": f"{rng.randint(1, 300)} {rng.choice(STREETS)}",
                          "device": pick(["MOBILE", "DESKTOP", "TABLET"], [62, 33, 5]),
                          "ip": f"14.{rng.randint(160, 191)}.{rng.randint(0, 255)}.{rng.randint(1, 254)}"})
    return staff, customers


def create_promotions(products):
    """Đợt giảm giá đã qua, đang chạy và sắp tới; voucher cho nhiều nhu cầu."""
    sales = defaultdict(list)
    for first_day, last_day, percent, kinds in [(120, 110, 15, ("LAMP", "DECOR")), (70, 60, 20, ("SOFA", "CHAIR")),
                                                (25, 18, 10, ("BED", "WARDROBE")), (3, -7, 20, ("SOFA", "LAMP", "MIRROR")),
                                                (-10, -20, 25, ("DESK", "SHELF"))]:
        start = datetime.combine(TODAY - timedelta(days=first_day), time(0, 0))
        end = datetime.combine(TODAY - timedelta(days=last_day), time(0, 0))
        for product in products:
            if product["type"] in kinds and rng.random() < 0.5:
                tables.add("sale_product", product_id=product["id"], discount_percent=percent, start_at=start, end_at=end)
                sales[product["id"]].append((start, end, percent))
    package_start = datetime.combine(TODAY - timedelta(days=5), time(0, 0))
    package_end = datetime.combine(TODAY + timedelta(days=10), time(0, 0))
    tables.add("sale_package", package_id=3, discount_percent=5, start_at=package_start, end_at=package_end)

    policies = [("Mọi đơn, giảm tối đa 1 triệu", 0, 1_000_000, None), ("Đơn từ 20 triệu, giảm tối đa 3 triệu", 20_000_000, 3_000_000, None),
                ("Đèn, đơn từ 1 triệu", 1_000_000, None, "LAMP")]
    for number, (name, minimum, maximum, kind) in enumerate(policies, start=1):
        tables.add("voucher_policy", id=number, name=name, min_order_value=minimum,
                   max_discount_amount=maximum, product_type=kind)
    vouchers = []
    for number, (code, policy, campaign, percent, first_day, last_day) in enumerate(
            [("CHAOBAN", 1, None, 5, DAYS, -60), ("NAMHOC10", 2, 3, 10, 115, 80), ("DONTET10", 2, 6, 10, 30, -15),
             ("DEN15", 3, None, 15, 60, -30)],
            start=1):
        vouchers.append(tables.add(
            "voucher", id=number, code=code, policy_id=policy, campaign_id=campaign, discount_percent=percent,
            start_at=datetime.combine(TODAY - timedelta(days=first_day), time(0, 0)),
            end_at=datetime.combine(TODAY - timedelta(days=last_day), time(0, 0)),
            usage_limit=200, used_count=0, is_active=True))
    return sales, vouchers, policies


def create_campaigns():
    campaigns = []
    for number, (name, channel, code, package, first_day, last_day, budget, power) in enumerate(CAMPAIGNS, start=1):
        start, end = TODAY - timedelta(days=first_day), TODAY - timedelta(days=last_day)
        campaign = tables.add("campaign", id=number, name=name, channel=channel, utm_campaign=code, package_id=package,
                              start_date=start, end_date=end, budget=budget)
        campaigns.append({**campaign, "power": power})
        length = (end - start).days + 1
        day = start
        while day <= min(end, TODAY):
            cost = budget / length * rng.uniform(0.7, 1.2)
            tables.add("campaign_daily_cost", campaign_id=number, stat_date=day,
                       impressions=int(cost / rng.uniform(35, 60)), cost=round_half_up(cost))
            day += timedelta(days=1)
    return campaigns


def pick_campaign(campaigns, day):
    """Chiến dịch dẫn khách đến trong ngày, None là khách tự vào website."""
    running = [campaign for campaign in campaigns if campaign["start_date"] <= day <= campaign["end_date"]]
    return pick(running + [None], [campaign["power"] for campaign in running] + [14])


def add_event(session, moment, name, page, customer, campaign, device, ip, product=None, package=None, order=None):
    referrers = {"GOOGLE_ADS": "https://www.google.com/", "PINTEREST": "https://www.pinterest.com/",
                 "FACEBOOK": "https://www.facebook.com/", "EMAIL": None}
    tables.add("event_log", session_id=session, customer_id=customer, event_name=name, page_url=page, product_id=product,
               package_id=package, order_id=order, utm_source=campaign["channel"].lower() if campaign else None,
               utm_campaign=campaign["utm_campaign"] if campaign else None,
               referrer=referrers[campaign["channel"]] if campaign else rng.choice([None, "https://www.google.com/"]),
               device_type=device, ip_address=ip, created_at=min(moment, NOW))


def new_session():
    return f"{rng.getrandbits(128):032x}"


def calculate_lines(chosen, sales, voucher, policy, moment):
    """Tính tiền từng món theo đúng cách backend tính."""
    lines = []
    for product, package, quantity in chosen:
        price = product["price"] if product else package["package_price"]
        sale = next((percent for start, end, percent in sales[product["id"]] if start <= moment < end), 0) if product else 0
        lines.append({"product": product, "package": package, "quantity": quantity, "price": price, "percent": sale,
                      "voucher": 0, "total": round_half_up(price * (100 - sale) / 100) * quantity})
    if voucher is None:
        return lines, False
    _, minimum, maximum, kind = policy
    percent = voucher["discount_percent"]
    in_scope = [line for line in lines if kind is None or (line["product"] and line["product"]["type"] == kind)]
    if sum(line["total"] for line in lines) < minimum or not in_scope:
        return lines, False
    reduced = {id(line): line["total"] - round_half_up(line["price"] * (100 - line["percent"] - percent) / 100) * line["quantity"]
               for line in in_scope}
    total_reduced = sum(reduced.values())
    left = maximum
    for line in in_scope:
        amount = reduced[id(line)]
        if maximum is not None and total_reduced > maximum:
            amount = left if line is in_scope[-1] else amount * maximum // total_reduced
            left -= amount
        line["total"] -= amount
        line["voucher"] = amount
    return lines, True


def create_orders(products, packages, staff, customers, sales, vouchers, policies, campaigns):
    weights = [TYPE_WEIGHTS[product["type"]] * rng.uniform(0.4, 1.6) for product in products]
    slots = {}
    used_vouchers, voucher_counts = set(), Counter()
    codes, completed = set(), []
    # Càng gần hôm nay càng nhiều đơn, cuối tuần nhiều hơn ngày thường
    days = [TODAY - timedelta(days=ago) for ago in range(DAYS, -1, -1)]
    day_weights = [(1 + index / DAYS) * (1.5 if day.weekday() >= 5 else 1) for index, day in enumerate(days)]
    moments = sorted(random_time(day) for day in rng.choices(days, day_weights, k=ORDER_COUNT))

    # Một khách đặt rồi hủy liên tục, để trang giám sát có cảnh báo hủy bất thường
    recent = [number for number, moment in enumerate(moments, start=1) if 2 <= (NOW - moment).days <= 20]
    abnormal = set(rng.sample(recent, 4))

    for number, moment in enumerate(moments, start=1):
        is_abnormal = number in abnormal
        customer = customers[4] if is_abnormal else rng.choice([item for item in customers if item["created_at"] <= moment])
        at_store = not is_abnormal and rng.random() < 0.12
        campaign = None if at_store else pick_campaign(campaigns, moment.date())
        package_buyer = rng.random() < (0.5 if campaign and campaign["package_id"] else 0.14)
        if package_buyer:
            wanted = campaign["package_id"] if campaign and campaign["package_id"] else None
            package = packages[wanted - 1] if wanted and rng.random() < 0.7 else pick(packages, [6, 5, 7, 5, 4, 4])
            chosen = [(None, package, 1)]
        else:
            chosen = []
            for product in {item["id"]: item for item in rng.choices(products, weights, k=pick([1, 2, 3, 4], [40, 32, 18, 10]))}.values():
                small = product["type"] in ("CHAIR", "LAMP", "DECOR")
                chosen.append((product, None, rng.choice([1, 1, 2, 4]) if small else 1))

        voucher = None
        if rng.random() < 0.3:
            usable = [item for item in vouchers if item["start_at"] <= moment < item["end_at"]
                      and (customer["id"], item["id"]) not in used_vouchers]
            voucher = rng.choice(usable) if usable else None
        lines, applied = calculate_lines(chosen, sales, voucher, policies[voucher["policy_id"] - 1] if voucher else None, moment)
        voucher = voucher if applied else None

        status = "CANCELLED" if is_abnormal else choose_status(moment)
        install_day, team = choose_slot(slots, moment, status)
        km = distance_km(customer["lat"], customer["lng"])
        arrival = datetime.combine(install_day, time(7, 0)) + timedelta(minutes=math.ceil(km / 30 * 60) + 120)
        if status == "COMPLETED" and arrival + timedelta(hours=2) > NOW:
            status = "DELIVERING"
        completed_at = arrival + timedelta(minutes=rng.randint(60, 200)) if status in ("COMPLETED", "RETURNED") else None
        if completed_at and completed_at > NOW:
            completed_at = NOW - timedelta(minutes=5)

        code = "NT" + moment.strftime("%y%m%d") + "".join(rng.choices("23456789ABCDEFGHJKLMNPQRSTUVWXYZ", k=5))
        assert code not in codes
        codes.add(code)
        gift = rng.random() < 0.1
        fee = shipping_fee(km)
        tables.add("orders", id=number, order_code=code, customer_id=customer["id"], staff_id=rng.choice(staff)["id"] if at_store else None,
                   voucher_id=voucher["id"] if voucher else None, status=status, verify_code=f"{rng.getrandbits(256):064x}",
                   receiver_name=" ".join([rng.choice(LAST_NAMES), rng.choice(FIRST_NAMES)]) if gift else None,
                   receiver_phone=f"09{rng.randint(10_000_000, 99_999_999)}" if gift else None,
                   address_text=customer["address"], ward_code=customer["ward"], lat=customer["lat"], lng=customer["lng"],
                   shipping_fee=fee, estimated_arrival_at=arrival, created_at=moment, completed_at=completed_at)
        for line in lines:
            tables.add("order_item", order_id=number, product_id=line["product"]["id"] if line["product"] else None,
                       package_id=line["package"]["id"] if line["package"] else None, quantity=line["quantity"],
                       unit_price=line["price"], discount_percent=line["percent"], voucher_discount=line["voucher"], line_total=line["total"])
        if status not in ("CANCELLED", "EXPIRED"):
            slots[(install_day, team)] = number
            if voucher:
                used_vouchers.add((customer["id"], voucher["id"]))
                voucher_counts[voucher["id"]] += 1

        items_total = sum(line["total"] for line in lines)
        paid_at = create_payments(number, code, status, lines, items_total, fee, moment, completed_at)
        if status == "CANCELLED":
            tables.add("order_cancellation", order_id=number,
                       reason=rng.choice(["CHANGED_MIND", "WRONG_ORDER", "BETTER_PRICE", "DELIVERY_TIME", None]), note=None,
                       cancelled_by="CUSTOMER" if is_abnormal else pick(["CUSTOMER", "STAFF"], [80, 20]), created_at=min(moment + timedelta(hours=rng.randint(1, 20)), NOW))
        if status == "RETURNED":
            tables.add("return_request", order_id=number, staff_id=rng.choice(staff)["id"], status="APPROVED",
                       reason=rng.choice(["DAMAGED", "DEFECTIVE", "NOT_AS_DESCRIBED"]), note=None, reject_reason=None,
                       created_at=completed_at + timedelta(days=2), resolved_at=completed_at + timedelta(days=4))
        if status == "COMPLETED":
            completed.append((customer, lines, completed_at))
        if not at_store:
            create_order_events(number, moment, paid_at, customer, lines, campaign)

    for voucher in vouchers:
        voucher["used_count"] = voucher_counts[voucher["id"]]
    for (day, team), order in sorted(slots.items()):
        tables.add("install_slot", work_date=day, team_id=team, order_id=order)
    return completed


def choose_status(moment):
    age = (NOW - moment).total_seconds() / 86400
    if age > 9:
        return pick(["COMPLETED", "CANCELLED", "EXPIRED", "RETURNED"], [83, 8, 7, 2])
    if age > 4:
        return pick(["COMPLETED", "DELIVERING", "CONFIRMED", "CANCELLED", "EXPIRED"], [60, 12, 10, 9, 9])
    return pick(["CONFIRMED", "DEPOSITED", "CANCELLED", "EXPIRED"], [40, 40, 10, 10])


def choose_slot(slots, moment, status):
    """Tìm ngày còn đội trống, không tính thứ hai. Đơn đang xử lý thì ngày lắp chưa qua."""
    day = moment.date() + timedelta(days=rng.randint(1, 6))
    if status in ("DEPOSITED", "CONFIRMED"):
        day = max(day, TODAY + timedelta(days=1))
    step = timedelta(days=1)
    if status == "DELIVERING":
        # Đơn đang giao thì ngày lắp là hôm nay hoặc ngày làm việc gần nhất trước đó
        day, step = TODAY, timedelta(days=-1)
    while True:
        free = [team for team in range(1, 6) if (day, team) not in slots]
        if day.weekday() != 0 and free:
            return day, free[0]
        day += step


def create_payments(order, code, status, lines, items_total, fee, moment, completed_at):
    """Tạo các khoản tiền của đơn, trả về lúc đơn được xác nhận (None nếu chưa từng được trả trước)."""
    total = items_total + fee
    deposit = round_half_up(sum(line["total"] for line in lines if line["package"] or line["product"]["requires_deposit"]) / 10)
    by_qr = rng.random() < 0.45 or (status == "EXPIRED" and deposit == 0)
    paid_at = min(moment + timedelta(minutes=rng.randint(1, 10)), NOW)
    prepaid = "EXPIRED" if status == "EXPIRED" else "PAID"
    prepaid_time = None if status == "EXPIRED" else paid_at

    def add(kind, method, amount, payment_status, at, is_prepayment=False):
        tables.add("payment", order_id=order, type=kind, method=method, amount=amount,
                   transfer_content=code if is_prepayment else None,
                   bank_txn_id=str(900_000 + order) if is_prepayment and payment_status == "PAID" else None, status=payment_status,
                   expires_at=moment + timedelta(minutes=15) if is_prepayment else None, paid_at=at, created_at=moment)

    if by_qr:
        add("FINAL", "VIETQR", total, prepaid, prepaid_time, True)
        received = total
    else:
        if deposit:
            add("DEPOSIT", "VIETQR", deposit, prepaid, prepaid_time, True)
        final_status = {"COMPLETED": "PAID", "RETURNED": "PAID", "CANCELLED": "FAILED", "EXPIRED": "EXPIRED"}.get(status, "PENDING")
        add("FINAL", pick(["CASH", "BANK_TRANSFER"], [55, 45]) if completed_at else "CASH", total - deposit, final_status, completed_at)
        received = deposit
    # Đơn hủy chưa quá hai ngày thì để chưa hoàn tiền, cho nhân viên có việc xử lý khi demo
    if status == "CANCELLED" and received and paid_at + timedelta(days=2) < NOW:
        add("REFUND", "BANK_TRANSFER", received, "PAID", paid_at + timedelta(days=1))
    if status == "RETURNED":
        add("REFUND", "BANK_TRANSFER", items_total, "PAID", completed_at + timedelta(days=5))
    return None if status == "EXPIRED" else paid_at


def create_order_events(order, moment, paid_at, customer, lines, campaign):
    session, start = new_session(), moment - timedelta(minutes=rng.randint(10, 40))
    common = (customer["id"], campaign, customer["device"], customer["ip"])
    add_event(session, start, "PAGE_VIEW", "/", *common)
    for line in lines:
        product, package = line["product"], line["package"]
        page = f"/products/{product['slug']}" if product else f"/packages/{package['slug']}"
        ids = {"product": product["id"] if product else None, "package": package["id"] if package else None}
        start += timedelta(minutes=1)
        add_event(session, start, "PRODUCT_VIEW" if product else "PAGE_VIEW", page, *common, **ids)
        add_event(session, start + timedelta(seconds=30), "ADD_TO_CART", page, *common, **ids)
    add_event(session, moment - timedelta(minutes=3), "BEGIN_CHECKOUT", "/checkout", *common)
    if paid_at:
        add_event(session, paid_at, "PURCHASE", "/checkout", *common, order=order)


def create_other_visits(products, customers, campaigns):
    """Các lượt xem website không mua hàng."""
    for _ in range(OTHER_VISITS):
        day = TODAY - timedelta(days=int(DAYS * (1 - math.sqrt(rng.random()))))
        moment = random_time(day, 7, 23)
        campaign = pick_campaign(campaigns, day)
        customer = rng.choice(customers) if rng.random() < 0.15 else None
        if customer and customer["created_at"] > moment:
            customer = None
        common = (customer["id"] if customer else None, campaign, pick(["MOBILE", "DESKTOP", "TABLET"], [68, 27, 5]),
                  f"27.{rng.randint(64, 79)}.{rng.randint(0, 255)}.{rng.randint(1, 254)}")
        session = new_session()
        add_event(session, moment, "PAGE_VIEW", "/", *common)
        for step in range(pick([0, 1, 2, 3], [35, 35, 20, 10])):
            product = rng.choice(products)
            add_event(session, moment + timedelta(minutes=step + 1), "PRODUCT_VIEW", f"/products/{product['slug']}", *common,
                      product=product["id"])
            if rng.random() < 0.18:
                add_event(session, moment + timedelta(minutes=step + 1, seconds=30), "ADD_TO_CART", f"/products/{product['slug']}",
                          *common, product=product["id"])
                if rng.random() < 0.3:
                    add_event(session, moment + timedelta(minutes=step + 5), "BEGIN_CHECKOUT", "/checkout", *common)


def create_reviews(completed):
    reviewed = set()
    quality = defaultdict(lambda: rng.uniform(0.55, 0.97))
    for customer, lines, completed_at in completed:
        for line in lines:
            product = line["product"]
            if not product or (customer["id"], product["id"]) in reviewed or rng.random() > 0.55:
                continue
            reviewed.add((customer["id"], product["id"]))
            positive = rng.random() < quality[product["id"]]
            tables.add("review", customer_id=customer["id"], product_id=product["id"], is_positive=positive,
                       comment=rng.choice(POSITIVE_COMMENTS if positive else NEGATIVE_COMMENTS),
                       created_at=min(completed_at + timedelta(days=rng.randint(1, 7)), NOW))


def create_chats(products, packages, staff, customers):
    orders = [row for row in tables.rows["orders"] if row["staff_id"] is None]
    session_id = 0
    for _ in range(170):
        # Hơn nửa số cuộc chat là của khách sau đó có đặt hàng
        if rng.random() < 0.55:
            order = rng.choice(orders)
            customer, created = order["customer_id"], order["created_at"] - timedelta(hours=rng.randint(1, 30))
        else:
            person = rng.choice(customers)
            customer = person["id"]
            created = random_time(TODAY - timedelta(days=rng.randint(0, (TODAY - person["created_at"].date()).days)))
        joined = customers[customer - 1]["created_at"]
        created = max(created, joined + timedelta(minutes=5))
        session_id += 1
        missed = rng.random() < 0.15
        about = pick(["product", "package", None], [60, 25, 15])
        accepted = None if missed else created + timedelta(seconds=rng.randint(4, 40))
        closed = created + timedelta(minutes=2) if missed else accepted + timedelta(minutes=rng.randint(3, 15))
        product = rng.choice(products) if about == "product" else None
        package = rng.choice(packages) if about == "package" else None
        session = tables.add("chat_session", id=session_id, customer_id=customer, staff_id=None if missed else rng.choice(staff)["id"],
                             product_id=product and product["id"], package_id=package and package["id"],
                             status="MISSED" if missed else "CLOSED", created_at=created, accepted_at=accepted, closed_at=closed)
        rooms = [room for room in tables.rows["package_room"] if package and room["package_id"] == package["id"]]
        for message in chat_messages(session, product, package, rooms, shipping_fee):
            tables.add("chat_message", **message)


def create_safety_data(customers, staff, campaigns):
    """Nhật ký đăng nhập và vài tình huống bất thường để trang giám sát có cảnh báo."""
    def log(action, moment, customer=None, employee=None, target=None, target_id=None, detail=None, ip="113.161.20.15"):
        tables.add("audit_log", customer_id=customer, staff_id=employee, action=action, target_type=target, target_id=target_id,
                   detail=detail, ip_address=ip, created_at=moment)

    for _ in range(400):
        customer = rng.choice(customers)
        moment = random_time(TODAY - timedelta(days=rng.randint(0, (TODAY - customer["created_at"].date()).days)))
        log("LOGIN" if rng.random() < 0.93 else "LOGIN_FAILED", moment, customer=customer["id"], ip=customer["ip"])
    for ago in range(DAYS):
        employee = rng.choice(staff)
        log("LOGIN", datetime.combine(TODAY - timedelta(days=ago + 1), time(7, rng.randint(30, 59))), employee=employee["id"])
    for order in tables.rows["orders"]:
        if order["status"] in ("COMPLETED", "RETURNED"):
            log("UPDATE_ORDER_STATUS", order["completed_at"], employee=rng.choice(staff)["id"], target="orders",
                target_id=order["id"], detail={"status": "COMPLETED"})
    for row in tables.rows["order_cancellation"]:
        order = tables.rows["orders"][row["order_id"] - 1]
        by_customer = row["cancelled_by"] == "CUSTOMER"
        log("CANCEL_ORDER", row["created_at"], customer=order["customer_id"] if by_customer else None,
            employee=None if by_customer else rng.choice(staff)["id"], target="orders", target_id=row["order_id"])

    # Một địa chỉ IP dò mật khẩu và một địa chỉ IP bấm quảng cáo liên tục
    for minute in range(12):
        log("LOGIN_FAILED", NOW - timedelta(minutes=60 + minute), ip="45.140.17.8")
    for number in range(35):
        add_event(new_session(), NOW - timedelta(minutes=90 + number), "PAGE_VIEW", "/", None, campaigns[-1], "DESKTOP", "185.220.101.4")
    for ago, reason, amount in [(1, "Chuyển thiếu tiền", 1_000_000), (3, "Không tìm thấy đơn hàng", 250_000), (5, "Sai chữ ký", None)]:
        detail = {"reason": reason} if amount is None else {"reason": reason, "amount": amount, "bankTxnId": 800_000 + ago}
        log("PAYMENT_ERROR", NOW - timedelta(days=ago), detail=detail, ip="103.255.238.9")


def create_wishlists(products, customers):
    for customer in customers:
        for product in rng.sample(products, rng.choice([0, 0, 1, 2, 4])):
            tables.add("wishlist", customer_id=customer["id"], product_id=product["id"],
                       added_at=customer["created_at"] + timedelta(minutes=rng.randint(5, 600)), notified_at=NOW)


def main():
    products = create_products()
    packages = create_packages(products)
    staff, customers = create_people()
    sales, vouchers, policies = create_promotions(products)
    campaigns = create_campaigns()
    completed = create_orders(products, packages, staff, customers, sales, vouchers, policies, campaigns)
    create_other_visits(products, customers, campaigns)
    create_reviews(completed)
    create_chats(products, packages, staff, customers)
    create_safety_data(customers, staff, campaigns)
    create_wishlists(products, customers)
    tables.rows["event_log"].sort(key=lambda row: row["created_at"])
    tables.rows["audit_log"].sort(key=lambda row: row["created_at"])

    output = FOLDER / "sample_data.sql"
    tables.write(output, ["product", "product_image", "package", "package_room", "room_item", "staff", "customer", "sale_product",
                          "sale_package", "campaign", "campaign_daily_cost", "voucher_policy", "voucher", "orders", "order_item",
                          "payment", "order_cancellation", "return_request", "install_slot", "review", "wishlist", "chat_session",
                          "chat_message", "event_log", "audit_log"])
    print("Đã ghi", output)
    for table, rows in tables.rows.items():
        print(f"{table:22}{len(rows):>7} dòng")


if __name__ == "__main__":
    main()
