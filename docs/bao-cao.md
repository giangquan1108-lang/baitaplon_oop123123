# Báo cáo bài tập lớn: Phần mềm quản lý khách sạn và đặt phòng

Môn Lập trình hướng đối tượng – Đại học Bách khoa Hà Nội.

## 1. Giới thiệu

Phần mềm chạy trên máy tính, dùng cho lễ tân và quản lý của một khách sạn nhỏ. Các chức năng gồm quản lý phòng, đặt phòng, nhận và trả phòng, ghi dịch vụ khách gọi, lập hóa đơn, thu tiền và thống kê doanh thu.

Chương trình viết bằng Java 17, giao diện Swing, dữ liệu lưu trong các file CSV. Ngoài JUnit 5 dùng cho kiểm thử, dự án không dùng thư viện nào khác.

## 2. Yêu cầu

### 2.1. Tác nhân

| Tác nhân | Quyền |
|---|---|
| Lễ tân | Tìm phòng trống, đặt/hủy phòng, nhận phòng, trả phòng, quản lý hồ sơ khách, ghi dịch vụ, lập hóa đơn và thu tiền |
| Quản lý | Mọi quyền của lễ tân, thêm quản lý danh sách phòng, danh mục và giá dịch vụ, xem doanh thu |

### 2.2. Use case và màn hình tương ứng

| Mã | Use case | Tác nhân | Tab trên giao diện |
|---|---|---|---|
| UC01 | Quản lý danh sách phòng | Quản lý | Phòng |
| UC02 | Tìm phòng trống | Lễ tân | Đặt phòng |
| UC03 | Đặt phòng | Lễ tân | Đặt phòng |
| UC04 | Hủy đặt phòng | Lễ tân | Danh sách đặt phòng |
| UC05 | Nhận phòng | Lễ tân | Nhận / Trả phòng |
| UC06 | Trả phòng | Lễ tân | Nhận / Trả phòng |
| UC07 | Quản lý hồ sơ khách | Lễ tân | Khách hàng |
| UC08 | Ghi nhận dịch vụ | Lễ tân | Dịch vụ phòng |
| UC09 | Quản lý danh mục và giá dịch vụ | Quản lý | Danh mục dịch vụ |
| UC10 | Lập hóa đơn khi trả phòng | Lễ tân | Hóa đơn (hóa đơn được lập tự động khi trả phòng) |
| UC11 | Thanh toán hóa đơn | Lễ tân | Hóa đơn |
| UC12 | Thống kê doanh thu | Quản lý | Doanh thu |

### 2.3. Quy tắc nghiệp vụ chính

**Phòng và đặt phòng**

- Phòng có ba loại: Standard (2 khách), Deluxe (3 khách), Suite (4 khách).
- Không được ngừng sử dụng hay đổi loại một phòng khi phòng đó còn lượt đặt chưa kết thúc.
- Một lượt đặt chiếm phòng theo khoảng nửa mở [ngày nhận, ngày trả). Vì vậy khách trả phòng ngày 17 thì phòng nhận được khách mới ngay ngày 17.
- Ngày nhận phòng không được ở quá khứ. Một lượt đặt dài tối đa 30 đêm. Số khách không vượt sức chứa của phòng.
- Loại phòng và giá cơ bản được chốt lúc đặt. Quản lý đổi giá sau đó không ảnh hưởng tới khách đã đặt.
- Chỉ hủy được lượt đặt chưa nhận phòng.
- Chỉ nhận phòng được trong khoảng từ ngày nhận đến trước ngày trả đã đặt.
- Khi trả phòng, tiền phòng tính theo số đêm thực ở, tối thiểu 1 đêm. Trả phòng sớm thì trả ít tiền hơn.
- Khách ở quá ngày trả vẫn giữ phòng, nên phòng đó không hiện là phòng trống.

**Dịch vụ, hóa đơn và thanh toán**

- Chỉ ghi được dịch vụ cho khách đang ở. Tên và đơn giá dịch vụ được chốt lúc ghi.
- Dịch vụ không bị xóa mà chỉ ngừng cung cấp, để các hóa đơn cũ vẫn tra được.
- Mỗi lượt đặt phòng có đúng một hóa đơn. Hóa đơn được lập tự động khi trả phòng.
- Cách tính hóa đơn:
  - Cộng = tiền phòng + tiền dịch vụ.
  - Thuế = (Cộng − Giảm giá) × thuế suất, làm tròn đến đồng.
  - Tổng = Cộng − Giảm giá + Thuế.
  - Giảm giá không vượt quá phần Cộng.
