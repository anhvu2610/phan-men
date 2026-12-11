# Tổng quan kỹ thuật hệ thống Bếp & Bàn

Tài liệu này mô tả cấu trúc kỹ thuật đang có trong source: một web BFF và ba service nghiệp vụ độc lập cho thực đơn, bàn và đơn hàng. Đây là MVP phục vụ nhân viên nhà hàng; thanh toán thẻ, ETA bếp và đánh giá hiện ở mức mô phỏng/ước lượng, chưa phải tích hợp vận hành production.

## 1. Phạm vi và đối tượng sử dụng

- **Nhân viên phục vụ/thu ngân:** xem bàn và thực đơn, tạo đơn nhiều món, mở chi tiết và hóa đơn, cập nhật trạng thái bàn/đơn.
- **Nhân viên bếp:** xem hàng đợi đơn FIFO, theo dõi thời gian chuẩn bị ước tính, chuyển đơn qua các trạng thái.
- **Khách:** chưa có portal/tài khoản riêng; đánh giá được nhập qua form theo mã đơn sau khi đơn đã phục vụ.

Hệ thống không quản lý tồn kho, đặt chỗ theo lịch, hồ sơ khách hàng, thu tiền thật, hóa đơn thuế, phân quyền hoặc thông báo bếp.

## 2. Cấu trúc repository

| Thư mục | Vai trò |
|---|---|
| `menu-service/` | REST API, domain menu, persistence và migration |
| `table-service/` | REST API, trạng thái bàn, persistence và migration |
| `order-service/` | REST API, đơn/dòng món/đánh giá, queue và gọi menu service |
| `web-client/` | Spring MVC BFF, REST clients, Thymeleaf views và CSS |
| `infra/postgres/` | SQL khởi tạo ba database logic |
| `docs/architecture/` | Tài liệu tổng quan kỹ thuật |
| `.github/modernize/assessment/engines/facts/` | Tài liệu chi tiết về nghiệp vụ, API, dữ liệu và cấu hình |

## 3. Kiến trúc runtime và ranh giới service

| Thành phần | Port mặc định | Sở hữu dữ liệu | Trách nhiệm |
|---|---:|---|---|
| `web-client` | 8080 | Không | Render HTML; gọi menu, table, order API qua HTTP |
| `menu-service` | 8081 | `menu_items` | Danh mục món và giá có thẩm quyền |
| `table-service` | 8082 | `restaurant_tables` | Mã bàn, số chỗ, trạng thái |
| `order-service` | 8083 | `orders`, `order_items`, `order_reviews` | Lưu đơn, bếp, thanh toán mô phỏng, đánh giá |

Mỗi backend là một Spring Boot application độc lập, có database logic riêng và migration riêng. Local Compose dùng một PostgreSQL instance chứa ba database. Không dùng chung schema/entity persistence giữa các service; không service nào truy cập database service khác.

Luồng gọi chính:

1. Browser → web client: HTML GET/POST.
2. Web client → menu/table/order: REST đồng bộ; dashboard gọi cả ba backend.
3. Order service → menu service: GET từng món để xác thực món, lấy giá và thời gian chuẩn bị.
4. Backend → database thuộc quyền sở hữu: JPA/Hibernate + Flyway.

Không có API gateway độc lập, service discovery, async broker, retry/circuit breaker hay distributed transaction. Sơ đồ component nằm tại [architecture-diagram.md](../../.github/modernize/assessment/engines/facts/architecture-diagram.md).

## 4. Quy trình tạo đơn và dữ liệu đơn

