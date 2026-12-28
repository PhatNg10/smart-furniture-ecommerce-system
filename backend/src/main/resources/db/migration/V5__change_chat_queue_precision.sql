-- Lưu đến phần lẻ của giây để hàng đợi chat không có hai nhân viên cùng thời điểm
ALTER TABLE staff MODIFY chat_queue_at DATETIME(6) NULL;
