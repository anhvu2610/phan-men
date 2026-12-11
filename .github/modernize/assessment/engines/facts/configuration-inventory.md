# Configuration & Externalized Settings Inventory

Hệ thống dùng cấu hình Spring YAML theo module, gồm profile mặc định, `dev`, `prod`, cùng H2 `test` cho backend và chế độ `demo` riêng cho giao diện. Không phát hiện config server hoặc secret manager; thông tin kết nối production được yêu cầu qua biến môi trường.

## Configuration Sources

| Source | Type | Path/Location | Notes |
|---|---|---|---|
| Maven parent | Build/dependency configuration | `pom.xml` | Spring Boot, Java, module list và JaCoCo |
| Maven modules | Build/dependency configuration | `menu-service/pom.xml`, `table-service/pom.xml`, `order-service/pom.xml`, `web-client/pom.xml` | Dependencies và coverage gate từng module |
| Maven Wrapper | Build tool version | `.mvn/wrapper/maven-wrapper.properties` | Wrapper ghim Maven cho build local |
| Spring base config | Runtime YAML | Mỗi module `src/main/resources/application.yml` | Tên app, port, actuator và service URL |
| Spring dev config | Runtime YAML | `src/main/resources/application-dev.yml` trong các module | PostgreSQL local cho service dữ liệu; cache Thymeleaf tắt |
| Spring prod config | Runtime YAML | `src/main/resources/application-prod.yml` trong các module | DB credentials và backend URL lấy từ environment |
| Spring test config | Runtime YAML | `src/test/resources/application-test.yml` trong ba backend | H2 in-memory với chế độ tương thích PostgreSQL |
| Docker Compose | Local infrastructure | `docker-compose.yml` | PostgreSQL 16, volume và health check |
| PostgreSQL initialization | SQL bootstrap | `infra/postgres/init/01-databases.sql` | Tạo ba database logic |
| README | Runbook | `README.md` | Profile, lệnh chạy và kiểm thử local |

Không tìm thấy Spring Cloud Config, repository cấu hình ngoài, Kubernetes ConfigMap/Secret, Vault, Key Vault, AWS Secrets Manager hoặc file `.env`.

## Build Profiles

| Profile | Activation | Purpose | Key Dependencies/Plugins |
|---|---|---|---|
| Maven profiles | Không có profile Maven khai báo trong POM | Build thống nhất theo module | Spring Boot Maven Plugin; JaCoCo |
| Test scope | Giai đoạn `test`/`verify` của Maven | Chạy kiểm thử module | Spring Boot Starter Test; H2 cho ba backend |
| JaCoCo coverage check | Maven lifecycle `verify` | Ngưỡng line coverage tối thiểu 80%, loại trừ application entrypoint | JaCoCo 0.8.16 |

Các profile `dev`, `prod`, `test`, `demo` bên dưới là runtime Spring profiles, không phải Maven build profiles.

## Runtime Profiles

| Profile | Activation Method | Config Files | Key Overrides |
|---|---|---|---|
| default | Mặc định nếu không chỉ định | Mỗi module `application.yml` | Port, health/info và URL mặc định; backend chưa có datasource ở profile này nên cần chọn `dev`, `prod` hoặc `test` để khởi động |
| `dev` | `spring-boot.run.profiles=dev` hoặc `SPRING_PROFILES_ACTIVE=dev` | `application-dev.yml` | PostgreSQL local; web tắt cache template |
| `prod` | `spring-boot.run.profiles=prod` hoặc `SPRING_PROFILES_ACTIVE=prod` | `application-prod.yml` | PostgreSQL và URL service lấy từ environment; cache template bật |
| `test` | `@ActiveProfiles("test")`; chạy app local cần bật test classpath | Backend `src/test/resources/application-test.yml` | H2 in-memory; không áp dụng cho `web-client` |
| `demo` | Active profile `demo` trên `web-client` | `@Profile("demo")` trên demo controller/service | Dữ liệu menu, bàn, đơn in-memory; không gọi backend |

Profile không tự kết hợp với nhau ngoài cơ chế Spring tiêu chuẩn. `demo` là triển khai riêng thay cho controller tích hợp backend, không phải chế độ fallback.

## Properties Inventory

### `menu-service`

