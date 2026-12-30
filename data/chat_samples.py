"""Kịch bản các cuộc chat mẫu, dùng trong generate_sample_data.py.

Mỗi kịch bản là danh sách tin nhắn xen kẽ, khách nói trước. Thông tin trong câu trả lời lấy từ
kích thước, chất liệu, giá của món đang hỏi và từ chính sách của cửa hàng.
"""

import random
from collections import Counter
from datetime import timedelta

# Bộ sinh số riêng, để sửa kịch bản không làm đổi các dữ liệu khác
rng = random.Random(1912)
used = Counter()

OPENINGS = ["Shop ơi, ", "Chào shop, ", "Cho mình hỏi, ", "Shop cho mình hỏi chút, ", ""]
CLOSINGS = [
    ["Ok, cảm ơn shop nhé."],
    ["Cảm ơn bạn, vậy mình đặt luôn đây."],
    ["Vậy để mình hỏi thêm người nhà đã.", "Dạ không sao ạ, mình cứ xem thêm rồi nhắn lại shop."],
    ["Rõ rồi, cảm ơn bạn tư vấn.", "Dạ, cảm ơn mình đã quan tâm ạ."],
]


MEASURE_CLOSING = ["Để mình đo lại nhà rồi đặt sau nhé.", "Dạ vâng, cần gì thêm mình cứ nhắn shop ạ."]


def money(value):
    return f"{int(value):,}".replace(",", ".") + "đ"


def lower(text):
    return text[0].lower() + text[1:]


def join(text):
    """Đổi "Gỗ, vải" thành "gỗ và vải"."""
    return " và ".join(lower(text).rsplit(", ", 1))


def meters(centimeters):
    return f"{centimeters / 100:g}".replace(".", ",")


def care_of(material):
    text = material.lower()
    if text.startswith("da") and "đá" not in text:
        return "lau bằng khăn mềm hơi ẩm rồi lau khô lại, tránh nắng chiếu trực tiếp để da không bị khô"
    if any(word in text for word in ("vải", "nhung", "len", "sợi")):
        return "hút bụi mỗi tuần, lỡ đổ nước thì thấm khăn khô ngay, đừng chà mạnh"
    if "gỗ" in text:
        return "lau bằng khăn ẩm vắt kỹ, tránh để nước đọng trên mặt gỗ"
    if "kính" in text:
        return "lau bằng khăn mềm với nước lau kính, phần khung thì lau khăn khô"
    return "lau bằng khăn mềm khô, đừng dùng chất tẩy mạnh"


# ----- Hỏi về một sản phẩm -----

