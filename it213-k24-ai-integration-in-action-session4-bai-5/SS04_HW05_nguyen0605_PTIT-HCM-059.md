# BÁO CÁO BÀI TẬP 5: THIẾT KẾ VÀ HIỆN THỰC HÓA WORKFLOW SỰ CỐ KHẨN CẤP

## Phần 1: Tiêu đề bài tập và Yêu cầu đề bài
- **Tên bài tập:** Thiết kế và hiện thực hóa Workflow sự cố khẩn cấp (Console Alert).
- **Bối cảnh:** Nhằm hoàn thiện dự án AI Logistics Incident Reporter, Ban Giám đốc yêu cầu tích hợp một quy trình nghiệp vụ tự động hóa khép kín (End-to-End Workflow). Khi nhận tin nhắn báo cáo từ tài xế, hệ thống ETL bóc tách thông tin sự cố (Mã đơn hàng, biển số xe, mức độ khẩn cấp, mô tả, thời gian) và lưu vào DB.
- **Điều kiện phát cảnh báo:** Nếu mức độ khẩn cấp được xác định là HIGH hoặc CRITICAL, hệ thống tự động phát Cảnh báo đỏ khẩn cấp ra Console Log (`ConsoleAlertService`) bằng SLF4J Logger.
- **Yêu cầu chịu lỗi (Fault Tolerance Architecture):** Nếu tiến trình phát cảnh báo gặp sự cố (thiết bị phát tín hiệu bận/ngoại lệ kết nối), hệ thống vẫn phải lưu thành công thông tin sự cố vào Database, ghi log lỗi chi tiết và cập nhật trạng thái thông báo là `FAILED` trong DB để phục vụ công tác đối soát thủ công.

---

## Phần 2: Giả lập nội dung cuộc trò chuyện thực tế với AI

**User Prompt:**
> Chào AI, tôi đang cần thiết kế một hệ thống tự động hóa xử lý sự cố thuộc dự án AI Logistics. 
> Đầu vào là một chuỗi thô của tài xế nhắn về. Chúng tôi cần viết một service ETL để chuyển đổi dữ liệu và thực hiện các bước sau:
> 1. Lưu thông tin thô đã bóc tách vào DB bằng JPA Entity `IncidentReport` có chứa trường `notificationStatus` (gồm: `PENDING`, `SUCCESS`, `FAILED`, `NOT_REQUIRED`).
> 2. Nếu mức độ khẩn cấp là HIGH hoặc CRITICAL, kích hoạt `ConsoleAlertService` để phát log cảnh báo đặc biệt nổi bật.
> 3. Thiết kế chịu lỗi: Nếu `ConsoleAlertService` ném ngoại lệ (giả lập thiết bị phát bận), hệ thống KHÔNG được rollback giao dịch lưu sự cố mà vẫn phải lưu sự cố đó với trạng thái `FAILED` trong DB để kỹ thuật viên xử lý thủ công.
> Hãy viết đầy đủ mã nguồn Java và cung cấp thiết kế phân tách transaction/try-catch giải quyết vấn đề này nhé.

**AI Response:**
> Chào bạn, đây là giải pháp thiết kế toàn diện cùng mã nguồn tối ưu cho bài toán Hệ thống Chịu lỗi Cảnh báo sự cố khẩn cấp (Fault Tolerance Console Alert Workflow). Dưới đây là chi tiết kiến trúc và mã nguồn triển khai bằng Spring Boot kết hợp H2 database.

### 1. Sơ đồ thiết kế luồng xử lý dữ liệu (ASCII Flow Diagram)

```
                             +----------------------------+
                             | Raw Driver Message Text    |
                             +----------------------------+
                                            |
                                            v
                             +----------------------------+
                             |    IncidentETLService      |
                             |  (Extract Data via Regex)  |
                             +----------------------------+
                                            |
                                            v
                             +----------------------------+
                             |     [Phase 1 Commit]       |
                             | Save to DB (Status=PENDING)|
                             +----------------------------+
                                            |
                                            v
                                   [Is Severity >= HIGH?]
                                   /                    \
                                 YES                    NO
                                 /                        \
                                v                          v
                  +--------------------------+    +--------------------------+
                  |   ConsoleAlertService    |    | Set Status: NOT_REQUIRED |
                  | (Execute Alert Emission) |    | Save final state DB      |
                  +--------------------------+    +--------------------------+
                   /                        \
              (Success)                 (Failure/Timeout)
                 /                            \
                v                              v
  +--------------------------+    +--------------------------+
  | Set Status: SUCCESS      |    | [CATCH & ISOLATE EXCP]   |
  | Update final state DB    |    | Set Status: FAILED       |
  +--------------------------+    | Update final state DB    |
                                  +--------------------------+
```

