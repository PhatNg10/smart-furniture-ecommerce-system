# Dữ liệu mẫu

| File | Nội dung |
|---|---|
| `products.csv` | 80 sản phẩm: mã Amazon, tên, chất liệu, màu, kích thước, giá |
| `generate_sample_data.py` | Sinh toàn bộ dữ liệu mô phỏng 5 tháng, ghi ra `sample_data.sql` |
| `chat_samples.py` | Kịch bản các cuộc chat mẫu, `generate_sample_data.py` dùng file này |
| `sample_data.sql` | Kết quả của script trên, nạp thẳng vào MySQL được |
| `update_sample_chat.sql` | Chỉ thay nội dung chat mẫu, dành cho cơ sở dữ liệu đã nạp dữ liệu mẫu từ bản `sample_data.sql` ngày 29/12/2026 |
| `simulate_payment.py` | Giả lập SePay báo có tiền vào, để thử thanh toán trên máy |

Các script chỉ cần Python 3, không phải cài thêm thư viện.

## Nạp dữ liệu

1. Chạy backend một lần để Flyway tạo bảng và danh mục địa chỉ.
2. Mở `sample_data.sql` trong MySQL Workbench, chọn đúng cơ sở dữ liệu rồi chạy. Hoặc dùng lệnh, đứng ở thư mục gốc của dự án:

   ```bash
   mysql -u root -p smart_furniture -e "source data/sample_data.sql"
   ```

3. Chép ảnh và mô hình 3D vào `backend/uploads/products/` và `backend/uploads/models/`. Hai folder này nặng khoảng 77 MB nên không đưa lên GitHub.

File SQL dùng cho cơ sở dữ liệu chưa có sản phẩm, khách hàng và đơn hàng. Muốn nạp lại thì xóa cơ sở dữ liệu, tạo lại rồi làm từ bước 1.

Ngày tháng được tính lùi từ ngày chạy script. Trước buổi demo nên chạy lại `python generate_sample_data.py` rồi nạp lại, để lịch lắp, đợt giảm giá và biểu đồ khớp với ngày hiện tại.

## Tài khoản mẫu

Mật khẩu chung là `matkhau123`: khách hàng `khach1` đến `khach160`, nhân viên `nhanvien1` đến `nhanvien3`. Quản trị viên lấy từ các biến `ADMIN_...` trong `.env`.

## Thử thanh toán

Điền `SEPAY_WEBHOOK_SECRET` trong `.env` bằng một chuỗi bất kỳ, chạy lại backend, đặt một đơn rồi chạy:

```bash
python data/simulate_payment.py <mã đơn> <số tiền>
```

Nếu có điền `SEPAY_DEMO_AMOUNT` thì mọi mã QR đều dùng số tiền đó, và `<số tiền>` cũng là số đó. Đơn hàng vẫn ghi nhận đủ số tiền thật.

## Nguồn dữ liệu

Ảnh, mô hình 3D, kích thước và một phần thông tin sản phẩm lấy từ [Amazon Berkeley Objects (ABO)](https://amazon-berkeley-objects.s3.amazonaws.com/index.html), giấy phép [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

- Dữ liệu, ảnh và mô hình 3D: Amazon.com.
- Xây dựng bộ dữ liệu: Matthieu Guillaumin, Thomas Dideriksen, Kenan Deng, Himanshu Arora (Amazon.com), Jasmine Collins và Jitendra Malik (UC Berkeley).
- Đã thay đổi: thu nhỏ ảnh, nén texture của mô hình 3D, đặt tên tiếng Việt.

Giá bán, gói căn hộ, khách hàng, đơn hàng, lượt truy cập và chi phí quảng cáo đều do nhóm tự tạo, không phải số liệu thật.
