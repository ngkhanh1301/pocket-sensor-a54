# Cảm Biến A54 (Pocket Sensor)

Bộ công cụ cảm biến gọn nhẹ tối ưu cho phần cứng **Samsung Galaxy A54 5G** (chạy trực tiếp bằng cảm biến gia tốc, từ kế và ánh sáng có sẵn — không cần quyền mạng, không quảng cáo).

## 4 tính năng trong app
1. **Thước Thủy:** Đo góc nghiêng ngang/dọc (`X`, `Y`), rung nhẹ khi cân bằng `0°`. Có nút **Đặt làm 0°** để bù phần cụm camera sau lồi của Galaxy A54.
2. **La Bàn & Từ Trường (EMF):** La bàn xoay mượt (Bắc/Đông/Nam/Tây) kèm thanh đo cường độ từ trường (`µT`), tự rung cảnh báo khi lại gần nam châm, củ loa hoặc thiết bị điện (`>= 80 µT`).
3. **Đo Độ Sáng (Lux):** Hiển thị cường độ ánh sáng phòng (`lux`) theo thời gian thực kèm đánh giá mức sáng.
4. **Đồ Thị Rung Chấn:** Vẽ biểu đồ sóng rung trực tiếp (m/s²), lưu mức đỉnh cao nhất và nút đặt lại.

> Ghi chú phần cứng: Galaxy A54 5G không có cảm biến áp suất (Barometer) nên app chỉ tập trung 4 nhóm cảm biến chạy ổn định trên máy.

## Cách build thành file APK qua GitHub
1. Giải nén file zip này trên máy tính.
2. Lên [GitHub](https://github.com) → tạo **New repository** (chế độ **Public**, ví dụ `pocket-sensor-a54`).
3. Chọn **uploading an existing file**, đưa **toàn bộ nội dung bên trong thư mục** lên (nhớ đảm bảo có `.github/workflows/build-apk.yml`) rồi bấm **Commit changes**.
4. Mở tab **Actions** → chờ 2–4 phút cho đến khi hiện dấu tick xanh → tải `pocket-sensor-a54-apk` ở mục **Artifacts** về giải nén lấy `app-debug.apk` và cài lên Galaxy A54.

> Nếu trình duyệt bỏ sót thư mục ẩn `.github` khi kéo thả, hãy bấm **Add file → Create new file**, nhập đường dẫn `.github/workflows/build-apk.yml`, dán nội dung file đó vào rồi Commit lại.