| Property Key | Default | Profiles | Source |
|---|---|---|---|
| `spring.application.name` | `menu-service` | default | `application.yml` |
| `server.port` | `8081` | default; có thể override bởi `SERVER_PORT` | `application.yml` |
| `spring.jpa.open-in-view` | `false` | default | `application.yml` |
| `spring.jpa.hibernate.ddl-auto` | `validate` | default, test | `application.yml`, test YAML |
| `spring.flyway.enabled` | `true` | default | `application.yml` |
| `spring.datasource.url` | Không có ở default | dev: PostgreSQL local; prod: `${DB_URL}`; test: H2 in-memory | Profile YAML |
| `spring.datasource.username` | Không có ở default | dev: local user; prod: `${DB_USERNAME}`; test: `sa` | Profile YAML; giá trị dev được che trong tài liệu |
| `spring.datasource.password` | Không có ở default | dev/prod: `${DB_PASSWORD}`; test: rỗng | Profile YAML; cấp qua environment |
| `management.endpoints.web.exposure.include` | `health,info` | default | `application.yml` |
| `management.endpoint.health.probes.enabled` | `true` | default | `application.yml` |

### `table-service`

| Property Key | Default | Profiles | Source |
|---|---|---|---|
| `spring.application.name` | `table-service` | default | `application.yml` |
| `server.port` | `8082` | default; có thể override bởi `SERVER_PORT` | `application.yml` |
| `spring.jpa.open-in-view` | `false` | default | `application.yml` |
| `spring.jpa.hibernate.ddl-auto` | `validate` | default, test | `application.yml`, test YAML |
| `spring.flyway.enabled` | `true` | default | `application.yml` |
| `spring.datasource.url` | Không có ở default | dev: PostgreSQL local; prod: `${DB_URL}`; test: H2 in-memory | Profile YAML |
| `spring.datasource.username` | Không có ở default | dev: local user; prod: `${DB_USERNAME}`; test: `sa` | Profile YAML; giá trị dev được che trong tài liệu |
| `spring.datasource.password` | Không có ở default | dev/prod: `${DB_PASSWORD}`; test: rỗng | Profile YAML; cấp qua environment |
| `management.endpoints.web.exposure.include` | `health,info` | default | `application.yml` |
| `management.endpoint.health.probes.enabled` | `true` | default | `application.yml` |

### `order-service`

| Property Key | Default | Profiles | Source |
|---|---|---|---|
| `spring.application.name` | `order-service` | default | `application.yml` |
| `server.port` | `8083` | default; có thể override bởi `SERVER_PORT` | `application.yml` |
| `services.menu.base-url` | `http://localhost:8081` | default | `application.yml` |
| `spring.jpa.open-in-view` | `false` | default | `application.yml` |
| `spring.jpa.hibernate.ddl-auto` | `validate` | default, test | `application.yml`, test YAML |
| `spring.flyway.enabled` | `true` | default | `application.yml` |
| `spring.datasource.url` | Không có ở default | dev: PostgreSQL local; prod: `${DB_URL}`; test: H2 in-memory | Profile YAML |
| `spring.datasource.username` | Không có ở default | dev: local user; prod: `${DB_USERNAME}`; test: `sa` | Profile YAML; giá trị dev được che trong tài liệu |
| `spring.datasource.password` | Không có ở default | dev/prod: `${DB_PASSWORD}`; test: rỗng | Profile YAML; cấp qua environment |
| `management.endpoints.web.exposure.include` | `health,info` | default | `application.yml` |
| `management.endpoint.health.probes.enabled` | `true` | default | `application.yml` |

### `web-client`

| Property Key | Default | Profiles | Source |
|---|---|---|---|
| `spring.application.name` | `web-client` | default | `application.yml` |
| `server.port` | `8080` | default; có thể override bởi `SERVER_PORT` | `application.yml` |
| `spring.thymeleaf.cache` | `false` | default, dev; `true` ở prod | Base/profile YAML |
| `services.menu.base-url` | `http://localhost:8081` | default; prod bắt buộc `MENU_SERVICE_URL` | Base/prod YAML |
| `services.tables.base-url` | `http://localhost:8082` | default; prod bắt buộc `TABLE_SERVICE_URL` | Base/prod YAML |
| `services.orders.base-url` | `http://localhost:8083` | default; prod bắt buộc `ORDER_SERVICE_URL` | Base/prod YAML |
| `management.endpoints.web.exposure.include` | `health,info` | default | `application.yml` |
| `management.endpoint.health.probes.enabled` | `true` | default | `application.yml` |

## Startup Parameters & Resource Requirements

