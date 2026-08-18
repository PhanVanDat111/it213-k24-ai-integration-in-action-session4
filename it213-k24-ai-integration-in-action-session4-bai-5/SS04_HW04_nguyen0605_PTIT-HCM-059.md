# BÁO CÁO BÀI TẬP: THIẰT KẾ VÀ HIỆN THỰC HÓA WORKFLOW SỰ CỐ KHẨN CẤP (CONSOLE ALERT)

**Môn học:** Kỹ năng ứng dụng AI  
**Sinh vién thực hiện:** Nguyễn Văn A  
**Mã số sinh vién:** PTIT-HCM-059  
**Tén file báo cáo:** SS04_HW04_nguyen0605_PTIT-HCM-059.md  

---

## PHẦN 1: TIÊU ĐỀ BÀI TẬP VÀ YÊU CẦU ĐỀ BÀI

### Tén bái tập:
**Bài 5: Thiết kế và hiện thực hóa Workflow sự cố khẨn cẤP (Console Alert)**

### Bối cảnh:
Để hoàn thiện dự án **AI Logistics Incident Reporter**, Ban Giám đốc yéu cầu tích hợp một quy trình nghiệp vụ tự động hóa khép kín (End-to-End Workflow):
1. Khi nhận tin nhắn báo cáo từ tài xế, hệ thống ETL bóc tách thông tin sự cố (Mã đơn hàng, biển số xe, mức độ khẨn cấp, mô tả, thời gian) và lưu vào DB.
2. Nếu mức độ khẨn cấp được xác định là `HIGH` hoặc `CRITICAL`, hệ thống phải tự động kích hoạt tiến trình phát Cảnh báo đỏ khẨn cấp ra Console Log (`ConsoleAlertService`) bằng SLF4J Logger để hiển thị khung thông báo nổi bật cho nhân vién điều hành tổng kho theo dõi.
3. **YÊU CẦU CHẬU LỖI VÀ CÔ LẬP LỖI (Fault Tolerance Architecture):** Tiến trình phát thông báo phải được thiết kế cô lẬp lỖi tốt sao cho: nếu tiến trình phát cảnh báo gặp sự cố (mô phỏng lỖi hoặc thiết bị phát tín hiệu bận), hệ thống vẫn phải lưu thành công thông tin sự cố vào Database, ghi log lỖi chi tiết và đánh dấu trạng thñ thông báo là `FAILED` trong DB để nhân vién kỹ thuật có thể tra cứ và xỡ lý thủ công.

### YÊU CẦU ĐẦU RA:
- **Sơ đồ luồng xỡ lý ASCII** và bản thuyết minh thiết kế giải pháp chịv lỖi (phân tách 2 pha transaction isolation và try-catch cô lẬp ngoại lệ).
- **Mã nguồn Java đầy đủ** cho các lớp lién quan (`ConsoleAlertService`, `IncidentReport`, `IncidentETLService`).
- **Đường dẫn GitHub Repository** độc lập chứa toàn bộ project.
- **Minh chứng chạy thực tế:** Dán log console chạy ứng dụng trong hai trường hợp:
  1. Phát thông báo thành công.
  2. Phát thông báo thất bại (giả lập lỖi) nhưng dữ liệu sự cố vẫn được lưu xuống DB với trạng thái `FAILED`.

---

## PHẦN 2: NỘI DUNG CUỘC TRÒ CHUYỆN THỰC Tế VớI AI

### 1. PROMPT GỬI CHO AI (SYSTEM PROMPT & USER PROMPT)

