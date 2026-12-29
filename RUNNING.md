# Chạy và kiểm chứng CateringBox

Yêu cầu: JDK 17, MySQL 8, Node.js 18+. Backend phải được chạy từ `cateringbox-order/backend` để đọc `.env`.

1. Sao chép `.env.example` thành `.env` nếu chưa có; điền MySQL của máy. Giữ `CATERINGBOX_TODAY=2026-12-16`. Không commit `.env`.
2. Nếu cần dữ liệu mẫu sạch: dừng backend, rồi chạy trong `cateringbox-order`:

   ```powershell
   Get-Content database/init.sql | mysql -u root -p
   ```

   Lệnh này **xoá toàn bộ database cateringbox_db**, kể cả lịch sử và dữ liệu đã thử. Không chạy trên dữ liệu cần giữ. Nếu `mysql` chưa có trong PATH, dùng đường dẫn đầy đủ tới `mysql.exe`.
3. Đặt `JAVA_HOME` trỏ tới JDK 17 nếu Java mặc định khác phiên bản. Trong `backend` chạy `./gradlew.bat bootRun`. Health: http://localhost:8080/api/health.
4. Terminal khác, trong `frontend`: `npm install`, rồi `npm run dev`. Mở http://localhost:5173.
5. Backend tests: trong `backend` chạy `./gradlew.bat test`. Các integration test dùng database H2 riêng, không xoá dữ liệu MySQL. Frontend build: trong `frontend` chạy `npm run build`.
6. Kiểm chứng HTTP với MySQL: sau khi nạp seed sạch và chạy backend, trong gốc repository chạy `python verify_api.py`. Script thay đổi các đơn mẫu và lưu phản hồi thật vào `evidence/api-results.json`; không tự reset database. Nếu chạy lại cần seed sạch theo bước 2.
7. Kiểm tra hai yêu cầu đồng thời: chạy `python verify_concurrency.py` một lần trên seed sạch. Kết quả một `201`, một `409` được lưu trong `evidence/concurrency-results.json`.

Hibernate `ddl-auto=update` tự tạo bảng `quantity_change_logs` khi backend khởi động, kể cả sau khi nạp lại SQL gốc. Không sửa `database/init.sql`. Những lần tăng đã có trong seed chỉ có tổng tiền/số lần; không tạo lịch sử giả cho chúng.

Giao diện có tạo đơn, lọc kết hợp ngày/trạng thái, xác nhận, tăng suất, chi tiết/lịch sử, giao đơn với phút trễ và báo cáo. Nút chỉ hiện khi trạng thái/ngày cho phép; backend luôn kiểm tra lại quy tắc.