- Thanh toán:
  - Trả tiền mặt được đưa dư, chương trình tính tiền thối.
  - Trả bằng thẻ hoặc chuyển khoản phải đúng số tiền.
  - Một hóa đơn không thanh toán được hai lần.
- Doanh thu tính theo ngày thanh toán, gồm cả hai đầu của khoảng ngày.

## 3. Kiến trúc

Chương trình chia 3 tầng, lời gọi chỉ đi theo một chiều:

```
ui  ──►  service  ──►  repository  ──►  file CSV
```

| Package | Vai trò |
|---|---|
| `model` | Lớp thực thể (`Room`, `Reservation`, `Guest`, `Invoice`...), kiểu liệt kê, `RoomFactory`. Cả ba tầng dùng chung. |
| `repository` | Interface lưu trữ cho từng thực thể. Gói con `repository.csv` chứa cài đặt đọc/ghi file CSV. |
| `service` | Quy tắc nghiệp vụ của từng use case. Gói con `service.pricing` chứa các chiến lược tính giá. |
| `ui` | Các màn hình Swing. Gói con `ui.room` chứa màn hình phân hệ 1, `ui.customer` chứa màn hình phân hệ 2. |
| `config` | Đọc file `config/app.properties`. |
| `exception` | Ngoại lệ riêng: `ValidationException`, `NotFoundException`, `DataAccessException`, `AuthenticationException`, `AccessDeniedException`, đều kế thừa `HotelException`. |

Các ràng buộc giữa các tầng:

- Tầng `ui` không đọc file và không tự tạo repository.
- Tầng `repository` không chứa quy tắc nghiệp vụ.
- Service chỉ biết repository qua interface, nên khi test có thể dùng thư mục tạm.

Lớp `AppContext` là nơi duy nhất tạo các repository và service rồi nối chúng với nhau. `Main` chỉ cần tạo `AppContext`, hiện màn hình đăng nhập rồi mở `MainFrame`.

Khi người dùng thao tác, màn hình gọi service qua `UiUtils.run`. Lỗi nghiệp vụ (`HotelException`) được báo bằng hộp thoại có nội dung tiếng Việt, chương trình không bị dừng.

## 4. Thiết kế lớp

Sơ đồ lớp chi tiết nằm trong [so-do-lop.md](so-do-lop.md). Một số điểm chính:

- `Room` là lớp trừu tượng; `StandardRoom`, `DeluxeRoom`, `SuiteRoom` cài đặt sức chứa và tiện nghi riêng. Constructor của ba lớp con chỉ dùng được trong package `model`, nên mọi nơi khác phải tạo phòng qua `RoomFactory`.
- `Reservation` giữ trạng thái của một lượt đặt theo sơ đồ sau. Các hàm `cancel`, `checkIn`, `checkOut` từ chối chuyển trạng thái sai.

  ```
  BOOKED ──nhận phòng──► CHECKED_IN ──trả phòng──► CHECKED_OUT
     └─────hủy─────► CANCELLED
  ```

- `Invoice` có các thuộc tính chỉ đọc, được dựng bằng `Invoice.Builder`. Chỉ trạng thái thanh toán thay đổi được, qua `markPaid()`.
- `ServiceUsage`, `Payment`, `InvoiceLine`, `RevenueReport`, `CheckoutEvent`, `StayInfo` là `record` vì chỉ mang dữ liệu.

## 5. Mẫu thiết kế

### 5.1. Factory Method: tạo phòng

- **Vấn đề:** file `rooms.csv` chỉ lưu loại phòng dạng chữ (`STANDARD`, `DELUXE`, `SUITE`). Nơi đọc file và tầng service không nên phải biết lớp con cụ thể của từng loại.
- **Cách làm:** `RoomFactory.createRoom(type, number, basePrice, active)` chọn lớp con theo `RoomType`. `CsvRoomRepository`, `RoomService` và `Reservation.bookedRoom()` đều tạo phòng qua hàm này.
- **Lợi ích:** thêm loại phòng mới chỉ phải thêm một lớp con và một nhánh trong factory.

### 5.2. Strategy: tính giá phòng

- **Vấn đề:** giá mỗi đêm thay đổi theo chính sách (giá cố định, phụ thu cuối tuần, mùa cao điểm, ngày lễ). Không nên viết các nhánh `if` trong `Reservation` hay trong service.
- **Cách làm:**
  - Interface `PricingStrategy` có hàm `nightlyRate(room, night)`, và hàm mặc định `calculate(room, from, to)` cộng giá các đêm.
  - Có bốn cài đặt: `FlatRatePricing`, `WeekendSurchargePricing` (phụ thu đêm thứ Sáu và thứ Bảy), `PeakSeasonPricing` (khoảng mùa có thể kéo sang năm sau), `HolidayPricing` (các ngày lễ dương lịch).
  - `PricingContext` giữ chiến lược đang dùng. `ReservationService` (báo giá) và `StayService` (tính tiền khi trả phòng) dùng chung một context.