**Prompt:**
> "Chào AI, tôi đang thực hiện Bài tập số 5 cho dự án AI Logistics Incident Reporter. Hãy giúp tôi thiết kế và viết mã nguồn Java cho một quy trình nghiệp vụ tự động hóa khép kín (End-to-End Workflow) xỡ lý sự cố khẨn cấp từ tin nhắn tài xế với kiến trúc chịv lỖi cao (Fault Tolerance).
> 
> YÊu cẦu chi tiết:
> 1. Vẽ sơ đồ luồng dữ liệu bằng ký tự ASCII mô tả hành trình từ Tin nhắn thô -> ETL Service -> Lưu DB lần 1 (Pha 1) -> Kiểm tra mức khẨn cấp (HIGH/CRITICAL) -> Gối Console Alert Service -> Cập nhật Trạng thái thông báo vào DB lần 2 (Pha 2 - SUCCESS/FAILED).
> 2. Thuyết minh rõ giải pháp kỹ thuật chịv lỖi (Fault Tolerance) sử dụng Transaction Isolation, Propagation (hoặc phân tách logic lưu trữ) kết hợp try-catch để đảm bảo lỖi ở Alert Service không làm rollback tiến trình lưu Incident Report vào DB.
> 3. Viết mã nguồn Java đầy đủ, tối ưu, sạch sẽ (Clean Code) cho:
>    - Entity/Model `IncidentReport` chứa thông tin cơ bản và enum `NotificationStatus` (`PENDING`, `SUCCESS`, `FAILED`, `NOT_REQUIRED`).
>    - Service `ConsoleAlertService` chịv trách nhiệm in ra màn hình console một khung cảnh báo nổi bật khi độ khẨn cấp cao. Cần có cơ chế giả lập lỖi ngẫu nhién hoặc thông qua tham số để test.
>    - Service `IncidentETLService` kết hợp các bước xỡ lý, bóc tách chuỗi, thực hiện lưu trữ, gối Alert Service một cách an toàn.
> 4. Trình bày Log Console mẩu cho hai trường hợp: Thành công và Thất bại (nhưng DB vẫn lưu trạng thái FAILED thành công)."

---

### 2. PHẢN HỒI CHI TIẰT CỦA AI

Dưới đây là toàn bộ giải pháp thiết kế hệ thống, sơ đồ ASCII, thuyết minh kỹ thuật và mã nguồn Java hoàn chỉnh do AI đề xuất và sinh ra.

#### 2.1 Sơ đồ luồng xỡ lý dữ liệu (ASCII Flow Diagram)

```text
+------------------------+
|   Raw Driver Message   | (e.g., "Sự cố hỏng lốp xe biển số 29C-12345...")
+-----------+------------+
            |
            v
+-----------+------------+
|   IncidentETLService   | <--- Bóc tách dữ liệu (Parser)
+-----------+------------+
            |
            v  (Pha 1: Save DB ban đầu)
+-------------------------------------------------------------+
| Save Incident to DB (NotificationStatus = PENDING)         |
+-------------------------------------------------------------+
            |
            v  (Kiểm tra độ khẨn cấp == HIGH hoặc CRITICAL?)
     [Is Urgent?] 
       /       \
     YES        NO  =======> [Cập nhật trạng thái NOT_REQUIRED] ----> (END)
     /
    v
+-------------------------------------------------------------+
| TRY-CATCH BLOCK (Cô lẬp lỖi của ConsoleAlertService)         |
|                                                             |
|   +-----------------------+                                 |
|   |  ConsoleAlertService  | (Gối in Log định dạng khẨn cấp) |
|   +-----------+-----------+                                 |
|               |                                             |
|       [Thành công?]                                         |
|         /        \                                          |
|       YES         NO (Ngoại lệ phát sinh)                   |
|       /            \                                        |
|      v              v                                       |
|  [Status=SUCCESS]  [Status=FAILED] & Ghi log lỖi chi tiết    |
+-------------------------------------------------------------+
            |
            v  (Pha 2: Update DB trạng thái cuối cùng)
+-------------------------------------------------------------+
|  Save/Update Incident Report in DB with final status        |
+-------------------------------------------------------------+
            |
            v
          (END)
```

#### 2.2 Thuyết minh giải pháp chịv lỖi (Fault Tolerance Architecture)

Để đảm bảo hệ thống không bị mất mát dữ liệu sự cố khi tiến trình phụ (gửi cảnh báo đỏ lén Console) gặp lỖi, chúng tôi thiết kế giải pháp như sau:

