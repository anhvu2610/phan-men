# Data Architecture & Persistence Layer

Hệ thống có ba service nghiệp vụ, mỗi service sở hữu một database PostgreSQL logic riêng và dùng Spring Data JPA/Hibernate. Flyway là nguồn quản lý schema; H2 in-memory chỉ dành cho kiểm thử và chạy local ngắn hạn.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| `menu-service` | PostgreSQL | `dev` | PostgreSQL JDBC | Local database `restaurant_menu` trên `localhost:5432` | Flyway |
| `menu-service` | PostgreSQL | `prod` | PostgreSQL JDBC | JDBC URL và thông tin đăng nhập lấy từ môi trường | Flyway |
| `menu-service` | H2 | `test` | H2 | In-memory, chế độ tương thích PostgreSQL | Flyway |
| `table-service` | PostgreSQL | `dev` | PostgreSQL JDBC | Local database `restaurant_tables` trên `localhost:5432` | Flyway |
| `table-service` | PostgreSQL | `prod` | PostgreSQL JDBC | JDBC URL và thông tin đăng nhập lấy từ môi trường | Flyway |
| `table-service` | H2 | `test` | H2 | In-memory, chế độ tương thích PostgreSQL | Flyway |
| `order-service` | PostgreSQL | `dev` | PostgreSQL JDBC | Local database `restaurant_orders` trên `localhost:5432` | Flyway |
| `order-service` | PostgreSQL | `prod` | PostgreSQL JDBC | JDBC URL và thông tin đăng nhập lấy từ môi trường | Flyway |
| `order-service` | H2 | `test` | H2 | In-memory, chế độ tương thích PostgreSQL | Flyway |
| `web-client` | Không có | Mọi profile | Không dùng | Không kết nối database | Không áp dụng |

Hibernate validate schema khi khởi động, không tự tạo hoặc sửa schema. Các database local được khởi tạo bằng Docker Compose và `infra/postgres/init/01-databases.sql`. Seed menu/bàn và thay đổi schema nằm trong Flyway migrations của từng service. Database H2 sẽ mất dữ liệu khi tiến trình dừng.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| `menu-service` | `menu_items` | Spring Data JPA / Hibernate | Không cấu hình | Source of truth cho tên, nhóm, giá, khả dụng và thời gian chuẩn bị món |
| `table-service` | `restaurant_tables` | Spring Data JPA / Hibernate | Không cấu hình | Source of truth cho mã bàn, sức chứa và trạng thái |
| `order-service` | `orders`, `order_items`, `order_reviews` | Spring Data JPA / Hibernate | Không cấu hình | Lưu snapshot món/giá/thời gian để hóa đơn không đổi theo menu về sau |
| `web-client` | Không có | Không dùng ORM | Không cấu hình | BFF gọi REST và dựng HTML; không đọc database service |

## Entity Model

<!-- mermaid-checked: every attribute is `<type> <name> [<key>] ["<description>"]` with at most one of PK/FK/UK, no \n in descriptions, no {} in descriptions, every relationship label is double-quoted -->
```mermaid
erDiagram
    orders ||--|{ order_items : "contains"
    orders ||--o| order_reviews : "has review"
    menu_items {
        bigint id PK
        string name
        string category
        string description
        decimal price
        boolean available
        int preparationMinutes
    }
    restaurant_tables {
        bigint id PK
        string tableNumber UK
        int seats
        string status
    }
    orders {
        bigint id PK
        bigint tableId
        string status
        string paymentMethod
        string paymentStatus
        decimal totalAmount
        datetime createdAt
        datetime startedAt
    }
    order_items {
        bigint id PK
        bigint orderId FK
        bigint menuItemId
        string itemName
        decimal unitPrice
        int quantity
        int preparationMinutes
    }
    order_reviews {
        bigint id PK
        bigint orderId FK "unique per order"
        string customerName
        int rating
        string comment
        datetime createdAt
    }
```

Mô hình dữ liệu chính:

| Entity | Bảng | Service sở hữu | Ý nghĩa và ràng buộc chính |
|---|---|---|---|
| `MenuItem` | `menu_items` | Menu | Giá dùng `NUMERIC(12,2)`; thời gian chuẩn bị phải dương; danh sách mặc định chỉ trả món đang bán |
| `DiningTable` | `restaurant_tables` | Table | Mã bàn duy nhất; số chỗ dương; trạng thái là `AVAILABLE`, `OCCUPIED` hoặc `RESERVED` |
| `OrderEntity` | `orders` | Order | Lưu trạng thái phục vụ/thanh toán, thời điểm tạo và bắt đầu chế biến; tổng tiền được cộng từ các dòng |
| `OrderItem` | `order_items` | Order | Chi tiết món, số lượng, snapshot giá/tên/thời gian; thành tiền dòng là `unitPrice × quantity` |
| `OrderReview` | `order_reviews` | Order | Tối đa một đánh giá cho một đơn; điểm 1–5; tên và bình luận là tùy chọn |

