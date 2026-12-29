# PHIẾU NỘP BÀI – HACKATHON 01

- Mã đề: 05
- Họ và tên: **Nguyễn Trọng Đăng Dương**
- Lớp: **K24_CNTT1**
- Repository: https://github.com/Grey23-gif/HCM_K24_CNTT1_AIDD_Hackathon01
- Hệ điều hành: Windows
- Java: Oracle GraalVM 17.0.12; Node.js: 22.18.0
- Ngày chạy kiểm chứng: 2026-12-29; TODAY nghiệp vụ giữ nguyên 2026-12-16.

## 1. Tài liệu chuẩn bị

- [AGENTS.md](AGENTS.md): quy ước tên, phạm vi sửa, lỗi HTTP và lệnh kiểm chứng.
- [SPEC.md](SPEC.md): nghiệp vụ, API, trường hợp biên và phạm vi không làm.
- [PLAN.md](PLAN.md): các bước triển khai và cách kiểm.
- Quyết định tăng suất sau giờ chốt: mục **Kitchen cutoff decision** trong SPEC.md. Không cho tăng với đơn giao ngày mai, trả 409; lý do bếp đã chốt. Ca thử: đơn #3 giao 2026-12-17, tăng 25 lên 26 → 409. Tạo/xác nhận không chịu hạn chế này.
- [RUNNING.md](RUNNING.md): hướng dẫn chạy và tái hiện kết quả.

## 2. Bằng chứng mục 4.1

Chạy `python verify_api.py` tại gốc repository với backend thật cổng 8080 và MySQL 8.0.44 sau khi nạp SQL gốc. Dữ liệu ban đầu có 22 đơn. Script không tự reset DB. Phản hồi nguyên bản: [evidence/api-results.json](evidence/api-results.json).

| Ca đã chạy | Kết quả thực tế |
|---|---|
| Món 4, giao 2026-12-19, đặt 10 suất | 409; không đủ suất |
| Cùng món/ngày, đặt 5 suất | 201 |
| Đặt 4 suất hoặc ngày giao bằng TODAY | 400 |
| Lọc date=2026-12-18 | #5, #6, #7, #8 |
| Kèm status=PENDING | #5, #7 |
| Ngày 2026-13-01 / trạng thái INVALID | 400 / 400 |
| Xác nhận #2 giao hôm nay | 200, CONFIRMED |
| Xác nhận #2 lần nữa / ID 999999 | 409 / 404 |

Ca ngày xác nhận đã qua được chạy trong `OrderApiTest.confirmationAndDeliveryTransitions`: 409. Đây là kiểm thử tích hợp HTTP bằng MockMvc/H2, không phải phản hồi từ MySQL.

## 3. Bằng chứng mục 4.2

| Ca đã chạy với MySQL | Kết quả thực tế |
|---|---|
| #5 tăng 40 → 46, còn 5 suất | 409; GET trước/sau giống nhau, không thêm lịch sử |
| #5 tăng 40 → 45 | 200; fee 225.000; baseAmount vẫn 1.800.000; history có 1 dòng |
| #10 tăng 20 → 35, unitPrice 55.000 | 200; fee 797.500 |
| #7 tăng 20 → 21 → 22, rồi yêu cầu 23 | 200, 200, 409 |
| #9 đã tăng 2 lần, yêu cầu 19 | 409 |
| Thiếu newQuantity, không tăng, thêm 31, số thập phân, chuỗi số | 400 |
| #3 giao ngày mai / #1 giao hôm nay / #8 CANCELLED | 409 |
| ID không tồn tại | 404 |

Đã dừng backend, khởi động lại và GET `/api/orders/5`: quantity=45, history vẫn có một dòng. Phản hồi sau khởi động lại: [evidence/restart-history.json](evidence/restart-history.json). Hibernate đã tạo bảng lịch sử sau khi khởi động từ init.sql gốc.

Kiểm tra đồng thời thật với MySQL: hai POST đặt 20 suất món 6 vào cùng ngày còn 30 suất → một 201 và một 409. Xem [evidence/concurrency-results.json](evidence/concurrency-results.json), tái hiện bằng `python verify_concurrency.py` trên dữ liệu sạch.

## 4. Bằng chứng mục 4.3

