# Smart Furniture E-Commerce System

Website bán nội thất cho một cửa hàng: khách xem sản phẩm 3D, xếp thử đồ vào mô hình căn phòng, thanh toán trực tuyến và chọn ngày lắp đặt. Cửa hàng dùng cùng hệ thống để quản lý kho, đơn hàng, lịch đội lắp, khuyến mãi, chiến dịch và xem báo cáo.

Mô hình: B2C kết hợp O2O. Đồ án cuối kỳ môn Thương mại điện tử (ECOM430984).

> **Trạng thái:** đã xong phần thiết kế (mô tả, đặc tả, ERD) và backend. Frontend đã nối với backend ở phần tài khoản và sản phẩm; giỏ hàng, đặt hàng, gói căn hộ, xếp phòng và chat còn dùng dữ liệu mẫu trong trình duyệt. Chưa có trang nhân viên, quản trị và báo cáo.

## Mục lục

- [Chức năng](#chức-năng)
- [Công nghệ](#công-nghệ)
- [Cấu trúc thư mục](#cấu-trúc-thư-mục)
- [Cài đặt](#cài-đặt)
- [Cơ sở dữ liệu](#cơ-sở-dữ-liệu)
- [Tài liệu](#tài-liệu)

## Chức năng

| Người dùng | Chức năng chính |
|---|---|
| Khách chưa đăng nhập | Tìm và lọc sản phẩm, xem 3D, xem gói căn hộ mẫu, đăng ký tài khoản, kiểm tra hóa đơn |
| Khách hàng | Giỏ hàng, danh sách yêu thích, xếp thử đồ vào phòng, đặt hàng, theo dõi, hủy và yêu cầu hoàn trả đơn, đánh giá, chat tư vấn |
| Nhân viên | Nhận chat tư vấn, lập đơn tại cửa hàng, cập nhật đơn, duyệt yêu cầu hoàn trả, xem lịch lắp |
| Quản trị viên | Quản lý sản phẩm, kho, voucher, chiến dịch, tài khoản; xem báo cáo và cảnh báo an toàn. Làm được việc của nhân viên, trừ nhận chat |

Khách phải có tài khoản mới đặt hàng được. Khi đặt, khách chọn một trong hai cách thanh toán:

- **QR:** trả toàn bộ bằng VietQR khi đặt hàng.
- **COD:** cọc trước 10% bằng VietQR, trả phần còn lại khi nhận hàng. Sản phẩm nhỏ không cần cọc.

Hàng và ngày lắp được giữ 15 phút để chờ khoản trả trước.

## Công nghệ

| Phần | Lựa chọn |
|---|---|
| Backend | Java 25, Spring Boot 4.2.1 |
| Cơ sở dữ liệu | MySQL, Spring Data JPA, Flyway |
| Đăng nhập, phân quyền | Spring Security với session, BCrypt |
| Chat thời gian thực | Spring WebSocket, STOMP |
| Thanh toán | VietQR, webhook SePay |
| Hóa đơn PDF, mã QR | openhtmltopdf, ZXing |
| Email | Spring Mail |
| Bản đồ, quãng đường | Leaflet, OpenStreetMap, openrouteservice |
| Mô hình 3D | Three.js |
| Frontend | HTML, CSS, JavaScript, Bootstrap 5, mẫu giao diện [Furnora của HTML Codex](https://htmlcodex.com/furniture-website-template-free) |
| Thư viện biểu đồ | Chưa chọn |

## Cấu trúc thư mục

```
.
├── backend/        Ứng dụng Spring Boot
├── data/           Dữ liệu mẫu và script sinh dữ liệu
├── frontend/       Các trang HTML, CSS và JavaScript
├── docs/           Mô tả, đặc tả, ERD và sơ đồ
├── .env.example    Mẫu biến môi trường
├── .gitignore
└── README.md
```

Backend phục vụ luôn các trang trong `frontend/`, không phải chạy riêng. Trong `frontend/js/`, file `api.js` gọi API và quản lý phiên đăng nhập, trang nào cũng nạp file này đầu tiên.

Backend chia theo lớp, trong `backend/src/main/java/com/smartfurniture/`:

```
├── controller/     Nhận yêu cầu, gọi service; AuthController và webhook thanh toán nằm ngay ở đây
│   ├── customer/   API cho khách, kể cả chưa đăng nhập
│   ├── staff/      API cho nhân viên
│   └── admin/      API cho quản trị viên
├── service/        Nghiệp vụ
├── repository/     Đọc ghi cơ sở dữ liệu
├── entity/         Class ứng với bảng, enums/ chứa các kiểu liệt kê
├── dto/            Dữ liệu nhận (Request...) và trả về (Response...) qua API, chia folder theo entity
├── security/       Đăng nhập, phân quyền
├── websocket/      Chat thời gian thực
├── client/         Gọi dịch vụ ngoài
├── scheduler/      Tác vụ hẹn giờ
├── exception/      Xử lý lỗi chung
└── config/         Cấu hình Spring
```

File SQL tạo bảng nằm trong `backend/src/main/resources/db/migration/`. Khi chạy, log hệ thống được ghi vào `backend/logs/`, ảnh và mô hình 3D nằm trong `backend/uploads/`; cả hai không đưa lên GitHub.

## Cài đặt

Cần có sẵn: Git, JDK 25, MySQL 8 trở lên. Không cần cài Maven.

1. Tải mã nguồn:

   ```bash
   git clone https://github.com/PhatNg10/smart-furniture-ecommerce-system.git
   cd smart-furniture-ecommerce-system
   ```

2. Tạo cơ sở dữ liệu trong MySQL:

   ```sql
   CREATE DATABASE smart_furniture CHARACTER SET utf8mb4;
   ```

3. Tạo file `.env` từ file mẫu, rồi điền các giá trị còn trống:

   ```bash
   cp .env.example .env
   ```

   | Biến | Ý nghĩa |
   |---|---|
   | `DB_HOST`, `DB_PORT`, `DB_NAME` | Địa chỉ và tên cơ sở dữ liệu |
   | `DB_USERNAME`, `DB_PASSWORD` | Tài khoản MySQL |
   | `ADMIN_EMAIL`, `ADMIN_USERNAME`, `ADMIN_PASSWORD` | Quản trị viên đầu tiên, tạo khi hệ thống chưa có quản trị viên nào |
   | `ORS_API_KEY` | Khóa API của [openrouteservice](https://openrouteservice.org). Để trống thì quãng đường được ước tính theo đường chim bay |
   | `SEPAY_...` | Tài khoản nhận tiền và khóa bí mật của webhook [SePay](https://sepay.vn). Để trống thì không thanh toán QR được |
   | `FRONTEND_URL` | Địa chỉ website, mặc định là `http://localhost:8080` |
   | `MAIL_...` | Máy chủ gửi email. Mặc định là [Mailpit](https://mailpit.axllent.org) chạy trên máy |
   | `STORE_...` | Thông tin cửa hàng in trên hóa đơn, tọa độ để tính phí giao |

   File `.env` chứa mật khẩu nên không được commit.

4. Chạy backend. Maven được tải tự động ở lần chạy đầu:

   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```

   Trên Windows, dùng `.\mvnw.cmd spring-boot:run`.

Mở website tại `http://localhost:8080`. Flyway tự tạo bảng khi khởi động.

5. Nạp dữ liệu mẫu (không bắt buộc): xem [data/README.md](data/README.md).

Chạy kiểm thử bằng `./mvnw test`. Kiểm thử dùng cơ sở dữ liệu riêng `smart_furniture_test`, tự tạo khi chạy.

## Cơ sở dữ liệu

ERD gồm 31 bảng. Bản chỉnh sửa được: [`ERD_noi_that.drawio`](docs/erd/ERD_noi_that.drawio), mở bằng [draw.io](https://app.diagrams.net).

![ERD của hệ thống](docs/erd/ERD_noi_that_preview.png)

## Tài liệu

| Tài liệu | Nội dung |
|---|---|
| [Mô tả bài toán](docs/Mo_ta_bai_toan.docx) | Giới thiệu hệ thống, người dùng, phạm vi |
| [Đặc tả bài toán](docs/Dac_ta_bai_toan.docx) | Danh sách chức năng, quy tắc nghiệp vụ, đặc tả chức năng |
| [Sơ đồ (PDF)](docs/so-do/So_do_bai_toan_xem_nhanh.pdf) | DFD, use case, trạng thái đơn, activity |
| [Sơ đồ (draw.io)](docs/so-do/So_do_bai_toan.drawio) | Bản chỉnh sửa được |
