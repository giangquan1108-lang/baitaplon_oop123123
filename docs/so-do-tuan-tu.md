# Sơ đồ tuần tự

## 1. Đăng nhập

```mermaid
sequenceDiagram
    actor U as Người dùng
    participant L as LoginDialog
    participant A as AuthService
    participant R as CsvUserRepository
    participant H as PasswordHasher
    participant M as MainFrame

    U->>L: nhập tên, mật khẩu, bấm Đăng nhập
    L->>A: login(username, password)
    A->>R: findByUsername(tên đã chuẩn hóa)
    R-->>A: User (muối, mật khẩu đã băm)
    A->>H: matches(password, salt, hash)
    H-->>A: true
    A-->>L: User
    L-->>U: đóng hộp thoại
    U->>M: mở cửa sổ chính
    M->>M: ScreenRegistry.visibleTo(user) → chỉ dựng các tab được phép
```

Nếu sai tên, sai mật khẩu hoặc tài khoản bị khóa, `AuthService` ném `AuthenticationException` với một thông báo chung. `LoginDialog` hiện thông báo đó và cho nhập lại.

## 2. Tìm phòng trống và đặt phòng (UC02, UC03)

```mermaid
sequenceDiagram
    actor U as Lễ tân
    participant P as BookingPanel
    participant S as ReservationService
    participant C as PricingContext
    participant RR as ReservationRepository

    U->>P: chọn loại phòng, ngày, số khách, bấm Tìm
    P->>S: findAvailableRooms(type, from, to, guests)
    S->>RR: findAll()
    S-->>P: danh sách phòng trống
    loop mỗi phòng
        P->>S: quote(roomNumber, from, to)
        S->>C: calculate(room, from, to)
        C-->>S: tiền phòng dự kiến
    end
    P-->>U: bảng phòng trống kèm tiền dự kiến
    U->>P: chọn phòng, chọn khách, bấm Đặt phòng
    P->>S: book(guestId, roomNumber, from, to, guests)
    S->>S: kiểm tra khách, ngày, sức chứa, trùng lịch
    S->>RR: save(Reservation ở trạng thái BOOKED)
    S-->>P: Reservation
    P-->>U: báo mã đặt phòng
```

## 3. Trả phòng và tự lập hóa đơn (UC06, UC10), mẫu Observer

```mermaid
sequenceDiagram
    actor U as Lễ tân
    participant P as StayPanel
    participant St as StayService
    participant C as PricingContext
    participant RR as ReservationRepository
    participant I as InvoiceService
    participant UR as ServiceUsageRepository
    participant IR as InvoiceRepository

    U->>P: chọn khách đang ở, bấm Trả phòng
    P->>St: checkOut(reservationId)
    St->>C: calculate(phòng, ngày nhận thực tế, hôm nay)
    C-->>St: tiền phòng (tối thiểu 1 đêm)
    St->>RR: save(Reservation ở trạng thái CHECKED_OUT)
    St->>I: onCheckout(CheckoutEvent)
    Note over St,I: StayService chỉ biết interface CheckoutListener
    I->>IR: findByReservationId(...)
    IR-->>I: chưa có hóa đơn
    I->>UR: findByReservationId(...)
    UR-->>I: các lần dùng dịch vụ
    I->>I: Invoice.builder().fromCheckout(event).addServiceUsage(...).taxRate(...).build()
    I->>IR: save(Invoice chưa thanh toán)
    St-->>P: Reservation
    P->>I: findByReservation(reservationId)
    P-->>U: báo tiền phòng và mã hóa đơn vừa lập
```

## 4. Thanh toán (UC11)

```mermaid
sequenceDiagram
    actor U as Lễ tân
    participant P as InvoicePanel
    participant Pay as PaymentService
    participant IR as InvoiceRepository
    participant PR as PaymentRepository

    U->>P: chọn hóa đơn, hình thức, số tiền khách đưa, bấm Thanh toán
    P->>Pay: pay(invoiceId, method, amountReceived)
    Pay->>IR: findById(invoiceId)
    Pay->>PR: findByInvoiceId(invoiceId)
    Pay->>Pay: kiểm tra chưa thanh toán, đủ tiền, thẻ/chuyển khoản phải đúng số tiền
    Pay->>PR: save(Payment)
    Pay->>IR: save(Invoice đã markPaid)
    Pay-->>P: Payment
    P-->>U: báo tiền thối = amountReceived − amountDue
```

Bản ghi thanh toán được lưu trước hóa đơn. Nếu bước ghi hóa đơn bị lỗi, bản ghi thanh toán vẫn còn, nên hóa đơn không bị thu tiền lần hai.

## 5. Ghi nhận dịch vụ (UC08)

```mermaid
sequenceDiagram
    actor U as Lễ tân
    participant P as ServiceUsagePanel
    participant S as ServiceUsageService
    participant L as StayLookup (StayService)
    participant IT as ServiceItemRepository
    participant UR as ServiceUsageRepository

    U->>P: chọn lượt đang ở, dịch vụ, số lượng, bấm Ghi nhận
    P->>S: recordUsage(reservationId, serviceCode, quantity)
    S->>L: findActiveStay(reservationId)
    L-->>S: StayInfo (khách đang ở)
    S->>IT: findByCode(serviceCode)
    IT-->>S: ServiceItem đang cung cấp
    S->>UR: save(ServiceUsage, chốt tên và đơn giá)
    S-->>P: ServiceUsage
    P-->>U: cập nhật bảng và tổng tiền dịch vụ
```