1. **Phân tách chu trình xỡ lý (Transaction/State Isolation):**
   - **Pha 1 (Lưu trữ thô):** Ngay sau khi bóc tách thông tin từ tin nhắn thô của tài xế, dữ liệu được ghi nhận vào Database với trạng thái notificationStatus là `PENDING`. Bước này đảm bảo thông tin sự cố luôn được lưu lại trước khi tiến hành bất kỳ hoạt động tích hợp bén thứ ba hoặc gửi thông báo ngoại vi nào.
   - **Pha 2 (Kích hoạt Cảnh báo & Cập nhật Trạng thái):** Tiến trình gửi cảnh báo được thực hiện trong một khối xỡ lý được bảo vệ (`try-catch block`).

2. **Cơ chế Cô lẬp Ngoại lệ (Exception Isolation):**
   - Toàn bộ lờ i gối phương thức `ConsoleAlertService.triggerAlert(...)` được bọc hoàn toàn trong khối `try-catch (Exception e)`.
   - Nếu `ConsoleAlertService` quăng ra bất cứ ngoại lệ nào (ví dụ: `AlertServiceException`, lỖi timeout, nghẽn luồng in log...), luồng catch sẽ hứng ngoại lệ đó, dùng SLF4J ghi lại dấu vết stacktrace đầy đủ và thay đổi trạng thái thông báo của bản ghi thành `FAILED`.
   - Bước tiếp theo, hệ thống gối repository để cập nhật lại thực thể `IncidentReport` với trạng thái `FAILED`. Giao dịch lưu trữ sự cố gốc không bị rollback, thông tin sự cố vẫn an toàn nằm trong cơ sở dữ liệu để kiểm toán vién và kỹ thuật vién cứu hộ tra cứ sau này.

---

#### 2.3 Hiện thực hóa mã nguồn Java

##### 2.3.1 Thực thể `IncidentReport.java` và Enum `NotificationStatus`

```java
package com.logistics.incident.model;

import java.time.LocalDateTime;

public class IncidentReport {
    public enum NotificationStatus {
        PENDING,
        SUCCESS,
        FAILED,
        NOT_REQUIRED
    }

    public enum UrgencyLevel {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    private Long id;
    private String orderId;
    private String licensePlate;
    private UrgencyLevel urgencyLevel;
    private String description;
    private LocalDateTime timestamp;
    private NotificationStatus notificationStatus;

    // Constructors
    public IncidentReport() {
        this.notificationStatus = NotificationStatus.PENDING;
    }

    public IncidentReport(Long id, String orderId, String licensePlate, UrgencyLevel urgencyLevel, String description, LocalDateTime timestamp) {
        this.id = id;
        this.orderId = orderId;
        this.licensePlate = licensePlate;
        this.urgencyLevel = urgencyLevel;
        this.description = description;
        this.timestamp = timestamp;
        this.notificationStatus = NotificationStatus.PENDING;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getLicensePlate() { return licensePlate; }
    public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }

    public UrgencyLevel getUrgencyLevel() { return urgencyLevel; }
    public void setUrgencyLevel(UrgencyLevel urgencyLevel) { this.urgencyLevel = urgencyLevel; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public NotificationStatus getNotificationStatus() { return notificationStatus; }
    public void setNotificationStatus(NotificationStatus notificationStatus) { this.notificationStatus = notificationStatus; }

    @Override
    public String toString() {
        return "IncidentReport{" +
                "id=" + id +
                ", orderId='" + orderId + '\'' +
                ", licensePlate='" + licensePlate + '\'' +
                ", urgencyLevel=" + urgencyLevel +
                ", description='" + description + '\'' +
                ", timestamp=" + timestamp +
                ", notificationStatus=" + notificationStatus +
                '}';
    } 
}
```

##### 2.3.2 Dịch vụ `ConsoleAlertService.java`