1. Web client tải món đang bán, bàn và queue.
2. Nhân viên chọn bàn, một hay nhiều món, số lượng, phương thức thanh toán.
3. Web form yêu cầu có ít nhất một món; API order validate body.
4. Order service đọc từng món từ menu service. Không nhận giá từ browser.
5. Tên, giá và thời gian chuẩn bị được chụp vào từng `OrderItem`. Tổng tiền là tổng `unitPrice × quantity`.
6. Order service lưu aggregate trong transaction database của order rồi trả `OrderResponse`.
7. Trang chi tiết/hóa đơn dùng dữ liệu snapshot; hóa đơn được in từ browser, không phải hóa đơn điện tử.

`tableId` không được kiểm chứng với table service ở lúc tạo đơn. Trạng thái bàn không tự chuyển khi tạo/hoàn thành đơn; nhân viên cập nhật riêng. Không có transaction xuyên menu/order/table.

## 5. Queue bếp, thời gian dự kiến và vòng đời đơn

Vòng đời hợp lệ:

`CREATED → PREPARING → READY → SERVED → COMPLETED`

Chỉ cho phép chuyển tới trạng thái kế tiếp; chuyển trạng thái khác trả `409 Conflict`. Khi bắt đầu `PREPARING`, hệ thống lưu `startedAt`.

- Thời gian chuẩn bị của một dòng = thời gian món × số lượng.
- ETA dự kiến là tổng thời gian còn lại của các đơn đang trước/sát vị trí FIFO.
- Queue sắp theo `createdAt`, sau đó `id`; không có nút cấu hình ưu tiên.
- `READY` vẫn được API queue trả để theo dõi nhưng không tính thành vị trí đang chế biến.
- ETA không mô hình hóa nhiều bếp, năng lực song song, thời gian chờ/gián đoạn; chỉ là ước tính cộng tuyến tính.

## 6. Thanh toán và đánh giá

- `CASH` tạo đơn có `paymentStatus=PENDING`; không có API xác nhận đã thu tiền.
- `DEMO_CARD` trả `SUCCEEDED` bằng processor mô phỏng; không gọi cổng thanh toán và không xử lý dữ liệu thẻ.
- Đánh giá chỉ được gửi với đơn `SERVED` hoặc `COMPLETED`, một bản ghi cho mỗi đơn, điểm từ 1 đến 5.
- Tên khách và nhận xét tùy chọn; chưa có xác thực danh tính người gửi.

Trong order service, `PaymentProcessorResolver` chọn `PaymentProcessorFactory` theo enum phương thức thanh toán. Đây là điểm mở rộng adapter; hiện chỉ có factory tiền mặt và demo card.

## 7. API và xử lý lỗi

REST API được version bằng `/api/v1`; request/response tách khỏi JPA entities và dùng Java records. Lỗi nghiệp vụ REST trả Problem Detail:

| Status | Ý nghĩa chính |
|---:|---|
| 400 | Request/validation không hợp lệ |
| 404 | Không tìm thấy món, bàn hoặc đơn |
| 409 | Chuyển trạng thái sai thứ tự hoặc đánh giá không được phép/trùng |
| 422 | Món không còn bán |
| 503 | Order service không thể liên hệ menu service |

Web client chuyển lỗi downstream thành trang thông báo; không có dữ liệu giả khi backend thật mất kết nối. Profile `demo` là lựa chọn tách riêng dùng dữ liệu trong bộ nhớ, không phải fallback.

Danh mục đầy đủ request/response, route, mã lỗi và endpoint actuator xem ở [api-service-contracts.md](../../.github/modernize/assessment/engines/facts/api-service-contracts.md).

## 8. Persistence, migrations và transaction

- PostgreSQL là cơ sở dữ liệu local/dev/prod; H2 in-memory dùng cho test và hướng dẫn chạy không Docker.
- Hibernate `ddl-auto=validate`; Flyway migrations là nguồn sự thật schema.
- Migrations hiện tại: menu V1–V2; table V1; order V1–V2.
- Order chỉ có foreign key nội bộ giữa `orders` và `order_items`; `order_reviews` tham chiếu order. ID món/bàn là tham chiếu logic, không phải FK cross-database.
- Snapshot món/giá giữ tính nhất quán hóa đơn sau khi menu thay đổi.
- Truy vấn đơn dùng EntityGraph để lấy dòng món cùng đơn; quan hệ JPA collection lazy; open-in-view tắt.
- Transaction ghi order/review thuộc order service; đổi trạng thái bàn thuộc table service.

