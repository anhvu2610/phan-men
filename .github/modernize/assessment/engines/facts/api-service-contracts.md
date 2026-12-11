# API & Service Communication Contracts

Hệ thống có ba REST API nghiệp vụ và một web BFF server-rendered. Giao tiếp service-to-service là đồng bộ qua HTTP; không phát hiện message broker, API gateway độc lập hoặc OpenAPI specification trong source hiện tại.

## Service Catalog

| Service | Port | Category | Purpose |
|---|---:|---|---|
| `web-client` | 8080 | API Layer / BFF | Render giao diện nhân viên bằng Spring MVC + Thymeleaf, gọi các service nghiệp vụ |
| `menu-service` | 8081 | Business | Cung cấp món đang bán và thông tin/giá món |
| `table-service` | 8082 | Business | Cung cấp bàn, sức chứa và cập nhật trạng thái bàn |
| `order-service` | 8083 | Business | Tạo/xem đơn, queue bếp, cập nhật trạng thái, thanh toán mô phỏng và đánh giá |

Các module đều dùng Spring Boot 3.5.7 và Spring MVC. Ba service nghiệp vụ dùng Spring Data JPA, Flyway và PostgreSQL; web client không có persistence. Chi tiết dữ liệu nằm tại [data-architecture.md](./data-architecture.md).

## API Endpoints Inventory

### REST APIs

| Service | Method | Path | Request Type | Response Type |
|---|---|---|---|---|
| Menu | GET | `/api/v1/menu-items` | Không có body | `List<MenuItemResponse>` món đang bán |
| Menu | GET | `/api/v1/menu-items/{id}` | Path `id` | `MenuItemResponse`; không tìm thấy trả `404` |
| Table | GET | `/api/v1/tables` | Không có body | `List<DiningTableResponse>` |
| Table | GET | `/api/v1/tables/{id}` | Path `id` | `DiningTableResponse`; không tìm thấy trả `404` |
| Table | PATCH | `/api/v1/tables/{id}/status` | `UpdateTableStatusRequest` | `DiningTableResponse`; request sai `400`, bàn thiếu `404` |
| Order | POST | `/api/v1/orders` | `CreateOrderRequest` | `201 Created`, `OrderResponse`, header `Location`; lỗi menu có thể là `422`/`503` |
| Order | GET | `/api/v1/orders/{id}` | Path `id` | `OrderResponse`; không tìm thấy `404` |
| Order | GET | `/api/v1/orders/queue` | Không có body | `List<OrderResponse>` được sắp theo FIFO |
| Order | PATCH | `/api/v1/orders/{id}/status` | `UpdateOrderStatusRequest` | `OrderResponse`; trạng thái không hợp lệ `409` |
| Order | POST | `/api/v1/orders/{id}/reviews` | `OrderReviewRequest` | `201 Created`, `OrderReviewResponse`; không đủ điều kiện hoặc trùng `409` |

Các API nghiệp vụ dùng prefix `/api/v1`. Request/response được serialize bằng Jackson; request có validation ở boundary. Lỗi nghiệp vụ dùng RFC 9457 `ProblemDetail`; request body không hợp lệ trả `400`.

### Web routes

| Service | Method | Path | Request Type | Response Type |
|---|---|---|---|---|
| Web | GET | `/` | Không có | Trang dashboard |
| Web | POST | `/orders` | `CreateOrderForm` | Redirect tới trang chi tiết sau khi tạo đơn; form không hợp lệ render lại dashboard |
| Web | GET | `/orders/{id}` | Path `id` | Trang chi tiết và đánh giá đơn |
| Web | GET | `/orders/{id}/invoice` | Path `id` | Trang hóa đơn in được từ trình duyệt |
| Web | POST | `/orders/{id}/status` | Form field `status` | Redirect về chi tiết đơn |
| Web | POST | `/orders/{id}/reviews` | `CustomerReviewForm` | Redirect về chi tiết sau khi ghi đánh giá |
| Web | POST | `/tables/{id}/status` | Path `id`, form field `status` | Redirect về dashboard |

Profile `demo` chỉ cài controller dashboard demo, luồng tạo đơn in-memory và cập nhật bàn; đây không phải các API backend thật và không cung cấp đầy đủ trang chi tiết/hóa đơn.

### Contract errors and status codes

| HTTP status | Ý nghĩa hợp đồng |
|---:|---|
| `200` | Đọc tài nguyên hoặc cập nhật thành công |
| `201` | Tạo đơn hoặc đánh giá thành công |
| `302` | Form web hoàn tất và chuyển hướng |
| `400` | Body/form không đạt validation hoặc sai định dạng |
| `404` | Không tìm thấy menu item, bàn hoặc đơn |
| `409` | Chuyển trạng thái không hợp lệ, đánh giá chưa được phép hoặc đã tồn tại |
| `422` | Món không khả dụng tại thời điểm tạo đơn |
| `503` | Menu service không phản hồi khi order service xác minh món |

## Management & Observability Endpoints

