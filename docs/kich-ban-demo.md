# Kịch bản demo

Kịch bản đi qua đủ 12 use case và 4 mẫu thiết kế trên dữ liệu mẫu trong `data/`, mất khoảng 10 phút.

## Chuẩn bị

1. Build và chạy từ thư mục gốc dự án:

   ```bash
   ./mvnw clean package
   java -jar target/hotel-management.jar
   ```

2. Nên chép một bản dự phòng của thư mục `data/` trước khi demo. Mọi thao tác ghi thẳng vào các file CSV; muốn demo lại từ đầu thì chép bản dự phòng đè lên.

Trong kịch bản, "hôm nay" là ngày chạy demo, ký hiệu **N**. N+1 là ngày mai, N+3 là ba ngày sau, cứ thế. Ngày nhập theo dạng `dd/MM/yyyy`.

## Phần 1. Lễ tân (đăng nhập `letan` / `letan123`)

1. **Phân quyền.** Sau khi đăng nhập, cửa sổ chính chỉ có 7 tab. Không có tab Phòng, Danh mục dịch vụ, Doanh thu, vì lễ tân không có các quyền đó.

2. **UC07, thêm khách.** Vào tab *Khách hàng* và nhập:
   - Họ tên: `Phạm Thị Hồng`
   - CCCD: `079300112233`
   - Điện thoại: `0901 234 567`

   Bấm *Thêm khách*. Sau đó gõ `hong` (không dấu) vào ô tìm kiếm rồi bấm *Tìm*: khách vừa thêm vẫn hiện ra.
   - Thử lỗi: bấm *Thêm khách* thêm lần nữa với cùng số CCCD. Chương trình báo số giấy tờ đã thuộc về khách khác.

3. **UC02, tìm phòng trống.** Vào tab *Đặt phòng* và nhập:
   - Loại phòng: `Deluxe`
   - Nhận phòng: N, trả phòng: N+2
   - Số khách: `2`

   Bấm *Tìm phòng trống*. Bảng hiện các phòng 201, 202, 203 kèm tiền phòng dự kiến.
   - Thử lỗi: nhập ngày `31/02/2026`. Chương trình báo sai định dạng ngày.

4. **UC03, đặt phòng.** Chọn phòng 201, chọn khách *Phạm Thị Hồng*, bấm *Đặt phòng đã chọn*. Chương trình báo mã đặt phòng, và phòng 201 biến khỏi danh sách phòng trống.

5. **UC04, hủy đặt phòng.**
   - Đặt thêm phòng 101 cho một khách bất kỳ, từ N+3 đến N+4.
   - Vào tab *Danh sách đặt phòng*, chọn lượt đó, bấm *Hủy đặt phòng đã chọn* rồi xác nhận. Trạng thái chuyển thành *Đã hủy*.

6. **UC05, nhận phòng.** Vào tab *Nhận / Trả phòng*, chọn lượt phòng 201 trong *Chờ nhận phòng*, bấm *Nhận phòng*. Lượt này chuyển xuống *Khách đang ở*.

7. **UC08, ghi dịch vụ.** Vào tab *Dịch vụ phòng*, ghi hai lần:
   - Chọn *Phòng 201 – Phạm Thị Hồng*, dịch vụ `BF01 – Bữa sáng buffet`, số lượng `2`, bấm *Ghi nhận*.
   - Ghi thêm `LD01` số lượng `1`.

   Tổng tiền dịch vụ hiện ở cuối bảng. Dịch vụ `RS02 – Bia lon` không có trong danh sách chọn vì đã ngừng cung cấp.

8. **UC06 + UC10, trả phòng và hóa đơn tự lập (Observer, Builder).** Vào tab *Nhận / Trả phòng*, chọn phòng 201, bấm *Trả phòng*.
   - Vì trả trong ngày nhận nên chương trình tính tối thiểu 1 đêm.
   - Thông báo hiện luôn mã hóa đơn và tổng tiền. Đây là phân hệ 2 tự lập hóa đơn khi nhận sự kiện trả phòng (Observer).
   - Phòng 201 hiện ở dòng *Phòng chờ dọn* cuối màn hình: đây là người nghe thứ hai của cùng sự kiện. Bấm *Đã dọn xong* để bỏ khỏi danh sách.

