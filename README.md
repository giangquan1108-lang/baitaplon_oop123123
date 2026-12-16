# Quản lý khách sạn và đặt phòng

Bài tập lớn môn Lập trình hướng đối tượng – Đại học Bách khoa Hà Nội.

Phần mềm chạy trên máy tính, dùng cho lễ tân và quản lý của một khách sạn nhỏ: quản lý phòng, nhận đặt phòng, làm thủ tục nhận/trả phòng, ghi nhận dịch vụ khách gọi trong thời gian lưu trú và lập hóa đơn khi khách rời đi.

> Trạng thái: đang phát triển. Các mục đánh dấu *(dự kiến)* sẽ được cập nhật lại khi có code.

## Thành viên

| Thành viên | MSSV | Phân hệ phụ trách |
|---|---|---|
| Họ tên thành viên 1 | 2023xxxx | Phòng và đặt phòng |
| Họ tên thành viên 2 | 2023xxxx | Khách hàng, dịch vụ và hóa đơn |

## Tác nhân

- **Lễ tân**: tìm phòng trống, đặt/hủy phòng, nhận phòng, trả phòng, ghi dịch vụ cho khách, thu tiền.
- **Quản lý**: có toàn bộ quyền của lễ tân, thêm vào đó là quản lý danh sách phòng, bảng giá dịch vụ và xem doanh thu.

Mỗi tác nhân đăng nhập bằng tài khoản riêng, giao diện chỉ hiện những chức năng thuộc quyền của tài khoản đó.

## Chức năng chính

### Phân hệ 1 – Phòng và đặt phòng

| Mã | Use Case | Tác nhân |
|---|---|---|
| UC01 | Quản lý danh sách phòng (thêm, sửa, ngừng sử dụng) | Quản lý |
| UC02 | Tìm phòng trống theo loại phòng và khoảng ngày | Lễ tân |
| UC03 | Đặt phòng | Lễ tân |
| UC04 | Hủy đặt phòng | Lễ tân |
| UC05 | Nhận phòng (check-in) | Lễ tân |
| UC06 | Trả phòng (check-out) | Lễ tân |

Phòng có ba loại: Standard, Deluxe và Suite. Mỗi loại có giá cơ bản, sức chứa và tiện nghi khác nhau.

### Phân hệ 2 – Khách hàng, dịch vụ và hóa đơn

| Mã | Use Case | Tác nhân |
|---|---|---|
| UC07 | Quản lý hồ sơ khách (thêm, sửa, tìm kiếm) | Lễ tân |
| UC08 | Ghi nhận dịch vụ phòng khách gọi (ăn uống, giặt là, ...) | Lễ tân |
| UC09 | Quản lý danh mục và giá dịch vụ | Quản lý |
| UC10 | Lập hóa đơn khi trả phòng | Lễ tân |
| UC11 | Thanh toán hóa đơn | Lễ tân |
| UC12 | Thống kê doanh thu theo khoảng thời gian | Quản lý |

Hai phân hệ gặp nhau ở bước trả phòng: phân hệ 1 kết thúc lượt lưu trú, phân hệ 2 tổng hợp tiền phòng và tiền dịch vụ thành hóa đơn. Việc gọi qua lại giữa hai bên đi qua interface để mỗi người có thể sửa phần của mình mà không ảnh hưởng người kia.

## Công nghệ sử dụng

- Java 17
- Java Swing cho giao diện
- Maven để build và quản lý thư viện
- JUnit 5 để viết unit test
- Dữ liệu lưu bằng file CSV trong thư mục `data/`

## Cấu trúc thư mục *(dự kiến)*

```
OOP-BTL/
├── config/
│   └── app.properties        # cấu hình: đường dẫn dữ liệu, giờ nhận/trả phòng, thuế...
├── data/                     # dữ liệu mẫu dạng CSV
│   ├── rooms.csv
│   ├── guests.csv
│   ├── reservations.csv
│   ├── services.csv
│   └── users.csv
├── docs/                     # báo cáo, sơ đồ UML
├── src/
│   ├── main/java/vn/edu/hust/hotel/
│   │   ├── Main.java
│   │   ├── model/            # lớp thực thể: Room, Guest, Reservation, Invoice...
│   │   ├── repository/       # đọc/ghi file CSV
│   │   ├── service/          # xử lý nghiệp vụ, kiểm tra quy tắc
│   │   ├── ui/               # các màn hình Swing
│   │   ├── config/           # đọc file cấu hình
│   │   └── exception/        # ngoại lệ riêng của chương trình
│   └── test/java/vn/edu/hust/hotel/
├── .mvn/wrapper/             # cấu hình Maven Wrapper
├── mvnw, mvnw.cmd            # chạy Maven không cần cài đặt
├── pom.xml
└── README.md
```