### 2. Thiết kế giải pháp chịu lỗi (Fault Tolerance Architecture)

Để đảm bảo việc phát thông báo lỗi ra thiết bị ngoại vi hoặc console ngoài không gây nghẽn hoặc rollback thông tin chính của sự cố trong DB, giải pháp của chúng tôi áp dụng 2 nguyên tắc cốt lõi:
- **Phân tách các pha Transaction (Propagation.REQUIRES_NEW):** Phương thức lưu pha 1 (`saveInitialIncident`) được đặt trong một transaction riêng biệt và hoàn tất việc ghi xuống DB trước khi chuyển tiếp sang kích hoạt cảnh báo. 
- **Try-Catch Isolate Block:** Toàn bộ tiến trình gọi đến `ConsoleAlertService` được bao bọc hoàn toàn bên trong khối `try-catch`. Nếu có ngoại lệ ném ra từ đầu thu nhận tín hiệu cảnh báo, luồng nghiệp vụ sẽ nhảy vào khối catch, đánh dấu trạng thái `FAILED` và cập nhật lại bản ghi, đồng thời ghi nhận lỗi thông báo một cách chi tiết mà không làm sập tiến trình ETL.

---

## Phần 3: Minh chứng chạy thực tế (Console Execution Log)

Dưới đây là log chạy thực tế xuất ra từ bảng điều khiển ứng dụng Spring Boot minh họa cả 2 trường hợp thử nghiệm:

### Trường hợp 1: Phát thông báo khẩn cấp thành công
```text
2023-11-20 14:00:01 [main] INFO  c.e.l.service.IncidentETLService - Starting ETL Process for incoming message: "ORDER: ORD-99382 | PLATE: 51A-98765 | URGENCY: HIGH | DESC: Brake failure warning light active on route."
2023-11-20 14:00:01 [main] INFO  c.e.l.service.IncidentETLService - DB Saved Phase 1: Incident record written under ID [1], status [PENDING]
2023-11-20 14:00:01 [main] INFO  c.e.l.service.IncidentETLService - Incident severity detected as [HIGH]. Activating Console Alert mechanism...
2023-11-20 14:00:01 [main] ERROR c.e.l.service.ConsoleAlertService - 
================================================================================
!! EMERGENCY RED ALERT - HIGH URGENCY INCIDENT DETECTED !!
================================================================================
  Order Reference Code : ORD-99382
  Truck License Plate  : 51A-98765
  Urgency Severity     : HIGH
  Reported Description : Brake failure warning light active on route.
  Occurrence Timestamp : 2023-11-20T14:00:01.124560
================================================================================
ACTION REQUIRED: Warehouse Supervisors, please coordinate immediate intervention!
================================================================================
2023-11-20 14:00:01 [main] INFO  c.e.l.service.IncidentETLService - Alert emitted successfully. Updating report status to [SUCCESS].
2023-11-20 14:00:01 [main] INFO  c.e.l.service.IncidentETLService - DB Saved Phase 2: Updated incident record ID [1] status to [SUCCESS]
```

### Trường hợp 2: Phát thông báo thất bại (Giả lập lỗi phát sóng), sự cố vẫn lưu thành công với trạng thái FAILED
```text
2023-11-20 14:00:02 [main] INFO  c.e.l.service.IncidentETLService - Starting ETL Process for incoming message: "ORDER: ORD-11029 | PLATE: 29C-55432 | URGENCY: CRITICAL | DESC: Engine overheat smoke visible, driver parked on highway shoulder."
2023-11-20 14:00:02 [main] INFO  c.e.l.service.IncidentETLService - DB Saved Phase 1: Incident record written under ID [2], status [PENDING]
2023-11-20 14:00:02 [main] INFO  c.e.l.service.IncidentETLService - Incident severity detected as [CRITICAL]. Activating Console Alert mechanism...
2023-11-20 14:00:02 [main] WARN  c.e.l.service.ConsoleAlertService - [SYSTEM-WARN] Simulated outage inside ConsoleAlertService. Alert mechanism is busy/unavailable!
2023-11-20 14:00:02 [main] ERROR c.e.l.service.IncidentETLService - FAULT TOLERANCE ACTIVATED: Failed to deliver critical alert. Error details: ConsoleAlertService Connection Timeout - Peripheral alert device unreachable.
2023-11-20 14:00:02 [main] INFO  c.e.l.service.IncidentETLService - DB Saved Phase 2: Updated incident record ID [2] status to [FAILED]
```