def size_scripts(item):
    """Câu hỏi về kích thước, mỗi loại sản phẩm hỏi một kiểu."""
    length, width, height = (int(item[key]) for key in ("length_cm", "width_cm", "height_cm"))
    size = f"dài {length} cm, sâu {width} cm, cao {height} cm"
    kind, name = item["type"], item["name"]
    if kind == "SOFA":
        wall = 400 if length > 190 else 320
        return [
            [f"phòng khách nhà mình có bức tường dài {meters(wall)} m, để sofa này vừa không?",
             f"Dạ vừa ạ. Sofa {size}, đặt giữa tường thì mỗi bên còn khoảng {(wall - length) // 2} cm.",
             "Còn chỗ để thêm cái bàn nhỏ bên cạnh ha?",
             "Dạ được ạ, bàn góc cỡ 45 đến 50 cm là đẹp. Mình có thể kéo thử vào phòng ở trang Xếp phòng để xem trước."],
            [f"sofa này sâu {width} cm thì đặt cách kệ tivi bao nhiêu là vừa?",
             "Dạ lối đi trước sofa nên chừa từ 80 cm trở lên ạ. Phòng mình rộng bao nhiêu để shop tính giúp?",
             "Rộng 3,5 m.",
             f"Dạ vậy trừ sofa còn khoảng {350 - width} cm, đặt kệ tivi sâu 40 cm vẫn đi lại thoải mái ạ."],
        ]
    if kind == "BED":
        return [
            ["phòng ngủ mình 3,5 x 4 m thì để giường này có chật không?",
             f"Dạ giường rộng {length} cm, dài {width} cm tính cả khung ạ. Kê giữa bức tường 3,5 m thì mỗi bên còn khoảng {(350 - length) // 2} cm.",
             "Mình còn cái tủ quần áo sâu 60 cm nữa.",
             f"Dạ nếu tủ đặt đối diện đuôi giường thì lối đi còn khoảng {400 - width - 60} cm, mở cửa tủ vẫn được ạ."],
            ["kích thước ghi trên web là tính cả khung giường phải không?",
             f"Dạ đúng rồi ạ, {length} x {width} cm là kích thước ngoài cùng, phần cao nhất là {height} cm.",
             "Vậy lúc giao có người lắp luôn không?",
             "Dạ có ạ, đội lắp ráp xong tại phòng, phí lắp đã nằm trong giá."],
        ]
    if kind == "DINING_TABLE":
        seats = 6 if length >= 179 else 4 if length >= 110 else 2
        return [
            ["bàn này ngồi được mấy người vậy?",
             f"Dạ mặt bàn {length} x {width} cm, ngồi thoải mái {seats} người ạ.",
             "Phòng ăn nhà mình rộng 3 m thì kéo ghế ra có vướng không?",
             f"Dạ không ạ. Mỗi bên cần khoảng 80 cm để kéo ghế, tính cả bàn là {width + 160} cm nên vẫn còn chỗ đi."],
            [f"bàn cao {height} cm thì dùng ghế cao bao nhiêu là hợp?",
             f"Dạ mặt ghế nên thấp hơn mặt bàn 25 đến 30 cm, với bàn này là khoảng {height - 30} đến {height - 25} cm ạ.",
             "Shop có ghế nào đi chung không?",
             "Dạ mình xem Ghế ăn Wishbone hoặc Ghế ăn lưng cong Alfred trong mục Ghế nhé, hai mẫu đó hợp với bàn ăn ạ."],
        ]
    if kind == "DESK":
        screens = "đặt được hai màn hình 24 inch" if length >= 125 else "vừa một màn hình 24 inch và một laptop"
        return [
            ["mình làm việc ở nhà, bàn này để được mấy màn hình?",
             f"Dạ mặt bàn {length} x {width} cm, {screens} ạ.",
             f"Góc phòng mình chỉ có {length + 15} cm thôi, vừa chứ?",
             f"Dạ vừa ạ, còn dư 15 cm. Bàn cao {height} cm nên ghế xoay thông thường ngồi là vừa."],
        ]
    if kind == "CHAIR":
        many = 4 if "ăn" in name else 2
        return [
            [f"mình tính mua {many} cái ghế này thì tổng bao nhiêu?",
             f"Dạ giá niêm yết {money(item['price'])} một cái, {many} cái là {money(item['price'] * many)}, chưa tính phí vận chuyển ạ.",
             "Ghế có to không, nhà mình hơi nhỏ.",
             f"Dạ mỗi ghế rộng {length} cm, sâu {width} cm, cao {height} cm. Mình nhắn kích thước phòng shop tính giúp ạ."],
            ["ghế này chất liệu gì, ngồi lâu có bí không?",
             f"Dạ ghế làm từ {join(item['material'])}, màu {join(item['color'])} ạ.",
             "Vệ sinh có khó không?",
             f"Dạ không khó, mình {care_of(item['material'])} là được ạ."],
        ]
    if kind == "WARDROBE":
        return [
            ["trần nhà mình cao 2,6 m thì để tủ này được không?",
             f"Dạ được ạ, tủ cao {height} cm nên phía trên còn {260 - height} cm.",
             f"Hốc tường của mình rộng {length + 12} cm.",
             f"Dạ tủ rộng {length} cm, lọt vừa và còn dư 12 cm. Mình đo thêm chiều sâu, tủ sâu {width} cm ạ."],
            ["tủ này giao tới có phải tự ráp không shop?",
             "Dạ không ạ, đội lắp ráp và kê vào đúng vị trí mình muốn, phí lắp đã nằm trong giá.",
             "Lắp có lâu không, chiều mình bận.",
             "Dạ mình chọn ngày nào rảnh cả buổi cho thoải mái. Shop lắp từ thứ ba đến chủ nhật, 7h đến 18h ạ."],
        ]
    if kind == "SHELF" and "treo tường" not in name:
        return [
            [f"mình có góc tường rộng {length + 10} cm, để kệ này lọt không?",
             f"Dạ lọt ạ, kệ rộng {length} cm, sâu {width} cm, cao {height} cm.",
             "Nhà có bé nhỏ, kệ cao vậy có dễ đổ không?",
             "Dạ mình nhắc đội lắp kê sát tường và cân chỉnh cho đứng vững, đồ nặng thì để tầng dưới cùng ạ."],
        ]
    if kind in ("MIRROR", "SHELF"):
        return [
            ["món này shop có treo lên tường giúp luôn không?",
             "Dạ có ạ, đội lắp treo giúp luôn, mình chỉ vị trí là được. Phí lắp đã nằm trong giá.",
             "Kích thước cụ thể sao bạn?",
             f"Dạ rộng {length} cm, cao {height} cm, dày {width} cm ạ. Món này không phải đặt cọc khi trả tiền lúc nhận hàng."],
        ]
    if kind == "LAMP":
        place = "đứng cạnh sofa hoặc ghế đọc sách" if height > 100 else "để đầu giường hoặc bàn làm việc"
        return [
            ["đèn này để chỗ nào trong nhà thì hợp?",
             f"Dạ đèn cao {height} cm, hợp nhất là {place} ạ.",
             "Chân đèn có chiếm chỗ không?",
             f"Dạ phần rộng nhất khoảng {max(length, width)} cm nên cũng gọn ạ."],
        ]
    if "Thảm" in name:
        return [
            ["thảm này trải trước sofa 2 m được không?",
             f"Dạ được ạ, thảm {length} x {width} cm, trải dọc theo sofa là vừa đẹp.",
             "Giặt sao vậy shop?",
             f"Dạ thảm {join(item['material'])}, mình {care_of(item['material'])} ạ."],
        ]
    return [
        ["món này mua làm quà tân gia được không, có to không shop?",
         f"Dạ hợp ạ. Kích thước {length} x {width} cm, cao {height} cm, màu {join(item['color'])}.",
         "Mình đặt giao thẳng tới nhà bạn mình được chứ?",
         "Dạ được ạ, lúc đặt hàng mình điền tên, số điện thoại và địa chỉ của người nhận là xong."],
    ]