| Service | Endpoint | Custom Metrics |
|---|---|---|
| `web-client` | `/actuator/health`, `/actuator/info` | Không phát hiện metric tùy chỉnh |
| `menu-service` | `/actuator/health`, `/actuator/info` | Không phát hiện metric tùy chỉnh |
| `table-service` | `/actuator/health`, `/actuator/info` | Không phát hiện metric tùy chỉnh |
| `order-service` | `/actuator/health`, `/actuator/info` | Không phát hiện metric tùy chỉnh |

Health probes được bật. Metrics/Prometheus endpoint không được cấu hình mở ra trong ứng dụng.

## DTOs & Contracts

Các service dùng Java record làm hợp đồng bất biến, không serialize entity JPA trực tiếp:

- Menu: `MenuItemResponse`.
- Table: `DiningTableResponse`, `UpdateTableStatusRequest`.
- Order request: `CreateOrderRequest`, `CreateOrderItemRequest`, `UpdateOrderStatusRequest`, `OrderReviewRequest`.
- Order response: `OrderResponse`, `OrderItemResponse`, `OrderReviewResponse`.
- BFF client: `MenuItemView`, `TableView`, `CreateOrderCommand`, `ItemCommand`, `OrderView`, `OrderItemView`, `ReviewCommand`, `ReviewView`.
- HTML forms: `CreateOrderForm`, `OrderLineForm`, `CustomerReviewForm`.

DTO phía web là bản ánh xạ REST để dựng màn hình, không phải model ghi vào database. `OrderItemResponse` trả `lineTotal` được service tính sẵn; UI không tự suy diễn giá. Không thấy file OpenAPI, protobuf hoặc GraphQL schema.

## Communication Patterns

- Trình duyệt gọi web client; BFF gọi trực tiếp các URL cấu hình của menu, table và order. Không có reverse proxy/API gateway riêng.
- Web client tải dashboard bằng các lời gọi REST đồng bộ tới menu, table và queue. Nếu một backend lỗi, dashboard không trả dữ liệu giả; UI hiển thị trang service unavailable.
- Khi tạo đơn, `HttpMenuCatalogClient` dùng `RestClient` từ order service để GET từng menu item được chọn. Giá và thời gian do service menu trả về là dữ liệu có thẩm quyền. Không có batch lookup.
- Không có async messaging, event-driven workflow, service discovery, load balancing, retry, circuit breaker hay timeout tùy chỉnh được tìm thấy. URL mặc định là localhost ở profile dùng cho phát triển; môi trường production lấy URL từ biến môi trường.
- Bắt đầu local cần database PostgreSQL sẵn sàng cho `dev`, menu service sẵn sàng trước thao tác tạo đơn của order service, và các backend sẵn sàng trước khi dùng dashboard đầy đủ. Docker Compose chỉ khởi động database; không có cơ chế chờ health tự động cho app services.
- API không có Spring Security/JWT/RBAC, TLS cấu hình trong ứng dụng, hoặc giới hạn quyền theo vai trò. Các endpoint hiện truy cập được nếu mạng cho phép; không dùng trực tiếp như hệ thống production công khai.
- Lỗi menu `404` được ánh xạ thành món không khả dụng (`422`); lỗi kết nối menu được ánh xạ thành `503`. Không có retry hay fallback bằng cache. Web client chuyển lỗi REST thành trang lỗi phù hợp.

## Service Technology Matrix

| Service | Web | Data Access | Discovery | Gateway | Actuator | Cache | Metrics |
|---|---|---|---|---|---|---|---|
| `web-client` | Spring MVC + Thymeleaf | Không có | Không; base URL cấu hình | BFF HTML | Health, info | Không | Không tùy chỉnh |
| `menu-service` | Spring MVC REST | Spring Data JPA / Hibernate | Không | Không | Health, info | Không | Không tùy chỉnh |
| `table-service` | Spring MVC REST | Spring Data JPA / Hibernate | Không | Không | Health, info | Không | Không tùy chỉnh |
| `order-service` | Spring MVC REST | Spring Data JPA / Hibernate | Không; menu URL cấu hình | Không | Health, info | Không | Không tùy chỉnh |

## Service Communication Sequence

<!-- mermaid-checked: every participant uses `participant Id as "Label"`, no \n in aliases/messages/notes, every alt/opt/loop closed by end, no `:` inside any alias -->
```mermaid
sequenceDiagram
    participant Browser as "Staff Browser"
    participant Web as "Web Client"
    participant Order as "Order Service"
    participant Menu as "Menu Service"
    participant OrderDB as "Order Database"

    Browser->>Web: Submit selected menu item IDs and quantities
    Web->>Order: POST create order request
    Order->>Menu: GET authoritative menu item data
    alt Menu item exists and is available
        Menu-->>Order: Return price name and preparation time
        Order->>Order: Calculate line totals and payment status
        Order->>OrderDB: Save order and item snapshots
        OrderDB-->>Order: Return persisted order
        Order-->>Web: 201 OrderResponse
        Web-->>Browser: Redirect to order details
    else Menu item is unavailable
        Menu-->>Order: Return not found or unavailable response
        Order-->>Web: 422 ProblemDetail
        Web-->>Browser: Show actionable request error
    else Menu service cannot be reached
        Menu-->>Order: Connection failure
        Order-->>Web: 503 ProblemDetail
        Web-->>Browser: Show service unavailable page
    end
```