Chương trình chia làm 3 tầng, lệnh chỉ đi theo một chiều:

```
ui  ──►  service  ──►  repository  ──►  file CSV
```

Tầng `ui` không đọc file trực tiếp, tầng `repository` không chứa quy tắc nghiệp vụ. Lớp thực thể trong `model` được cả ba tầng dùng chung.

## Mẫu thiết kế

| Mẫu | Phân hệ | Dùng để làm gì |
|---|---|---|
| Factory Method | 1 | Tạo đối tượng `StandardRoom`, `DeluxeRoom`, `SuiteRoom` từ loại phòng đọc trong file, nơi gọi không cần biết lớp cụ thể |
| Strategy | 1 | Tính giá phòng theo từng cách (ngày thường, cuối tuần, mùa cao điểm); đổi cách tính mà không phải sửa `Reservation` |
| Observer | 2 | Khi lễ tân trả phòng, bộ xử lý check-out phát sự kiện, phía hóa đơn nhận sự kiện và tự lập hóa đơn |
| Builder | 2 | Dựng hóa đơn từng phần: tiền phòng, các dòng dịch vụ, giảm giá, thuế, rồi mới tạo đối tượng `Invoice` hoàn chỉnh |

Observer cũng là chỗ nối hai phân hệ: bộ xử lý check-out của phân hệ 1 chỉ biết interface người nghe, không phụ thuộc vào lớp hóa đơn của phân hệ 2.

## Cài đặt và chạy

### Yêu cầu

- JDK 17 trở lên (kiểm tra bằng `java -version`), biến môi trường `JAVA_HOME` trỏ tới thư mục JDK

Không cần cài Maven: dự án có sẵn Maven Wrapper (`mvnw`, `mvnw.cmd`), lần chạy đầu tiên sẽ tự tải Maven về máy. Trên Windows dùng `mvnw.cmd` (CMD/PowerShell) hoặc `./mvnw` (Git Bash).

### Lấy mã nguồn

```bash
git clone <địa chỉ repo>
cd OOP-BTL
```

### Build

```bash
./mvnw clean package
```

Lệnh này biên dịch, chạy toàn bộ test và tạo file `target/hotel-management.jar`.

### Chạy chương trình

Chạy từ thư mục gốc của dự án, để chương trình tìm thấy `config/` và `data/`:

```bash
java -jar target/hotel-management.jar
```

Nếu muốn mang sang máy khác, chỉ cần chép file jar cùng hai thư mục `config/` và `data/` vào chung một thư mục rồi chạy lệnh trên trong thư mục đó. Mọi đường dẫn trong chương trình đều là đường dẫn tương đối.

Có thể chạy thẳng từ IDE (IntelliJ IDEA, VS Code, Eclipse) bằng cách mở lớp `Main` và bấm Run, với thư mục làm việc là thư mục gốc dự án.

### Tài khoản dùng thử *(dự kiến)*

| Tên đăng nhập | Mật khẩu | Vai trò |
|---|---|---|
| `admin` | `admin123` | Quản lý |
| `letan` | `letan123` | Lễ tân |

Tài khoản được khai báo trong `data/users.csv`.

## Chạy test

```bash
./mvnw test
```

Chỉ chạy test của một lớp:

```bash
./mvnw test -Dtest=AppConfigTest
```

## File cấu hình

Các giá trị có thể thay đổi mà không cần sửa code được đặt trong `config/app.properties`, ví dụ:

```properties
data.dir=data
checkin.hour=14
checkout.hour=12
tax.rate=0.10
```

## Quy trình làm việc với Git

- `main`: chỉ chứa code đã chạy ổn định, dùng để nộp bài.
- `develop`: nhánh tích hợp code của hai thành viên.
- `feature/<tên-chức-năng>`: mỗi chức năng làm trên một nhánh riêng, xong thì tạo merge request vào `develop`.

Commit message viết ngắn gọn, bắt đầu bằng loại thay đổi:

```
feat: thêm chức năng hủy đặt phòng
fix: sửa lỗi tính sai số đêm khi trả phòng sớm
test: thêm test cho InvoiceService
docs: cập nhật sơ đồ lớp
```

## Tài liệu

Báo cáo, sơ đồ lớp, sơ đồ tuần tự và kịch bản demo nằm trong thư mục `docs/` *(dự kiến)*.