def product_scripts(item, shipping_fee):
    km = rng.randint(5, 18)
    scripts = [("size" + str(i), lines) for i, lines in enumerate(size_scripts(item))] * 2
    scripts += [
        ("fee", [f"mình ở cách cửa hàng khoảng {km} km thì phí giao món này bao nhiêu?",
                 f"Dạ khoảng {money(shipping_fee(km))} ạ. Phí tính theo quãng đường, 4 km đầu là 180.000đ.",
                 "Phí lắp tính riêng hả bạn?",
                 "Dạ không ạ, phí lắp đã nằm trong giá sản phẩm rồi."]),
        ("color", [f"{lower(item['name'])} còn màu nào khác không?",
                   f"Dạ mẫu này hiện chỉ có màu {join(item['color'])} ạ.",
                   "Màu ngoài có giống ảnh không?",
                   "Dạ ảnh chụp từ sản phẩm thật, nhưng màu có thể lệch chút do màn hình. Mình bấm xem 3D ở trang sản phẩm để nhìn đủ các góc nhé."]),
        ("care", [f"món này làm bằng {join(item['material'])} thì vệ sinh thế nào?",
                  f"Dạ mình {care_of(item['material'])} ạ.",
                  "Nếu nhận hàng mà bị trầy thì sao?",
                  "Dạ mình chụp ảnh rồi gửi yêu cầu hoàn trả trong trang Đơn hàng, trong vòng 14 ngày kể từ khi đơn hoàn tất ạ."]),
    ]
    if item["requires_deposit"]:
        scripts.append(("deposit", ["mình muốn nhận hàng rồi mới trả tiền được không?",
                                    f"Dạ được ạ, mình chọn trả khi nhận hàng. Món này cần cọc trước 10%, theo giá niêm yết là {money(item['price'] * 0.1)}.",
                                    "Cọc xong mà đổi ý thì có lấy lại được không?",
                                    "Dạ hủy trước khi đơn hoàn tất thì shop hoàn lại đủ tiền đã trả ạ."]))
    return scripts