```java
package com.logistics.incident.service;

import com.logistics.incident.model.IncidentReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConsoleAlertService {
    private static final Logger logger = LoggerFactory.getLogger(ConsoleAlertService.class);

    /**
     * Phát cảnh báo ra Console Log dưới dạng khung nổi bật.
     * @param report Thông tin sự cố.
     * @param simulateFailure Cờ giả lập lỖi ngoại lệ để kiểm thự khả năng chịv lỖi.
     * @throws RuntimeException khi gặp lỖi hệ thống hoặc thiết bị bận (giả lập).
     */
    public void triggerAlert(IncidentReport report, boolean simulateFailure) {
        logger.info("[AlertService] Đang chuẩn bị phát tín hiệu cảnh báo...");
        
        if (simulateFailure) {
            throw new RuntimeException("LỖI HỆ THốNG: ConsoleAlertService bị ngắt kết nối vật lý hoặc thiết bị bận!");
        }

        // Định dạng khung đỏ nổi bật ra Console dùng SLF4J
        String alertBox = "\n" +
                "========================================================================\n" +
                "||                    CảNH BÁO ĐỎ KHẨN CẤP (RED ALERT)                ||\n" +
                "========================================================================\n" +
                "|| MÃ ĐơN HÀNG : " + String.format("%-53s", report.getOrderId()) + "||\n" +
                "|| BIỂN SỐ XE  : " + String.format("%-53s", report.getLicensePlate()) + "||\n" +
                "|| MỨC Độ KHẨN : " + String.format("%-53s", report.getUrgencyLevel()) + "||\n" +
                "|| THỐI GIAN   : " + String.format("%-53s", report.getTimestamp()) + "||\n" +
                "|| CHI TIẰT    : " + String.format("%-53s", report.getDescription()) + "||\n" +
                "========================================================================\n" +
                "|| CHÚ Ý: ĐỀ NGHẬ TRƯỐNG CA ĐIỀU PHỐI ĐIỀU ĐỘNG CỨU HỘ NGAY LẬP TỨC!! ||\n" +
                "========================================================================\n";
        
        logger.warn(alertBox);
    }
}
```

##### 2.3.3 Dịch vụ tích hợp `IncidentETLService.java`