9. **UC10 + UC11, giảm giá và thanh toán.** Vào tab *Hóa đơn*. Hóa đơn vừa lập hiện ở bên phải, có tiền phòng, các dòng dịch vụ, thuế 10% và tổng.
   - Nhập giảm giá `50.000`, bấm *Áp dụng giảm giá*. Thuế và tổng được tính lại (Builder dựng lại hóa đơn).
   - Chọn *Tiền mặt*, nhập số tiền khách đưa lớn hơn tổng, bấm *Thanh toán* rồi xác nhận. Chương trình báo tiền thối.
   - Bỏ chọn *Chỉ hóa đơn chưa thanh toán* để thấy hóa đơn đã chuyển sang *Đã thanh toán*.
   - Thử lỗi: tạo thêm một hóa đơn khác, chọn *Thẻ* và nhập dư tiền. Chương trình báo thẻ phải đúng số tiền.

10. **Trang chủ.** Các con số tổng quan được cập nhật. Bấm *Đăng xuất*.

## Phần 2. Quản lý (đăng nhập `admin` / `admin123`)

1. **Phân quyền.** Cửa sổ chính có đủ 10 tab.

2. **UC01, quản lý phòng.** Vào tab *Phòng*.
   - Thêm phòng `105`, loại Standard, giá `520.000`.
   - Chọn phòng 105, đổi loại thành Deluxe, bấm *Cập nhật*. Sức chứa và tiện nghi đổi theo loại (Factory Method tạo lại đúng lớp phòng).
   - Bấm *Ngừng sử dụng*, rồi *Dùng lại*.
   - Thử lỗi: đặt phòng 202 cho ngày mai ở tab *Đặt phòng*, rồi thử ngừng sử dụng phòng 202. Chương trình từ chối vì phòng còn lượt đặt chưa kết thúc.

3. **Strategy, đổi cách tính giá.**
   - Ở tab *Đặt phòng*, tìm phòng Deluxe cho khoảng có đêm thứ Sáu và thứ Bảy, rồi ghi lại tiền dự kiến.
   - Ở tab *Phòng*, chọn cách tính *Phụ thu cuối tuần 20%* và bấm *Áp dụng*.
   - Tìm lại cùng khoảng ngày: tiền dự kiến tăng 20% cho các đêm cuối tuần, không cần sửa code.
   - Có thể chọn thêm *Phụ thu ngày lễ 50%* rồi tìm phòng cho đêm 01/01 để thấy giá đổi theo ngày lễ.

4. **UC09, danh mục dịch vụ.** Vào tab *Danh mục dịch vụ*.
   - Thêm `SP02 – Xông hơi`, nhóm Spa, giá `200.000`.
   - Sửa giá `RS01`. Các lần dùng dịch vụ đã ghi trước đó vẫn giữ giá cũ, vì giá được chốt lúc ghi.
   - Bấm *Ngừng cung cấp* cho `SP02`. Dịch vụ này biến khỏi danh sách chọn ở tab *Dịch vụ phòng*.

5. **UC12, doanh thu.** Vào tab *Doanh thu*, để khoảng ngày mặc định (đầu tháng tới hôm nay) và bấm *Xem thống kê*. Số hóa đơn đã thanh toán và tổng doanh thu khớp với phần thanh toán ở Phần 1, tách riêng tiền phòng, dịch vụ, giảm giá và thuế.

## Kiểm thử tự động

Chạy `./mvnw test`: 223 test đều qua. Các bước của kịch bản trên đều đã có test tự động tương ứng:

- `RoomScreensTest`, `CustomerScreensTest`: thao tác trên từng màn hình.
- `HotelEndToEndTest`: đi trọn một vòng từ đặt phòng tới doanh thu.