# ----- Hỏi về một gói căn hộ -----

def package_scripts(item, rooms):
    names = [room["name"].lower() for room in rooms]
    room_text = names[0] if len(names) == 1 else ", ".join(names[:-1]) + " và " + names[-1]
    area = item["area_m2"]
    first = rooms[0]
    return [
        ("area", [f"căn hộ mình {area + rng.choice([-3, -2, 2, 4])} m2 thì dùng gói này được không?",
                  f"Dạ được ạ, gói này tính cho căn khoảng {area} m2, có đồ cho {room_text}.",
                  "Phòng nhà mình không giống phòng mẫu thì sao?",
                  f"Dạ {lower(first['name'])} mẫu là {meters(first['length_cm'])} x {meters(first['width_cm'])} m. Mình mở phòng mẫu của gói ở trang Xếp phòng rồi kéo lại theo nhà mình để xem có vừa không ạ."]),
        ("swap", ["mình muốn đổi một món trong gói sang mẫu khác được không?",
                  "Dạ gói bán trọn bộ nên không đổi lẻ từng món được ạ.",
                  "Vậy mình thích có vài món thôi thì sao?",
                  "Dạ mình mua lẻ những món đó cũng được, chỉ là giá không rẻ bằng mua cả gói ạ."]),
        ("price", ["mua cả gói thì rẻ hơn mua lẻ nhiều không?",
                   f"Dạ giá gói niêm yết là {money(item['package_price'])}, rẻ hơn mua lẻ từng món cộng lại ạ. Mình xem danh sách đầy đủ ở trang gói nhé.",
                   "Giá đó gồm công lắp chưa?",
                   "Dạ gồm rồi ạ, chỉ tính thêm phí vận chuyển theo quãng đường."]),
        ("date", ["mình sắp nhận nhà, đặt gói này trước rồi hẹn ngày lắp được không?",
                  "Dạ được ạ, mình chọn ngày lắp trong vòng 60 ngày tới ngay lúc đặt hàng.",
                  "Lắp cả gói vào chủ nhật được chứ?",
                  "Dạ được ạ, shop làm từ thứ ba đến chủ nhật, chỉ nghỉ thứ hai."]),
        ("deposit", ["gói này có trả sau khi nhận hàng được không?",
                     "Dạ được ạ, mình cọc trước 10% cho các món cần cọc, phần còn lại trả khi nhận hàng.",
                     "Trả bằng chuyển khoản được không?",
                     "Dạ được ạ, tiền mặt hay chuyển khoản đều được."]),
    ]


# ----- Hỏi chung -----