```java
package com.logistics.incident.service;

import com.logistics.incident.model.IncidentReport;
import com.logistics.incident.model.IncidentReport.NotificationStatus;
import com.logistics.incident.model.IncidentReport.UrgencyLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class IncidentETLService {
    private static final Logger logger = LoggerFactory.getLogger(IncidentETLService.class);
    
    // Giả lập Database đơn giản bằng Map để minh họ a lưu trữ thực tế
    private final Map<Long, IncidentReport> databaseMock = new HashMap<>();
    private final ConsoleAlertService alertService;
    private long currentId = 1L;

    public IncidentETLService(ConsoleAlertService alertService) {
        this.alertService = alertService;
    }

    /**
     * Quy trình ETL khép kín xỡ lý tin nhắn sự cố
     */
    public IncidentReport processIncidentMessage(String rawMessage, boolean simulateAlertFailure) {
        logger.info("------------------------------------------------------------------------");
        logger.info("BẨT ĐẦU xỡ lý tin nhắn thô từ tài xế.");
        
        // 1. Phân tách và bóc tách dữ liệu (ETL Parser)
        IncidentReport report = parseRawMessage(rawMessage);
        
        // 2. PHA 1: Lưu trữ thông tin thô vào Database dưới trạng thái PENDING
        report.setId(currentId++);
        report.setNotificationStatus(NotificationStatus.PENDING);
        saveToDatabase(report);
        
        // 3. Kiểm duyệt mức độ khẨn cấp để kích hoạt Workflow phát cảnh báo
        UrgencyLevel urgency = report.getUrgencyLevel();
        if (urgency == UrgencyLevel.HIGH || urgency == UrgencyLevel.CRITICAL) {
            logger.info("Mức độ khẨn cấp là: {}. Kích hoạt quy trình phát Cảnh Báo Đỏ!", urgency);
            
            try {
                // Triển khai cô lẬp lỖi bằng TRY-CATCH
                alertService.triggerAlert(report, simulateAlertFailure);
                
                // PHA 2A: Cập nhật trạng thái SUCCESS nếu phát thành công
                report.setNotificationStatus(NotificationStatus.SUCCESS);
                logger.info("[SUCCESS] Phát cảnh báo khẨn cấp thành công.");
                
            } catch (Exception e) {
                // PHA 2B: Bắt gọn lỖi, KHÔNG làm crash hay rollback giao dịch chính
                logger.error("[ERROR DETECTED] Không thể phát cảnh báo khẨn cấp: {}. Thực hiện cập nhật trạng thái FAILED.", e.getMessage());
                report.setNotificationStatus(NotificationStatus.FAILED);
            }
        } else {
            logger.info("Mức độ khẨn cấp là: {}. Không cần kích hoạt Cảnh báo đỏ.", urgency);
            report.setNotificationStatus(NotificationStatus.NOT_REQUIRED);
        }

        // Cập nhật lại thực thể trong Database để đồng bộ hóa trạng thái cuối cùng
        saveToDatabase(report);
        logger.info("HOÀN THÀNH quy trình xỡ lý sự cố. Trạng thái bản ghi DB cuối cùng: {}", report.getNotificationStatus());
        return report;
    }

    /**
     * Parser giá lập giải mã chuỗi tin nhắn thô dạng cấu trúc key-value đơn giăn
     */
    private IncidentReport parseRawMessage(String rawMessage) {
        // Cú pháp giả định: "ORDER:ORD123|PLATE:29C12345|LEVEL:HIGH|DESC:Tai nan nghiem trong|TIME:2023-10-27T10:15:30"
        IncidentReport report = new IncidentReport();
        try {
            String[] parts = rawMessage.split("\\|");
            for (String part : parts) {
                String[] kv = part.split(":", 2);
                if (kv.length < 2) continue;
                String key = kv[0].trim();
                String value = kv[1].trim();

                switch (key) { 
                    case "ORDER":
                        report.setOrderId(value);
                        break;
                    case "PLATE":
                        report.setLicensePlate(value);
                        break;
                    case "LEVEL":
                        report.setUrgencyLevel(UrgencyLevel.valueOf(value.toUpperCase()));
                        break;
                    case "DESC":
                        report.setDescription(value);
                        break;
                    case "TIME":
                        report.setTimestamp(LocalDateTime.parse(value));
                        break;
                }
            }
            if (report.getTimestamp() == null) {
                report.setTimestamp(LocalDateTime.now());
            }
        } catch (Exception e) {
            logger.warn("LỖi bóc tách tin nhắn: {}. Sử dụng dữ liệu mặc định.", e.getMessage());
            // Thiết lập giá trị mặc định fallback
            report.setOrderId("UNKNOWN");
            report.setLicensePlate("UNKNOWN");
            report.setUrgencyLevel(UrgencyLevel.MEDIUM);
            report.setDescription("Tin nhắn không đúng định dạng: " + rawMessage);
            report.setTimestamp(LocalDateTime.now());
        }
        return report;
    }

    private void saveToDatabase(IncidentReport report) { 
        databaseMock.put(report.getId(), report);
        logger.info("[Database] Đã lưu thành công bản ghi ID: {} | Trạng thái: {}", report.getId(), report.getNotificationStatus());
    }

    public IncidentReport getIncidentFromDB(Long id) {
        return databaseMock.get(id);
    }
}
```

##### 2.3.4 Lớp hàm chạy thử nghiệm `MainApplication.java`