- **Lợi ích:** quản lý đổi cách tính giá ngay trên tab Phòng, và báo giá lẫn tiền phòng khi trả đổi theo ngay, không cần sửa code.

### 5.3. Observer: trả phòng thì lập hóa đơn

- **Vấn đề:** trả phòng thuộc phân hệ 1, còn lập hóa đơn thuộc phân hệ 2. Hai phần do hai người viết, không nên phụ thuộc lớp cụ thể của nhau.
- **Cách làm:**
  - `StayService` cài đặt `CheckoutEventSource` (vai chủ thể). `InvoiceService` cài đặt `CheckoutListener` (vai người nghe). `HousekeepingService` là người nghe thứ hai, đưa phòng vừa trả vào danh sách chờ dọn.
  - `AppContext` gọi `invoices.registerWith(stays)` và `housekeeping.registerWith(stays)` để nối các bên.
  - Khi trả phòng, `StayService` lưu lượt đặt rồi phát `CheckoutEvent` mang tiền phòng đã tính. `InvoiceService.onCheckout` nhận sự kiện và lập hóa đơn.
  - Nếu một người nghe bị lỗi, phòng vẫn được trả, lỗi được báo lên, và có thể gọi `republishCheckout` để phát lại sự kiện. Phía hóa đơn bỏ qua sự kiện lặp, nên mỗi lượt đặt vẫn chỉ có một hóa đơn.
- **Lợi ích:** phân hệ 1 chỉ biết interface `CheckoutListener`. Có thể thêm người nghe khác (ví dụ gửi email cảm ơn) mà không sửa `StayService`.

### 5.4. Builder: dựng hóa đơn

- **Vấn đề:** hóa đơn có nhiều phần (tiền phòng, các dòng dịch vụ, giảm giá, thuế) và nhiều ràng buộc giữa các phần.
- **Cách làm:**
  - `Invoice.builder()` cho phép nạp từng phần: `fromCheckout(event)`, `addServiceUsage(usage)`, `discount(...)`, `taxRate(...)`.
  - `build()` kiểm tra toàn bộ ràng buộc rồi mới tạo đối tượng `Invoice` hoàn chỉnh.
  - `toBuilder()` dùng khi áp giảm giá: dựng lại hóa đơn từ bản cũ, thuế và tổng được tính lại.
- **Lợi ích:** không bao giờ tồn tại một hóa đơn dở dang hoặc sai tổng.

## 6. Giao tiếp giữa hai phân hệ

Hai phân hệ chỉ gặp nhau qua 5 kiểu dùng chung, được chốt trước khi viết code:

| Kiểu | Bên cài đặt | Bên dùng |
|---|---|---|
| `CheckoutEvent` (record) | Phân hệ 1 tạo | Phân hệ 2 đọc |
| `CheckoutListener` | Phân hệ 2 (`InvoiceService`), `HousekeepingService` | Phân hệ 1 gọi |
| `CheckoutEventSource` | Phân hệ 1 (`StayService`) | Phân hệ 2 đăng ký |
| `StayLookup` | Phân hệ 1 (`StayService`) | Phân hệ 2 (`ServiceUsageService`) kiểm tra khách đang ở |
| `StayInfo` (record) | Phân hệ 1 tạo | Phân hệ 2 đọc |

Nhờ vậy, test của phân hệ 2 dùng được bản giả (`FakeCheckoutEventSource`, `FakeStayLookup`) khi chưa có phân hệ 1. `HotelEndToEndTest` sau đó chạy cả hai phân hệ thật cùng nhau.

## 7. Lưu trữ dữ liệu

Mỗi loại dữ liệu nằm trong một file CSV, mã hóa UTF-8, trong thư mục cấu hình bởi `data.dir`:

| File | Nội dung |
|---|---|
| `rooms.csv` | Phòng |
| `guests.csv` | Khách |
| `reservations.csv` | Đặt phòng |
| `services.csv` | Danh mục dịch vụ |
| `service_usages.csv` | Các lần khách gọi dịch vụ |
| `invoices.csv`, `invoice_lines.csv` | Hóa đơn và các dòng dịch vụ của hóa đơn |
| `payments.csv` | Thanh toán |
| `users.csv` | Tài khoản đăng nhập |