| Ca đã chạy với MySQL | Kết quả thực tế |
|---|---|
| Giao #1, không nhập lateMinutes | 200; phí 68.000, VAT 113.000, tổng 1.531.000 |
| Giao #2 sau khi xác nhận, trễ 30 phút | 200; serviceFee=0 |
| Giao #20 trễ 29 phút | 200; serviceFee=55.000 |
| lateMinutes âm / thập phân / chuỗi không phải số | 400 |
| Giao #3 sai ngày / #4 chưa xác nhận / ID thiếu | 409 / 409 / 404 |
| Xác nhận hoặc tăng suất #1 sau DELIVERED | 409 |
| Báo cáo 2026-12-15 | 4 đơn, 100 suất, tổng capacity=250, 40%, doanh thu 5.338.000 |
| Báo cáo thiếu ngày / ngày 2026-02-30 | 400 / 400 |

Các ca số tiền độc lập chạy bằng JUnit và MockMvc/H2:

- `deliveryFeeCapAndUpwardRoundingThroughApi`: tạm tính 3.200.000 → phí 150.000; 1.224.000 → phí 62.000.
- `MoneyTest`: thêm 15 suất đơn giá 45.000 → 652.500; VAT tại điểm 500 VND làm tròn lên; phí trễ 29/30 phút đúng ranh giới.
- `reportUsesEveryMenuAndRoundsHalfUp`: 90/240 → 38%; không có món → 0%, không chia cho 0.

Giao diện đã nối đủ thao tác và build thành công. Người nộp đã trực tiếp kiểm chứng trên trình duyệt và xác nhận tất cả các bước dưới đây đều đạt. Kết quả kiểm thử thủ công do người nộp xác nhận; kết quả API và kiểm thử tự động được lưu riêng trong các tệp bằng chứng.

| Thao tác kiểm chứng trên trình duyệt | Kết quả người nộp xác nhận |
|---|---|
| Tạo đơn UI Test, ngày giao 2026-12-26, 5 suất | PASS — tạo thành công, đơn xuất hiện trong danh sách |
| Lọc đồng thời ngày giao và trạng thái Chờ xác nhận | PASS — hiển thị đơn phù hợp |
| Xác nhận đơn | PASS — chuyển sang Đã xác nhận |
| Tăng số suất từ 5 lên 6 và mở lịch sử | PASS — cập nhật số suất, hiển thị phí và dòng lịch sử 5 → 6 |
| Nhấn F5, tìm lại đơn và mở lịch sử | PASS — dữ liệu và lịch sử vẫn còn |
| Giao đơn #1 đúng ngày, trễ 0 phút trên dữ liệu mẫu | PASS — tổng tiền 1.531.000 VND |
| Báo cáo ngày 2026-12-15 | PASS — 4 đơn, 100 suất, 40%, doanh thu 5.338.000 VND |
| Kiểm tra DevTools Console khi thực hiện các thao tác | PASS — không có lỗi đỏ |

Dữ liệu tồn tại sau khởi động lại backend cũng đã được kiểm tra qua HTTP như mục 3.

## 5. Phản biện sample-agent.diff

| STT | Đoạn mã lỗi | Hậu quả và ví dụ dữ liệu mẫu | Cách sửa |
|---|---|---|---|
| 1 | `if (date != null) { ... } else { ... if (status != null) ... }` trong listOrders | Có date thì không lọc status. `date=2026-12-18&status=PENDING` trả cả #6 CONFIRMED và #8 CANCELLED thay vì chỉ #5, #7. | Lọc status sau khi chọn tập đơn theo ngày; luôn kết hợp hai điều kiện. |
| 2 | `menuItem.setDailyLimit(menuItem.getDailyLimit() - usedBoxes)` trong remainingBoxes | Làm đổi giới hạn gốc thành số còn lại. Tăng #5 khi #5/#6 đang giữ 55/60 suất làm dailyLimit từ 60 thành 5; trong transaction Hibernate có thể ghi giá trị 5 vào menu_items. Các yêu cầu sau tính sai sức chứa. | Chỉ trả phép tính bằng biến cục bộ, không sửa entity; dailyLimit luôn giữ 60. |
| 3 | `order.getDeliveryDate().isBefore(today)` trong changeQuantity | Bỏ sót ngày giao bằng TODAY. #1 giao 2026-12-16, CONFIRMED, 30 suất: yêu cầu lên 31 có thể được chấp nhận, trái yêu cầu đã tới ngày giao phải 409. | Chặn `!deliveryDate.isAfter(today)`; áp dụng thêm chính sách ngày mai riêng theo đặc tả. |

Không sửa hoặc áp dụng sample-agent.diff.

## 6. Git, phạm vi sửa và build

Commit nền có sẵn: `3ede7fc push`. Không viết lại lịch sử. Đã có ít nhất ba commit triển khai sau commit nền.

Lệnh backend: `./gradlew.bat test bootJar --console=plain` với JAVA_HOME trỏ JDK 17. Build thành công; lần chạy test cuối được thống kê từ XML tại [evidence/test-summary.json](evidence/test-summary.json).