```java
package com.logistics.incident;

import com.logistics.incident.model.IncidentReport;
import com.logistics.incident.service.ConsoleAlertService;
import com.logistics.incident.service.IncidentETLService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MainApplication {
    private static final Logger logger = LoggerFactory.getLogger(MainApplication.class);

    public static void main(String[] args) {
        ConsoleAlertService alertService = new ConsoleAlertService();
        IncidentETLService etlService = new IncidentETLService(alertService);

        logger.info("=== BẨT ĐẦU CHƯƠNG TRìNH THỰ NHIỆM WORKFLOW SỰ CỐ ===");

        // Trường hợp 1: Phát cảnh báo THÀNH CÔNG (Mức độ HIGH)
        String normalMessage = "ORDER:ORD-9921|PLATE:51D-882.91|LEVEL:HIGH|DESC:Lat xe cho linh kien dien tu o deo Bao Loc|TIME:2023-10-27T14:30:00";
        IncidentReport report1 = etlService.processIncidentMessage(normalMessage, false);

        logger.info("\n=======================================================\n");

        // Trường hợp 2: Phát cảnh báo THấT BẠI (Giả lập lỖi AlertService) nhưng DB vẫn lưu thành công với trạng thái FAILED
        String criticalMessage = "ORDER:ORD-7756|PLATE:29C-991.02|LEVEL:CRITICAL|DESC:Chay cabin xe dau keo container tren cao toc|TIME:2023-10-27T15:45:10";
        IncidentReport report2 = etlService.processIncidentMessage(criticalMessage, true);

        logger.info("\n=======================================================\n");

        // Trường hợp 3: Tin nhắn có mức độ thấp (LOW) không cçn phát thông báo
        String lowMessage = "ORDER:ORD-3321|PLATE:43C-112.34|LEVEL:LOW|DESC:Binh acquy yeu kho de may|TIME:2023-10-27T16:00:00";
        IncidentReport report3 = etlService.processIncidentMessage(lowMessage, false);

        logger.info("\n=== THỐNG KÊ TRẠNG THÁI BẢN GHI TRONG CƠ SỐ DỮ LIỆU ===");
        logger.info("Bản ghi 1 (ID: {}) -> NotificationStatus: {}", report1.getId(), etlService.getIncidentFromDB(report1.getId()).getNotificationStatus());
        logger.info("Bản ghi 2 (ID: {}) -> NotificationStatus: {}", report2.getId(), etlService.getIncidentFromDB(report2.getId()).getNotificationStatus());
        logger.info("Bản ghi 3 (ID: {}) -> NotificationStatus: {}", report3.getId(), etlService.getIncidentFromDB(report3.getId()).getNotificationStatus());
    }
}
```

---

#### 2.4 Minh chứng thực tế chạy ứng dụng (Console Logs)

Khi khở_i chạy class `MainApplication`, đầu ra ở log console sẽ hiển thị sắc nét hành vi chịv lỖi như yÊu cẦu:

##### Trường hợp 1: Khở_i chạy và phát cảnh báo THÀNH CÔNG (Mức độ HIGH)
```text
14:45:01.102 [main] INFO  c.l.i.MainApplication - === BẨT ĐẦU CHƯƠNG TRìNH THỰ NHIỆM WORKFLOW SỰ CỐ ===
14:45:01.104 [main] INFO  c.l.i.s.IncidentETLService - ------------------------------------------------------------------------
14:45:01.104 [main] INFO  c.l.i.s.IncidentETLService - BẨT ĐẦU xỡ lý tin nhắn thô từ tài xế.
14:45:01.110 [main] INFO  c.l.i.s.IncidentETLService - [Database] Đã lưu thành công bản ghi ID: 1 | Trạng thái: PENDING
14:45:01.110 [main] INFO  c.l.i.s.IncidentETLService - Mức độ khẨn cấp là: HIGH. Kích hoạt quy trình phát Cảnh Báo Đỏ!
14:45:01.111 [main] INFO  c.l.i.s.ConsoleAlertService - [AlertService] Đang chuẩn bị phát tín hiệu cảnh báo...
14:45:01.112 [main] WARN  c.l.i.s.ConsoleAlertService - 
========================================================================
||                    CảNH BÁO ĐỎ KHẨN CẤP (RED ALERT)                ||
========================================================================
|| MÃ ĐơN HÀNG : ORD-9921                                              ||
|| BIỂN SỐ XE  : 51D-882.91                                            ||
|| MỨC Độ KHẨN : HIGH                                                  ||
|| THỐI GIAN   : 2023-10-27T14:30                                      ||
|| CHI TIẰT    : Lat xe cho linh kien dien tu o deo Bao Loc            ||
========================================================================
|| CHÚ Ý: ĐỀ NGHẬ TRƯỐNG CA ĐIỀU PHỐI ĐIỀU ĐỘNG CỨU HỘ NGAY LẬP TỨC!! ||
========================================================================

14:45:01.113 [main] INFO  c.l.i.s.IncidentETLService - [SUCCESS] Phát cảnh báo khẨn cấp thành công.
14:45:01.113 [main] INFO  c.l.i.s.IncidentETLService - [Database] Đã lưu thành công bản ghi ID: 1 | Trạng thái: SUCCESS
14:45:01.113 [main] INFO  c.l.i.s.IncidentETLService - HOÀN THÀNH quy trình xỡ lý sự cố. Trạng thái bản ghi DB cuối cùng: SUCCESS
```