- `CsvFile` đọc và ghi theo chuẩn RFC 4180, nên tên có dấu phẩy, dấu ngoặc kép hay xuống dòng vẫn lưu đúng.
- Mỗi lần ghi, chương trình ghi ra file tạm rồi mới thay file cũ, để lỗi giữa chừng không làm hỏng dữ liệu.
- Một dòng sai định dạng gây ra `DataAccessException`, trong thông báo có tên file và số dòng.
- `AbstractCsvRepository<T>` gom phần đọc/ghi chung. Mỗi repository con chỉ mô tả cách chuyển một đối tượng thành một dòng và ngược lại.

## 8. Đăng nhập và phân quyền

- **Lưu mật khẩu:** `users.csv` không chứa mật khẩu thô. Mỗi tài khoản có một muối ngẫu nhiên, mật khẩu được băm bằng PBKDF2-HMAC-SHA256 có sẵn trong JDK (lớp `PasswordHasher`).
- **Đăng nhập:** khi đăng nhập sai, dù là sai tên, sai mật khẩu hay tài khoản bị khóa, `AuthService` đều trả một thông báo chung, để không lộ tên đăng nhập nào đang tồn tại.
- **Phân quyền:**
  - Mỗi nhóm chức năng có một `Permission`, và mỗi `Role` giữ tập quyền của mình. Quản lý có mọi quyền.
  - `ScreenRegistry` khai báo mỗi tab cần quyền gì. `MainFrame` chỉ dựng những tab mà tài khoản đang đăng nhập được dùng.
  - Service kiểm tra quyền lần nữa qua interface `AccessControl` (do `AuthService` cài đặt) trước khi thay đổi dữ liệu hoặc thống kê doanh thu, nên gọi thẳng service cũng không vượt quyền được.

Tài khoản dùng thử: `admin` / `admin123` (Quản lý), `letan` / `letan123` (Lễ tân).

## 9. Kiểm thử

Bộ test có 223 test case trong 32 lớp test, chạy bằng `./mvnw test`.

| Nhóm | Ví dụ lớp test | Kiểm tra gì |
|---|---|---|
| Model | `ReservationTest`, `InvoiceBuilderTest`, `RoomFactoryTest`, `RoleTest` | Chuyển trạng thái, tính tiền hóa đơn, làm tròn thuế, factory, quyền theo vai trò |
| Lưu trữ | `CsvFileTest`, `CsvRepositoriesRoundTripTest`, `RoomReservationCsvTest`, `CsvUserRepositoryTest`, `SampleDataTest` | Ghi rồi đọc lại đúng, ký tự đặc biệt, báo lỗi có số dòng, dữ liệu mẫu đọc được |
| Service | `ReservationServiceTest`, `StayServiceTest`, `InvoiceServiceTest`, `PaymentServiceTest`, `AuthServiceTest`... | Từng use case, cả trường hợp hợp lệ lẫn bị từ chối |
| Tích hợp | `CheckoutObserverIntegrationTest`, `HotelEndToEndTest`, `AppContextTest`, `ServicePermissionTest` | Trả phòng sinh hóa đơn; quyền được chặn trong service; đi trọn một vòng từ đặt phòng tới doanh thu |
| Giao diện | `RoomScreensTest`, `CustomerScreensTest`, `ScreenRegistryTest`, `UiUtilsTest` | Gọi hàm của từng màn hình như khi bấm nút, kiểm tra kết quả và thông báo lỗi; mỗi vai trò thấy đúng các tab |

Ghi chú về cách test:

- Test dùng đồng hồ giả (`Clock`) nên kết quả không phụ thuộc ngày chạy.
- Test làm việc trên thư mục tạm chép từ `data/`, nên không làm bẩn dữ liệu mẫu.
- Test giao diện thay hộp thoại thật bằng `RecordingDialogs` để không bật cửa sổ khi chạy.

## 10. Hạn chế và hướng phát triển

- Cách tính giá phòng quản lý chọn trên tab Phòng chỉ áp dụng tới khi tắt chương trình, chưa được lưu lại. Danh sách phòng chờ dọn cũng chỉ nằm trong bộ nhớ.
- Giá ngày lễ mới có các ngày dương lịch, chưa có Tết Nguyên đán.
- Giờ nhận/trả phòng trong `app.properties` (`checkin.hour`, `checkout.hour`) mới được đọc và kiểm tra, chưa dùng để tính phụ thu nhận sớm hay trả muộn.
- Lượt đặt mà khách không đến vẫn giữ phòng cho tới khi lễ tân hủy; chưa có chức năng tự hủy.
- Dữ liệu CSV phù hợp với một máy dùng một lúc; nhiều máy cùng ghi một thư mục dữ liệu có thể ghi đè lẫn nhau.
- Chưa có màn hình quản lý tài khoản. Muốn thêm tài khoản thì dùng `AuthService.createUser`.
