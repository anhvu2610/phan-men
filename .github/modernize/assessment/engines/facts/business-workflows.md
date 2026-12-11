# Core Business Workflows

Ứng dụng hỗ trợ nhân viên nhà hàng quản lý thực đơn và bàn, tạo đơn nhiều món, theo dõi tiến độ bếp, in hóa đơn và ghi nhận đánh giá sau khi phục vụ. Các nghiệp vụ được chia giữa menu, table và order service; nhân viên thao tác qua giao diện web.

## Domain Entities

| Entity | Service / Bounded Context | Mô tả | Quan hệ nghiệp vụ chính |
|---|---|---|---|
| `MenuItem` | Menu | Món có nhóm, giá, trạng thái đang bán và thời gian chuẩn bị tiêu chuẩn | Được chọn làm dòng của một hoặc nhiều đơn; order lưu snapshot thay vì sở hữu món |
| `DiningTable` | Table | Bàn phục vụ tại nhà hàng với sức chứa và trạng thái hiện tại | Đơn tham chiếu bàn bằng mã; trạng thái bàn được quản lý độc lập |
| `OrderEntity` | Order | Một lượt gọi món tại một bàn, tổng hợp các dòng món và trạng thái phục vụ/thanh toán | Có một hoặc nhiều `OrderItem`; tối đa một `OrderReview` |
| `OrderItem` | Order | Một món trong đơn, gồm số lượng và snapshot tên, giá, thời gian chuẩn bị | Thuộc đúng một đơn; tham chiếu mã menu nhưng không có quan hệ dữ liệu xuyên service |
| `OrderReview` | Order | Đánh giá của khách sau khi món được phục vụ | Thuộc một đơn; mỗi đơn chỉ được đánh giá một lần |

## Service-to-Domain Mapping

| Service | Domain Context | Owned Entities | External Dependencies |
|---|---|---|---|
| `web-client` | Trải nghiệm nhân viên và BFF | Không sở hữu entity nghiệp vụ | Gọi menu, table, order service qua REST |
| `menu-service` | Thực đơn | `MenuItem` | PostgreSQL/H2 của menu |
| `table-service` | Bàn ăn | `DiningTable` | PostgreSQL/H2 của table |
| `order-service` | Đơn hàng, bếp, thanh toán mô phỏng và đánh giá | `OrderEntity`, `OrderItem`, `OrderReview` | Gọi menu service; PostgreSQL/H2 của order |

Mỗi service nghiệp vụ là nguồn dữ liệu có thẩm quyền cho entity mình sở hữu. `tableId` và `menuItemId` là tham chiếu bằng ID, không tạo foreign key giữa database. Giao tiếp giữa web client và các backend, cũng như từ order tới menu, là REST đồng bộ.

## Primary Workflows

### Workflow 1: Xem bàn, thực đơn và tạo đơn nhiều món

1. Nhân viên mở dashboard. Web client đọc menu đang bán, trạng thái bàn và hàng đợi bếp từ ba API backend rồi render trang.
2. Nhân viên chọn bàn đang `AVAILABLE`, chọn một hoặc nhiều món, nhập số lượng và phương thức thanh toán.
3. Web client kiểm tra form và yêu cầu có ít nhất một món được chọn. Order service tiếp tục validate request tại API.
4. Order service gọi menu service cho từng món được chọn để lấy dữ liệu có thẩm quyền; không tin giá do trình duyệt gửi. Nếu món không còn bán, yêu cầu bị từ chối; nếu menu service không truy cập được, không tạo đơn bằng giá cũ.
5. Order service tạo snapshot cho từng dòng, tính thành tiền và tổng đơn, xử lý phương thức thanh toán mô phỏng, rồi lưu đơn cùng các dòng trong transaction.
6. Giao diện chuyển tới trang chi tiết đơn. Hóa đơn lấy cùng dữ liệu đơn và có thể in từ trình duyệt.

Không có kiểm tra ở backend rằng bàn tồn tại hoặc còn trống khi tạo đơn. Dashboard chỉ lọc bàn `AVAILABLE` ở giao diện; trạng thái bàn không tự đổi khi tạo đơn.