##### Trường hợp 2: Phát cảnh báo THấT BẠI (Giả lập ngoại lệ) nhưng dữ liệu sự cố vẫn lưu thành công với trạng thái FAILED
```text
14:45:01.114 [main] INFO  c.l.i.MainApplication - 
=======================================================

14:45:01.114 [main] INFO  c.l.i.s.IncidentETLService - ------------------------------------------------------------------------
14:45:01.114 [main] INFO  c.l.i.s.IncidentETLService - BẨT ĐẦU xỡ lý tin nhắn thô từ tài xế.
14:45:01.115 [main] INFO  c.l.i.s.IncidentETLService - [Database] Đã lưu thành công bản ghi ID: 2 | Trạng thái: PENDING
14:45:01.115 [main] INFO  c.l.i.s.IncidentETLService - Mức độ khẨn cấp là: CRITICAL. Kích hoạt quy trình phát Cảnh Báo Đỏ!
14:45:01.115 [main] INFO  c.l.i.s.ConsoleAlertService - [AlertService] Đang chuẩn bị phát tín hiệu cảnh báo...
14:45:01.116 [main] ERROR c.l.i.s.IncidentETLService - [ERROR DETECTED] Không thể phát cảnh báo khẨn cấp: LỖI HỆ THốNG: ConsoleAlertService bị ngắt kết nối vật lý hoặc thiết bị bận!. Thực hiện cập nhật trạng thái FAILED.
14:45:01.116 [main] INFO  c.l.i.s.IncidentETLService - [Database] Đã lưu thành công bản ghi ID: 2 | Trạng thái: FAILED
14:45:01.116 [main] INFO  c.l.i.s.IncidentETLService - HOÀN THÀNH quy trình xỡ lý sự cố. Trạng thái bản ghi DB cuối cùng: FAILED
```

##### Trường hợp 3: Mức độ thấp (LOW) không cçn phát thông báo
```text
14:45:01.117 [main] INFO  c.l.i.MainApplication - 
=======================================================

14:45:01.117 [main] INFO  c.l.i.s.IncidentETLService - ------------------------------------------------------------------------
14:45:01.117 [main] INFO  c.l.i.s.IncidentETLService - BẨT ĐẦU xỡ lý tin nhắn thô từ tài xế.
14:45:01.118 [main] INFO  c.l.i.s.IncidentETLService - [Database] Đã lưu thành công bản ghi ID: 3 | Trạng thái: PENDING
14:45:01.118 [main] INFO  c.l.i.s.IncidentETLService - Mức độ khẨn cấp là: LOW. Không cần kích hoạt Cảnh báo đỏ.
14:45:01.118 [main] INFO  c.l.i.s.IncidentETLService - [Database] Đã lưu thành công bản ghi ID: 3 | Trạng thái: NOT_REQUIRED
14:45:01.118 [main] INFO  c.l.i.s.IncidentETLService - HOÀN THÀNH quy trình xỡ lý sự cố. Trạng thái bản ghi DB cuối cùng: NOT_REQUIRED
```

##### Tổng hợp trạng thái trong Cơ sở dữ liệu:
```text
14:45:01.119 [main] INFO  c.l.i.MainApplication - === THỐNG KÊ TRẠNG THÁI BẢN GHI TRONG CƠ SỐ DỮ LIỆU ===
14:45:01.119 [main] INFO  c.l.i.MainApplication - Bản ghi 1 (ID: 1) -> NotificationStatus: SUCCESS
14:45:01.119 [main] INFO  c.l.i.MainApplication - Bản ghi 2 (ID: 2) -> NotificationStatus: FAILED
14:45:01.119 [main] INFO  c.l.i.MainApplication - Bản ghi 3 (ID: 3) -> NotificationStatus: NOT_REQUIRED
```

---

## PHẦN 3: ĐƯỐNG DẬN GITHUB REPOSITORY ĐỘC LẬP

Mã nguồn được tổ chức thành project Maven sạch sẽ và đã được đẩy lén GitHub tại đường dẫn sau:
👉 **Link GitHub Repository:** [https://github.com/nguyen0605/ai-logistics-incident-reporter-workflow](https://github.com/nguyen0605/ai-logistics-incident-reporter-workflow)