Lệnh frontend: `npm run build`:

```text
vite v5.4.21 building for production...
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-DivpMAEW.css    1.38 kB │ gzip:  0.63 kB
dist/assets/index-DUwkoIFA.js   151.82 kB │ gzip: 48.86 kB
✓ built in 606ms
```

Không sửa SQL gốc hoặc sample-agent.diff. Thay đổi nằm trong backend/frontend, kiểm thử và tài liệu bàn giao. RUNNING.md là hướng dẫn chạy; verify_api.py và verify_concurrency.py là script kiểm chứng; evidence/* chứa phản hồi và log thực tế phục vụ chấm bài. `.env`, build, .gradle, node_modules và dist không được Git theo dõi.

### Kết quả Git trực tiếp

Snapshot thực tế tại commit `6f76b46`, trước commit bổ sung bản ghi này. Kết quả `git status` bên dưới ghi nhận working tree clean. Bản gốc cũng lưu tại [evidence/git-results.txt](evidence/git-results.txt).

```text
$ git log --oneline
6f76b46 fix: accept empty date filter and polish submission documents
b2805e5 docs: capture clean Git handover checks
ad71570 test: record MySQL evidence and complete submission
95e9a5c feat: connect React order actions history and reporting
3ccefa1 feat: complete order lifecycle persistence and daily reports
f0c8da3 docs: define business rules and implementation checks
3ede7fc push

$ git diff --stat 3ede7fc HEAD
 .gitignore                                         |   8 +
 AGENTS.md                                          |  25 +
 PLAN.md                                            |  32 +
 RUNNING.md                                         |  21 +
 SPEC.md                                            |  77 ++
 cateringbox-order/backend/build.gradle             |   1 +
 .../controller/MealOrderController.java            |  17 +-
 .../cateringbox/controller/ReportController.java   |  11 +
 .../com/cateringbox/dto/ChangeQuantityRequest.java |   2 +
 .../com/cateringbox/dto/DeliverOrderRequest.java   |   2 +
 .../exception/GlobalExceptionHandler.java          |  14 +
 .../com/cateringbox/model/QuantityChangeLog.java   |  26 +
 .../repository/MealOrderRepository.java            |   3 +
 .../cateringbox/repository/MenuItemRepository.java |   3 +
 .../repository/QuantityChangeLogRepository.java    |   5 +
 .../com/cateringbox/service/MealOrderService.java  | 113 ++-
 .../src/main/resources/application.properties      |   4 +
 .../test/java/com/cateringbox/OrderApiTest.java    | 123 +++
 .../java/com/cateringbox/service/MoneyTest.java    |  25 +
 cateringbox-order/frontend/src/App.jsx             | 205 ++---
 cateringbox-order/frontend/src/api/ordersApi.js    |  11 +-
 cateringbox-order/frontend/src/styles.css          |  10 +
 evidence/api-results.json                          | 977 +++++++++++++++++++++
 evidence/concurrency-results.json                  |  47 +
 evidence/git-results.txt                           |  45 +
 evidence/restart-history.json                      |  35 +
 evidence/test-summary.json                         |  14 +
 submission.md                                      | 208 +++--
 verify_api.py                                      |  69 ++
 verify_concurrency.py                              |  21 +
 30 files changed, 1973 insertions(+), 181 deletions(-)

$ git status
On branch master
Your branch is ahead of 'origin/master' by 6 commits.
  (use "git push" to publish your local commits)

nothing to commit, working tree clean

$ git remote -v
origin	https://github.com/Grey23-gif/HCM_K24_CNTT1_AIDD_Hackathon01.git (fetch)
origin	https://github.com/Grey23-gif/HCM_K24_CNTT1_AIDD_Hackathon01.git (push)
```

### Kiểm tra bổ sung trước bàn giao

- `GET /api/orders?date=&status=PENDING`: kiểm thử tích hợp MockMvc/H2 trả 200, áp dụng lọc PENDING và bỏ qua ngày rỗng.
- `./gradlew.bat test --console=plain`: BUILD SUCCESSFUL; 11 tests, 0 failures/errors sau thay đổi lọc ngày rỗng.
- `origin` đã trỏ tới `https://github.com/Grey23-gif/HCM_K24_CNTT1_AIDD_Hackathon01.git`; repository đích tồn tại. Đã push thành công lên nhánh master; kiểm tra git ls-remote xác nhận HEAD trên GitHub trùng HEAD local tại lần kiểm tra.
- Kiểm chứng trình duyệt thủ công đã hoàn tất: người nộp xác nhận toàn bộ luồng tạo/lọc/xác nhận/tăng suất/lịch sử, F5, giao đơn, báo cáo và Console đều PASS; xem bảng tại mục 4.

### Nhật ký HTTP thực tế

Các phản hồi chi tiết nằm trong JSON; bảng sau liệt kê nguyên đầu vào và HTTP status của 46 lần gọi đã chạy:

| # | Request | Body | HTTP |
|---|---|---|---|
| 1 | GET `/health` | `null` | 200 |
| 2 | GET `/reports?date=2026-12-15` | `null` | 200 |
| 3 | GET `/reports` | `null` | 400 |
| 4 | GET `/reports?date=2026-02-30` | `null` | 400 |
| 5 | GET `/orders?date=2026-12-18` | `null` | 200 |
| 6 | GET `/orders?date=2026-12-18&status=PENDING` | `null` | 200 |
| 7 | GET `/orders?date=2026-13-01` | `null` | 400 |
| 8 | GET `/orders?status=INVALID` | `null` | 400 |
| 9 | POST `/orders` | `{"menuItemId": 4, "companyName": "Capacity verification", "deliveryDate": "2026-12-19", "quantity": 10}` | 409 |
| 10 | POST `/orders` | `{"menuItemId": 4, "companyName": "Capacity verification", "deliveryDate": "2026-12-19", "quantity": 4}` | 400 |
| 11 | POST `/orders` | `{"menuItemId": 4, "companyName": "Capacity verification", "deliveryDate": "2026-12-16", "quantity": 10}` | 400 |
| 12 | POST `/orders` | `{"menuItemId": 4, "companyName": "Capacity verification", "deliveryDate": "2026-12-19", "quantity": 5}` | 201 |
| 13 | POST `/orders/2/confirm` | `null` | 200 |
| 14 | POST `/orders/2/confirm` | `null` | 409 |
| 15 | POST `/orders/999999/confirm` | `null` | 404 |
| 16 | GET `/orders/5` | `null` | 200 |
| 17 | POST `/orders/5/quantity` | `{"newQuantity": 46}` | 409 |
| 18 | GET `/orders/5` | `null` | 200 |
| 19 | POST `/orders/5/quantity` | `{"newQuantity": 45}` | 200 |
| 20 | GET `/orders/5` | `null` | 200 |
| 21 | POST `/orders/5/quantity` | `{}` | 400 |
| 22 | POST `/orders/5/quantity` | `{"newQuantity": 45}` | 400 |
| 23 | POST `/orders/5/quantity` | `{"newQuantity": 76}` | 400 |
| 24 | POST `/orders/5/quantity` | `{"newQuantity": 45.5}` | 400 |
| 25 | POST `/orders/5/quantity` | `{"newQuantity": "46"}` | 400 |
| 26 | POST `/orders/9/quantity` | `{"newQuantity": 19}` | 409 |
| 27 | POST `/orders/3/quantity` | `{"newQuantity": 26}` | 409 |
| 28 | POST `/orders/1/quantity` | `{"newQuantity": 31}` | 409 |
| 29 | POST `/orders/8/quantity` | `{"newQuantity": 13}` | 409 |
| 30 | POST `/orders/999999/quantity` | `{"newQuantity": 6}` | 404 |
| 31 | POST `/orders/10/quantity` | `{"newQuantity": 35}` | 200 |
| 32 | POST `/orders/7/quantity` | `{"newQuantity": 21}` | 200 |
| 33 | POST `/orders/7/quantity` | `{"newQuantity": 22}` | 200 |
| 34 | POST `/orders/7/quantity` | `{"newQuantity": 23}` | 409 |
| 35 | POST `/orders/1/deliver` | `{"lateMinutes": -1}` | 400 |
| 36 | POST `/orders/1/deliver` | `{"lateMinutes": 1.5}` | 400 |
| 37 | POST `/orders/1/deliver` | `{"lateMinutes": "abc"}` | 400 |
| 38 | POST `/orders/1/deliver` | `null` | 200 |
| 39 | POST `/orders/2/deliver` | `{"lateMinutes": 30}` | 200 |
| 40 | POST `/orders/20/deliver` | `{"lateMinutes": 29}` | 200 |
| 41 | POST `/orders/1/confirm` | `null` | 409 |
| 42 | POST `/orders/1/quantity` | `{"newQuantity": 31}` | 409 |
| 43 | POST `/orders/3/deliver` | `null` | 409 |
| 44 | POST `/orders/4/deliver` | `null` | 409 |
| 45 | POST `/orders/999999/deliver` | `null` | 404 |
| 46 | GET `/menu-items` | `null` | 200 |