ER diagram, thuộc tính, repository và ownership đầy đủ ở [data-architecture.md](../../.github/modernize/assessment/engines/facts/data-architecture.md).

## 9. Cấu hình và profile

- `dev`: PostgreSQL trên localhost; cần database có trước khi service khởi động.
- `prod`: PostgreSQL URL/user/password và internal service URLs lấy từ environment.
- `test`: H2 in-memory cho ba backend; dữ liệu mất khi JVM dừng.
- `demo`: riêng web client, dữ liệu menu/bàn/đơn trong bộ nhớ.
- `SERVER_PORT` có thể override port; các URL service có thể cấu hình qua environment.
- Docker Compose chỉ chạy PostgreSQL, không chạy bốn ứng dụng.

Danh sách property, nguồn cấu hình, secrets, phiên bản và startup dependencies tại [configuration-inventory.md](../../.github/modernize/assessment/engines/facts/configuration-inventory.md).

## 10. Chạy local và kiểm thử

Cần Java 25 và Maven Wrapper. Có thể chạy PostgreSQL bằng Docker Compose:

```powershell
docker compose up -d db
```

Mở terminal riêng, chạy từng module từ root repository:

```powershell
Set-Location menu-service
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'
```

Lặp lại với `table-service`, `order-service`, rồi `web-client`. Menu nên sẵn sàng trước khi tạo đơn; mở web tại `http://localhost:8080`.

Nếu không có Docker, ba backend dùng H2 test profile:

```powershell
Set-Location menu-service
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=test' '-Dspring-boot.run.useTestClasspath=true'
```

Lặp lại cho `table-service` và `order-service`; chạy web client với profile `dev`. Các lệnh đầy đủ có trong [README.md](../../README.md).

Chạy kiểm thử toàn reactor:

```powershell
.\mvnw.cmd clean verify
```

JaCoCo yêu cầu line coverage tối thiểu 80% cho từng bundle (trừ application entrypoint). Nếu môi trường JVM gây lỗi JaCoCo agent, chỉ dùng `-Djacoco.skip=true` để chẩn đoán test; lệnh đó không kiểm tra coverage gate.

## 11. Bảo mật và giới hạn triển khai

- Chưa cấu hình Spring Security, authentication, authorization, TLS, rate limiting hoặc audit trail.
- Profile `dev` nhận `DB_PASSWORD` từ environment; không lưu credential trong repository. Production cần cấp secrets qua secret store/environment an toàn.
- Review có tên và văn bản tùy chọn có thể chứa PII; chưa có masking hoặc mã hóa trường ở tầng ứng dụng.
- `DEMO_CARD` không lưu dữ liệu thẻ; không dùng thay cổng thanh toán thật.
- Chưa có retry/circuit breaker, timeout tùy chỉnh hoặc readiness orchestration giữa ứng dụng.
- Production cần tối thiểu bổ sung authn/authz, TLS, quản lý secret, timeout/retry có kiểm soát, giám sát, backup/restore và quy trình đồng bộ trạng thái bàn/đơn.

## 12. Tài liệu liên quan

- [Nghiệp vụ và quy tắc vận hành](../../.github/modernize/assessment/engines/facts/business-workflows.md)
- [Hợp đồng API và giao tiếp service](../../.github/modernize/assessment/engines/facts/api-service-contracts.md)
- [Mô hình dữ liệu và persistence](../../.github/modernize/assessment/engines/facts/data-architecture.md)
- [Cấu hình, profile và secrets](../../.github/modernize/assessment/engines/facts/configuration-inventory.md)