### Workflow 2: Xếp hàng và cập nhật tiến độ bếp

1. Đơn bắt đầu ở `CREATED`; hàng đợi sắp theo thời điểm tạo rồi ID để thứ tự FIFO ổn định.
2. Nhân viên bếp/nhân viên phục vụ lần lượt đổi trạng thái `CREATED` → `PREPARING` → `READY` → `SERVED` → `COMPLETED`.
3. Chỉ chuyển trạng thái kế tiếp được chấp nhận. Chuyển sang `PREPARING` ghi thời điểm bắt đầu.
4. Thời gian chuẩn bị ước tính của đơn là tổng thời gian từng món nhân với số lượng. Thời gian chờ dự kiến cộng thời gian còn lại của các đơn đứng trước. ETA là thời điểm hiện tại cộng tổng thời gian chờ.
5. Đơn `READY` vẫn xuất hiện trong danh sách hàng đợi để nhân viên theo dõi nhưng không tăng vị trí hàng đợi chế biến; các đơn `SERVED`/`COMPLETED` không nằm trong queue.

ETA là ước tính tuyến tính dựa trên thời gian cấu hình theo món, không đo công suất bếp, nhiều bếp, thời gian nghỉ hoặc thời gian chờ thực tế.

### Workflow 3: Cập nhật trạng thái bàn

Nhân viên đổi trạng thái bàn qua thao tác riêng: `AVAILABLE`, `OCCUPIED` hoặc `RESERVED`. Table service lưu trạng thái mới; ứng dụng không tự động mở/đóng bàn dựa trên trạng thái đơn. Điều này cho phép vận hành thủ công nhưng có thể khiến trạng thái bàn và đơn không đồng bộ nếu nhân viên quên cập nhật.

### Workflow 4: Xem chi tiết, hóa đơn và ghi nhận đánh giá

Nhân viên mở trang chi tiết để xem các dòng món, số lượng, giá snapshot, tổng tiền và trạng thái. Trang hóa đơn chỉ trình bày dữ liệu đơn hiện có và dùng chức năng in của trình duyệt; không tạo giao dịch hoặc hóa đơn thuế điện tử. Đánh giá chỉ được ghi khi đơn `SERVED` hoặc `COMPLETED`, mỗi đơn tối đa một đánh giá, điểm từ 1 đến 5; tên và nội dung nhận xét là tùy chọn.

## Cross-Service Data Flows

- Dashboard gọi menu service để lấy món đang bán, table service để lấy bàn, và order service để lấy hàng đợi. Đây là ba lời gọi HTTP tuần tự trong web client; không có response aggregation server-side ở một API gateway riêng.
- Khi tạo đơn, order service gọi menu service theo từng món để xác thực khả dụng và lấy giá/thời gian chuẩn bị. Tên, giá và thời gian được snapshot tại order service.
- Bàn không được xác thực qua table service trong quá trình tạo order. Order chỉ lưu `tableId`; không có foreign key, event hay đồng bộ trạng thái bàn.
- Nếu menu service lỗi, order service trả lỗi dịch vụ không khả dụng; không dùng cache hoặc giá giả thay thế. Web client hiển thị trang báo dịch vụ chưa phản hồi.
- Profile `demo` là chế độ xem trước riêng với dữ liệu trong bộ nhớ; đây không phải fallback tự động khi backend thật lỗi.

## Business Workflow Sequence

