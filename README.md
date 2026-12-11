# Hệ thống quản lý nhà hàng

Project monorepo microservice phục vụ bài tập Kiến trúc và Thiết kế phần mềm.
Hệ thống dùng Java 25, Spring Boot, Spring Data JPA, PostgreSQL và Flyway.
Client là Spring MVC + Thymeleaf, không cần Node.js hay npm.

## Các module

| Module | Vai trò | Port |
|---|---|---:|
| `web-client` | Giao diện nhân viên và Backend-for-Frontend | 8080 |
| `menu-service` | Danh mục và món ăn | 8081 |
| `table-service` | Bàn ăn và trạng thái bàn | 8082 |
| `order-service` | Đơn hàng, chi tiết đơn và thanh toán mô phỏng | 8083 |

Mỗi service nghiệp vụ sở hữu database riêng. PostgreSQL trong Docker Compose
dùng chung một instance cho các database logic riêng để chạy demo; production
nên tách instance và cấp credential theo từng service.

Web client gọi trực tiếp các API của menu, bàn và đơn hàng. Đơn có thể gồm
nhiều món; hàng chờ bếp dùng thứ tự FIFO và thời gian chế biến ước tính theo món.
Chi tiết đơn có hóa đơn in được, tiến độ phục vụ và nơi ghi nhận đánh giá sau
khi món đã được mang ra.

## Chạy local

Cần Java 25 và Maven Wrapper. Khởi động PostgreSQL bằng Docker:

```powershell
$env:DB_PASSWORD = Read-Host "Nhập password PostgreSQL local"
docker compose up -d db
```

Sau đó mở terminal riêng cho từng backend. Trong từng terminal, nhập lại cùng
giá trị `DB_PASSWORD` trước khi chạy service:

```powershell
$env:DB_PASSWORD = Read-Host "Nhập password PostgreSQL local"
Set-Location menu-service
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'
```

Lặp lại khối lệnh trên với `table-service` và `order-service`. Với giao diện,
không cần password database:

```powershell
Set-Location web-client
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'
```

Truy cập giao diện tại `http://localhost:8080`. Hướng dẫn kỹ thuật và nghiệp vụ chi tiết được liên kết ở phần
[Tài liệu](#tài-liệu).

### Chạy các service bằng H2 khi không có Docker

H2 dùng cấu hình test của từng backend; dữ liệu mẫu được nạp bởi Flyway và chỉ
tồn tại trong bộ nhớ của service. Mở terminal riêng cho từng backend:

```powershell
cd menu-service; .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=test' '-Dspring-boot.run.useTestClasspath=true'
cd table-service; .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=test' '-Dspring-boot.run.useTestClasspath=true'
cd order-service; .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=test' '-Dspring-boot.run.useTestClasspath=true'
```

Sau đó chạy `web-client` với profile `dev` như hướng dẫn ở trên. H2 sẽ được tạo
lại khi service khởi động lại; dùng PostgreSQL nếu cần giữ dữ liệu giữa các lần
chạy.

### Xem nhanh giao diện không cần PostgreSQL

Chế độ `demo` dùng dữ liệu mẫu trong bộ nhớ và không gọi các service backend:

```powershell
cd web-client
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=demo
```

Trang sẽ hiển thị nhãn "Chế độ xem trước". Đơn và trạng thái bàn chỉ tồn tại
trong tiến trình demo.

## Kiểm tra

Từ thư mục project:

```powershell
.\mvnw.cmd verify
```

Unit và web tests chạy trên H2; không cần PostgreSQL hoặc Docker để chạy verify.

## Tài liệu

- [Tổng quan kỹ thuật: kiến trúc, luồng chạy và giới hạn hiện tại](docs/architecture/architecture-overview.md)
- [Quy trình nghiệp vụ, vai trò service và quy tắc](.github/modernize/assessment/engines/facts/business-workflows.md)
- [Hợp đồng API và giao tiếp giữa services](.github/modernize/assessment/engines/facts/api-service-contracts.md)
- [Data architecture, persistence và ER diagram](.github/modernize/assessment/engines/facts/data-architecture.md)
- [Cấu hình, profile runtime, biến môi trường và secrets](.github/modernize/assessment/engines/facts/configuration-inventory.md)
- [Architecture và component diagrams](.github/modernize/assessment/engines/facts/architecture-diagram.md)