`OrderEntity` có quan hệ JPA một-nhiều với `OrderItem`; phía dòng món giữ quan hệ many-to-one lazy, cascade và orphan removal do aggregate đơn quản lý. `OrderReview.orderId` có foreign key và unique constraint. `tableId` trên đơn và `menuItemId` trên dòng món chỉ là ID tham chiếu tới service khác, không có foreign key xuyên database. Giá, tên món và thời gian chế biến được chụp vào `OrderItem` tại lúc tạo đơn. Thời gian còn lại, vị trí hàng đợi và ETA là giá trị tính khi đọc, không lưu thành cột.

Các migration hiện có:

| Service | Migration | Thay đổi |
|---|---|---|
| Menu | `V1__create_menu_items.sql` | Bảng món, index và bốn món seed ban đầu |
| Menu | `V2__add_preparation_time_and_menu_items.sql` | Thời gian chuẩn bị và thêm món seed |
| Table | `V1__create_restaurant_tables.sql` | Bảng bàn và năm bàn seed |
| Order | `V1__create_orders.sql` | Bảng đơn và dòng món |
| Order | `V2__add_kitchen_tracking_and_order_reviews.sql` | Thời điểm bắt đầu chế biến, snapshot thời gian và bảng đánh giá |

Các migration đã áp dụng cần được giữ bất biến; thay đổi schema mới phải thêm migration tiếp theo.

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| Menu | `MenuItemRepository` | `findByAvailableTrueOrderByCategoryAscNameAsc()` | Chỉ lấy món đang bán, sắp xếp theo nhóm rồi tên |
| Table | `DiningTableRepository` | `findAllByOrderByTableNumberAsc()` | Lấy danh sách bàn theo mã bàn |
| Order | `OrderRepository` | `findWithItemsById(Long)` | Đọc đơn cùng các dòng bằng `EntityGraph`, tránh truy vấn lazy lặp |
| Order | `OrderRepository` | `findByStatusInOrderByCreatedAtAscIdAsc(List<OrderStatus>)` | Lấy đơn đang phục vụ bếp theo thứ tự FIFO ổn định |
| Order | `OrderReviewRepository` | `findByOrderId(Long)` | Tìm đánh giá đã ghi của đơn |
| Order | `OrderReviewRepository` | `existsByOrderId(Long)` | Chặn ghi đánh giá thứ hai cho cùng đơn |

Các thao tác CRUD còn lại được kế thừa từ `JpaRepository`. Transaction đọc/ghi nằm trong service nghiệp vụ; riêng việc gọi menu REST khi tạo đơn diễn ra trước transaction lưu đơn để không giữ transaction database trong lúc chờ HTTP.

## Caching Strategy

Không có cache application, cache truy vấn JPA, Redis hay cache phân tán. Menu, bàn, hàng đợi và chi tiết đơn được đọc trực tiếp từ service sở hữu dữ liệu. Vì vậy dữ liệu vận hành không bị trễ do cache; đổi lại, mỗi lần tải dashboard cần các backend tương ứng phản hồi.

## Data Ownership Boundaries

Ba database logic tách biệt theo service; cấu hình local hiện dùng chung một PostgreSQL instance để giảm công sức chạy demo. Mỗi service chỉ ghi database của mình. Web client và order service không truy cập trực tiếp database menu/table. `order-service` đồng bộ gọi menu service để xác thực món, đọc giá và chụp snapshot; dữ liệu bàn trên đơn chỉ là `tableId`, không có kiểm tra tồn tại hoặc trạng thái bàn từ order service.

Không có transaction phân tán, event broker, outbox, CQRS hoặc đồng bộ trạng thái giữa đơn và bàn. Nếu ghi đơn thành công nhưng cần đồng bộ bàn, nhân viên phải đổi trạng thái bàn riêng. Hệ thống không có thao tác bù tự động khi lỗi giữa các service.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification (PII/PHI/PCI/None) | Controls in Place |
|---|---|---|---|
| `MenuItem` | Không có | None | Dữ liệu thực đơn |
| `DiningTable` | Không có | None | Mã bàn và sức chứa |
| `OrderEntity` | Không có thông tin định danh khách | None | Dữ liệu giao dịch nội bộ |
| `OrderItem` | Không có | None | Snapshot món, giá và số lượng; không chứa PAN/CVV |
| `OrderReview` | `customerName`; `comment` có thể được khách tự điền dữ liệu nhận dạng | PII tiềm năng | Không thấy mã hóa trường, che dữ liệu hay phân quyền truy cập theo trường; API hiện chưa có authentication |

`DEMO_CARD` không nhận hoặc lưu số thẻ và không gửi giao dịch thật; hệ thống hiện không lưu dữ liệu PCI. Khi tích hợp thanh toán thật, cần dùng token nhà cung cấp và không lưu số thẻ/CVV.