<!-- mermaid-checked: every participant uses `participant Id as "Label"`, no \n in aliases/messages/notes, every alt/opt/loop closed by end, no `:` inside any alias -->
```mermaid
sequenceDiagram
    participant Staff as "Nhân viên"
    participant Web as "Web Client"
    participant Order as "Order Service"
    participant Menu as "Menu Service"
    participant OrderDB as "Order Database"

    Staff->>Web: Chọn bàn món số lượng và thanh toán
    Web->>Order: Gửi yêu cầu tạo đơn
    Order->>Menu: Lấy món giá và thời gian chuẩn bị
    alt Món còn bán
        Menu-->>Order: Trả dữ liệu món có thẩm quyền
        Order->>Order: Tính thành tiền tổng tiền và ETA
        Order->>OrderDB: Lưu đơn và snapshot dòng món
        OrderDB-->>Order: Trả đơn đã lưu
        Order-->>Web: Trả đơn mới cùng trạng thái
        Web-->>Staff: Mở chi tiết và hóa đơn
    else Món không còn bán
        Menu-->>Order: Trả kết quả không tìm thấy
        Order-->>Web: Từ chối tạo đơn với lỗi món không khả dụng
        Web-->>Staff: Hiển thị lý do và yêu cầu chọn lại món
    else Menu Service không phản hồi
        Menu-->>Order: Lỗi kết nối
        Order-->>Web: Từ chối tạo đơn với lỗi dịch vụ không khả dụng
        Web-->>Staff: Báo dịch vụ chưa phản hồi và cho phép thử lại
    end
```

## Business Rules & Decision Logic

### Đơn và giá

- Đơn cần có mã bàn dương, phương thức thanh toán và ít nhất một dòng món; ID món và số lượng phải hợp lệ, số lượng tối thiểu là 1.
- Giá được đọc lại từ menu service lúc tạo đơn. Trình duyệt chỉ gửi ID món và số lượng.
- Thành tiền dòng = giá snapshot × số lượng; tổng đơn = tổng thành tiền dòng. Giá trị tiền dùng số thập phân, không dùng số thực dấu phẩy động.
- Món phải còn khả dụng khi order service xác minh. Menu service không phản hồi dẫn tới lỗi dịch vụ, không tạo đơn với dữ liệu cũ.
- Table service không được gọi để kiểm tra bàn khi tạo đơn; đây là giới hạn nghiệp vụ hiện tại.

### Bếp và bàn

| Loại | Trạng thái | Trạng thái kế tiếp hợp lệ |
|---|---|---|
| Đơn | `CREATED` | `PREPARING` |
| Đơn | `PREPARING` | `READY` |
| Đơn | `READY` | `SERVED` |
| Đơn | `SERVED` | `COMPLETED` |
| Đơn | `COMPLETED` | Không có |
| Bàn | `AVAILABLE`, `OCCUPIED`, `RESERVED` | Nhân viên gửi trạng thái mới; hiện không có state machine hạn chế chuyển tiếp |

- Hàng đợi được sắp `createdAt` tăng dần, sau đó ID tăng dần. Thứ tự FIFO áp dụng theo thời điểm tạo đơn, không phải mức ưu tiên do người dùng cấu hình.
- Thời gian món trong đơn = preparation minutes × quantity; thời gian còn lại khi đang chế biến trừ số phút đã trôi qua và không âm.
- `estimatedReadyAt` chỉ là phép tính dự kiến; không phải cam kết SLA.
- Tạo đơn, chuyển trạng thái bàn và chuyển trạng thái đơn là các thao tác riêng, không có transaction xuyên service.

### Thanh toán và đánh giá

- `CASH` ghi `PENDING`; xác nhận thu tiền mặt không được triển khai.
- `DEMO_CARD` ghi `SUCCEEDED` để minh họa luồng; không gọi cổng thanh toán, không thu tiền và không nhận dữ liệu thẻ.
- Đánh giá chỉ được tạo với đơn `SERVED` hoặc `COMPLETED`, một đánh giá cho mỗi đơn, rating 1–5. Xung đột trạng thái hoặc đánh giá trùng được từ chối.
- Chưa có tài khoản khách/nhân viên, phân quyền, audit trail hay danh tính người gửi đánh giá.

### Transactions & Error Handling

- Ghi đơn, dòng món và đánh giá được thực hiện trong transaction của order database; đổi trạng thái bàn là transaction riêng trong table database.
- Không có distributed transaction, retry, circuit breaker, message broker hoặc cơ chế bù tự động.
- Các lỗi nghiệp vụ phổ biến: `400` request không hợp lệ, `404` không tìm thấy tài nguyên, `409` chuyển trạng thái/đánh giá xung đột, `422` món không còn phục vụ và `503` menu service không khả dụng.
- API dùng Problem Detail cho lỗi REST; giao diện ánh xạ lỗi backend thành trang hướng dẫn hoặc thông báo service unavailable.