| Service | JVM/Runtime Options | Memory | Instance Count |
|---|---|---|---|
| `menu-service` | `-Dspring-boot.run.profiles=dev` hoặc `test`; `SERVER_PORT` tùy chọn | Không khai báo heap/container limit | Không khai báo |
| `table-service` | `-Dspring-boot.run.profiles=dev` hoặc `test`; `SERVER_PORT` tùy chọn | Không khai báo heap/container limit | Không khai báo |
| `order-service` | `-Dspring-boot.run.profiles=dev` hoặc `test`; `MENU_SERVICE_URL` có thể override | Không khai báo heap/container limit | Không khai báo |
| `web-client` | `-Dspring-boot.run.profiles=dev` hoặc `prod`; `SERVER_PORT` và service URLs tùy chọn theo profile | Không khai báo heap/container limit | Không khai báo |
| PostgreSQL local | Docker Compose | Không khai báo memory/CPU limit | Một container |

Không có `-Xms`/`-Xmx`, resource requests/limits hoặc autoscaling trong repository. Lệnh chạy chi tiết và H2 test classpath được mô tả trong `README.md`.

## Startup Dependency Chain

1. Với profile `dev`, PostgreSQL phải sẵn sàng trước menu, table và order service vì mỗi service chạy Flyway lúc khởi động. Docker Compose có health check cho database; không có `depends_on` giữa app và database.
2. Menu service cần sẵn sàng trước order service xử lý tạo đơn; order service gọi menu đồng bộ để xác minh từng món. Menu URL có default localhost.
3. Table service độc lập với menu/order khi khởi động.
4. Web client khởi động độc lập nhưng dashboard đầy đủ cần menu, table và order API phản hồi. Giao diện không chờ service bằng readiness script; lỗi lúc request hiển thị trang service unavailable.
5. Không có healthcheck/wait script cho app trong Compose vì Compose chỉ khai báo PostgreSQL.

## Secrets & Sensitive Configuration

| Secret Reference | Type | Storage (masked) |
|---|---|---|
| `DB_PASSWORD` | Database password cho dev/prod và PostgreSQL Compose | Chỉ cấp qua environment; không lưu trong source hoặc tài liệu |
| `DB_URL` | PostgreSQL JDBC connection | Environment variable, không có secret manager trong repo |
| `DB_USERNAME` | Database username | Environment variable |
| `DB_PASSWORD` | Database password | Environment variable; không ghi giá trị vào tài liệu |
| `MENU_SERVICE_URL`, `TABLE_SERVICE_URL`, `ORDER_SERVICE_URL` | Internal service addresses | Environment variables trong profile production |

Không phát hiện mã hóa secrets, Vault/Key Vault, AWS Secrets Manager, workload identity hoặc secret provisioning tự động. Giá trị cấu hình production phải được operator/CI cấp qua environment an toàn; tránh đưa secret thật vào file, log hoặc repository.

### Secrets Provisioning Workflow

Hiện không có workflow cấp secret được cấu hình trong source. Ở local, operator nhập `DB_PASSWORD` trong từng terminal chạy Docker Compose và backend `dev`. Ở production, nền tảng triển khai cần cấp `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` cho từng backend; cấp các biến URL nội bộ cho web client; sau đó kích hoạt profile `prod`. Nên dùng secret store của nền tảng và identity có quyền tối thiểu. Profile `test` dùng H2 và không cần secret database.

## Feature Flags

| Flag Name | Default | Controlled By |
|---|---|---|
| Chế độ dashboard tích hợp backend | Bật khi không có profile `demo` | Spring profile; `DashboardController` có `@Profile("!demo")` |
| Chế độ xem trước demo | Tắt mặc định | Spring profile `demo`; `DemoDashboardController` và `DemoRestaurantService` hoạt động, dùng dữ liệu in-memory |

Không phát hiện framework feature flag, remote flag service, A/B test hoặc `@ConditionalOnProperty` toggle.

## Framework & Runtime Versions

| Component | Version | Source |
|---|---|---|
| Java target | 25 | Parent POM và module POM |
| Spring Boot | 3.5.7 | Parent POM |
| Maven distribution | 3.9.9 | Maven Wrapper distribution URL |
| Maven Wrapper | 3.3.2 | Maven Wrapper properties |
| JaCoCo | 0.8.16 | Parent/module POM |
| PostgreSQL container | 16 Alpine | `docker-compose.yml` |
| Spring Data JPA / Hibernate | Spring Boot dependency management | Module dependencies |
| Flyway | Spring Boot dependency management | Backend module dependencies |
| Thymeleaf | Spring Boot dependency management | `web-client` module |
| H2 | Spring Boot dependency management; test scope | Backend module dependencies |

Không có Docker base image cho ứng dụng Java; Docker chỉ chạy PostgreSQL trong cấu hình local hiện tại.