def general_scripts(shipping_fee):
    km = rng.randint(6, 20)
    return [
        ("track", ["mình đặt đơn rồi thì xem tới đâu ở chỗ nào?",
                   "Dạ mình đăng nhập rồi vào trang Đơn hàng, bấm vào đơn là thấy trạng thái và ngày lắp ạ.",
                   "Có đổi địa chỉ được không?",
                   "Dạ đơn đã đặt thì không sửa địa chỉ trên web được ạ. Nếu sai địa chỉ, mình hủy đơn rồi đặt lại giúp shop."]),
        ("cancel", ["lỡ đặt nhầm thì hủy đơn có mất tiền không?",
                    "Dạ không ạ, hủy trước khi đơn hoàn tất thì shop hoàn 100% số tiền đã trả.",
                    "Tiền trả về đâu vậy?",
                    "Dạ mình ghi số tài khoản nhận hoàn trong trang đơn hàng, shop chuyển vào đó ạ."]),
        ("fee", [f"giao tới chỗ mình khoảng {km} km thì phí bao nhiêu?",
                 f"Dạ khoảng {money(shipping_fee(km))} ạ, tính theo quãng đường chứ không theo số món.",
                 "Vậy mua nhiều món một lần thì lợi hơn ha.",
                 "Dạ đúng rồi ạ, gộp chung một đơn thì chỉ trả phí vận chuyển một lần."]),
        ("room", ["phòng khách mình 4 x 5 m, nên mua sofa dài bao nhiêu?",
                  "Dạ sofa khoảng 2 đến 2,2 m là cân đối ạ, chừa lối đi trước sofa ít nhất 80 cm.",
                  "Có cách nào xem thử trước không?",
                  "Dạ mình vào trang Xếp phòng, nhập 4 x 5 m rồi kéo sofa vào là thấy ngay ạ."]),
        ("voucher", ["một đơn dùng được mấy mã giảm giá?",
                     "Dạ mỗi đơn dùng một mã, và mỗi mã một khách dùng một lần ạ.",
                     "Món đang giảm giá có dùng thêm mã được không?",
                     "Dạ được ạ, phần trăm của mã được cộng thêm vào phần trăm đang giảm. Mình nhập mã ở bước đặt hàng là thấy ngay số tiền."]),
        ("return", ["mua về không vừa ý thì trả lại được không?",
                    "Dạ mình gửi yêu cầu hoàn trả trong 14 ngày kể từ khi đơn hoàn tất, kèm lý do và ít nhất một ảnh hoặc video ạ.",
                    "Có được hoàn đủ tiền không?",
                    "Dạ hoàn tiền hàng, còn phí vận chuyển thì không hoàn ạ."]),
        ("monday", ["thứ hai cửa hàng có giao hàng không?",
                    "Dạ thứ hai shop nghỉ ạ, các ngày còn lại giao từ 7h đến 18h.",
                    "Vậy cuối tuần vẫn giao đúng không?",
                    "Dạ đúng rồi ạ, thứ bảy và chủ nhật vẫn giao và lắp bình thường."]),
    ]


def conversation(product, package, rooms, missed, shipping_fee):
    """Trả về danh sách (người gửi, nội dung). Cuộc chat không ai nhận thì chỉ có câu hỏi của khách."""
    if product:
        group, scripts = product["type"], product_scripts(product, shipping_fee)
    elif package:
        group, scripts = "package", package_scripts(package, rooms)
    else:
        group, scripts = "general", general_scripts(shipping_fee)
    # Chọn kịch bản ít dùng nhất của nhóm để các cuộc chat không giống nhau
    rng.shuffle(scripts)
    key, lines = min(scripts, key=lambda script: used[group, script[0]])
    used[group, key] += 1

    lines = list(lines)
    opening = rng.choice(OPENINGS)
    lines[0] = opening + lines[0] if opening else lines[0][0].upper() + lines[0][1:]
    if missed:
        return [("CUSTOMER", lines[0])]
    # Chỉ cuộc chat hỏi về kích thước mới hẹn đo lại nhà
    lines += rng.choice(CLOSINGS + [MEASURE_CLOSING] * (2 if key.startswith(("size", "area", "room")) else 0))
    return [("CUSTOMER" if i % 2 == 0 else "STAFF", line) for i, line in enumerate(lines)]


def chat_messages(session, product, package, rooms, shipping_fee):
    """Các dòng chat_message của một cuộc chat, giờ gửi trải đều từ lúc nhân viên nhận tới lúc kết thúc."""
    lines = conversation(product, package, rooms, session["accepted_at"] is None, shipping_fee)
    rows = [{"session_id": session["id"], "sender": sender, "content": content, "created_at": session["created_at"]}
            for sender, content in lines]
    if len(rows) > 1:
        gap = (session["closed_at"] - session["accepted_at"]).total_seconds() / len(rows)
        for number, row in enumerate(rows[1:], start=1):
            row["created_at"] = session["accepted_at"] + timedelta(seconds=round(gap * (number - rng.uniform(0.1, 0.5))))
    return rows
