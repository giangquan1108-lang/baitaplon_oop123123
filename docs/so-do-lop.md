# Sơ đồ lớp

Sơ đồ viết bằng Mermaid; GitHub và phần lớn trình xem Markdown hiển thị trực tiếp. Mỗi sơ đồ chỉ ghi các thuộc tính và hàm chính.

## 1. Mô hình dữ liệu

```mermaid
classDiagram
    direction LR
    class Room {
        <<abstract>>
        -String number
        -long basePrice
        -boolean active
        +getType() RoomType*
        +getCapacity() int*
        +getAmenities() List~String~*
    }
    class StandardRoom
    class DeluxeRoom
    class SuiteRoom
    Room <|-- StandardRoom
    Room <|-- DeluxeRoom
    Room <|-- SuiteRoom

    class Reservation {
        -String id
        -String guestId
        -String roomNumber
        -RoomType roomType
        -long bookedBasePrice
        -LocalDate checkInDate
        -LocalDate checkOutDate
        -int numberOfGuests
        -ReservationStatus status
        -long roomCharge
        +book(...)$ Reservation
        +cancel()
        +checkIn(LocalDateTime)
        +checkOut(LocalDateTime, long)
        +blocks(LocalDate, LocalDate, LocalDate) boolean
        +bookedRoom() Room
    }
    class Guest {
        -String id
        -String fullName
        -String idNumber
        -String phone
        -String email
        -String nationality
    }
    class ServiceItem {
        -String code
        -String name
        -ServiceCategory category
        -long unitPrice
        -boolean active
    }
    class ServiceUsage {
        <<record>>
        reservationId
        serviceCode
        serviceName
        unitPrice
        quantity
        +amount() long
    }
    class Invoice {
        -String id
        -String reservationId
        -long roomCharge
        -List~InvoiceLine~ serviceLines
        -long discount
        -double taxRate
        -long tax
        -long total
        -InvoiceStatus status
        +builder()$ Builder
        +toBuilder() Builder
        +markPaid()
    }
    class InvoiceLine {
        <<record>>
        description
        quantity
        unitPrice
    }
    class Payment {
        <<record>>
        invoiceId
        method
        amountDue
        amountReceived
        +change() long
    }
    class User {
        -String username
        -Role role
        -String salt
        -String passwordHash
        -boolean active
        +has(Permission) boolean
    }

    Reservation --> Guest : guestId
    Reservation --> Room : roomNumber
    ServiceUsage --> Reservation : reservationId
    ServiceUsage --> ServiceItem : serviceCode
    Invoice --> Reservation : reservationId
    Invoice *-- InvoiceLine
    Payment --> Invoice : invoiceId
    User --> Role
```

Các kiểu liệt kê: `RoomType`, `ReservationStatus`, `ServiceCategory`, `InvoiceStatus`, `PaymentMethod`, `Role`, `Permission`. Các thực thể tham chiếu nhau bằng mã (như khóa ngoại), vì mỗi loại được lưu trong một file CSV riêng.

## 2. Factory Method: tạo phòng

```mermaid
classDiagram
    class RoomFactory {
        <<final>>
        +createRoom(RoomType, String, long, boolean)$ Room
    }
    class Room {
        <<abstract>>
    }
    RoomFactory ..> StandardRoom : tạo
    RoomFactory ..> DeluxeRoom : tạo
    RoomFactory ..> SuiteRoom : tạo
    Room <|-- StandardRoom
    Room <|-- DeluxeRoom
    Room <|-- SuiteRoom
    CsvRoomRepository ..> RoomFactory : đọc file
    RoomService ..> RoomFactory : thêm, đổi loại phòng
    Reservation ..> RoomFactory : bookedRoom()
```

## 3. Strategy: tính giá phòng

```mermaid
classDiagram
    class PricingStrategy {
        <<interface>>
        +getName() String
        +nightlyRate(Room, LocalDate) long
        +calculate(Room, LocalDate, LocalDate) long
    }
    class FlatRatePricing
    class WeekendSurchargePricing {
        -double surchargeRate
    }
    class PeakSeasonPricing {
        -MonthDay seasonStart
        -MonthDay seasonEnd
        -double surchargeRate
    }
    class HolidayPricing {
        -Set~MonthDay~ holidays
        -double surchargeRate
    }
    class PricingContext {
        -PricingStrategy strategy
        +setStrategy(PricingStrategy)
        +calculate(Room, LocalDate, LocalDate) long
    }
    PricingStrategy <|.. FlatRatePricing
    PricingStrategy <|.. WeekendSurchargePricing
    PricingStrategy <|.. PeakSeasonPricing
    PricingStrategy <|.. HolidayPricing
    PricingContext o-- PricingStrategy
    ReservationService --> PricingContext : báo giá
    StayService --> PricingContext : tính tiền khi trả phòng
    RoomService --> PricingContext : quản lý đổi cách tính
```

## 4. Observer: trả phòng thì lập hóa đơn

```mermaid
classDiagram
    class CheckoutEventSource {
        <<interface>>
        +addCheckoutListener(CheckoutListener)
        +removeCheckoutListener(CheckoutListener)
    }
    class CheckoutListener {
        <<interface>>
        +onCheckout(CheckoutEvent)
    }
    class StayLookup {
        <<interface>>
        +findActiveStay(String) Optional~StayInfo~
    }
    class CheckoutEvent {
        <<record>>
        reservationId
        guestId
        roomNumber
        checkInDate
        checkOutDate
        roomCharge
    }
    class StayService {
        -List~CheckoutListener~ listeners
        +checkIn(String) Reservation
        +checkOut(String) Reservation
        +republishCheckout(String)
    }
    class InvoiceService {
        +registerWith(CheckoutEventSource)
        +onCheckout(CheckoutEvent)
        +createInvoice(CheckoutEvent) Invoice
        +applyDiscount(String, long) Invoice
    }
    class HousekeepingService {
        -Set~String~ pending
        +onCheckout(CheckoutEvent)
        +listPending() List~String~
        +markCleaned(String)
    }
    class ServiceUsageService {
        +recordUsage(String, String, int) ServiceUsage
    }
    CheckoutEventSource <|.. StayService
    StayLookup <|.. StayService
    CheckoutListener <|.. InvoiceService
    CheckoutListener <|.. HousekeepingService
    StayService o-- CheckoutListener : báo cho
    StayService ..> CheckoutEvent : tạo
    InvoiceService ..> CheckoutEvent : đọc
    ServiceUsageService --> StayLookup : kiểm tra khách đang ở
```

`StayService` thuộc phân hệ 1, còn `InvoiceService` và `ServiceUsageService` thuộc phân hệ 2. Hai bên chỉ biết nhau qua ba interface ở hàng trên.

## 5. Builder: dựng hóa đơn

```mermaid
classDiagram
    class Invoice {
        +builder()$ Builder
        +toBuilder() Builder
    }
    class Builder {
        +id(String) Builder
        +fromCheckout(CheckoutEvent) Builder
        +addServiceUsage(ServiceUsage) Builder
        +addServiceLine(InvoiceLine) Builder
        +discount(long) Builder
        +taxRate(double) Builder
        +createdAt(LocalDateTime) Builder
        +build() Invoice
    }
    Invoice *-- Builder : lớp lồng
    Builder ..> Invoice : build()
    InvoiceService ..> Builder : lập hóa đơn, áp giảm giá
```

## 6. Tầng lưu trữ

```mermaid
classDiagram
    class AbstractCsvRepository~T~ {
        <<abstract>>
        -Path file
        +findAll() List~T~
        +save(T)
        #toRow(T) List~String~*
        #fromRow(Row) T*
        #keyOf(T) String*
        #nextId(String) String
    }
    class CsvFile {
        +read(Path, int)$ List~Row~
        +write(Path, List, List)$
    }
    class RoomRepository {
        <<interface>>
    }
    class ReservationRepository {
        <<interface>>
    }
    class InvoiceRepository {
        <<interface>>
    }
    AbstractCsvRepository ..> CsvFile
    AbstractCsvRepository <|-- CsvRoomRepository
    AbstractCsvRepository <|-- CsvReservationRepository
    AbstractCsvRepository <|-- CsvInvoiceRepository
    RoomRepository <|.. CsvRoomRepository
    ReservationRepository <|.. CsvReservationRepository
    InvoiceRepository <|.. CsvInvoiceRepository
```

Các repository còn lại (`CsvGuestRepository`, `CsvServiceItemRepository`, `CsvServiceUsageRepository`, `CsvPaymentRepository`, `CsvUserRepository`) có cùng cấu trúc.

## 7. Giao diện và phân quyền

```mermaid
classDiagram
    class AppContext {
        +getAuth() AuthService
        +getRooms() RoomService
        +getReservations() ReservationService
        +getStays() StayService
        +getInvoices() InvoiceService
        +getPricing() PricingContext
    }
    class AuthService {
        +login(String, String) User
        +logout()
        +hasPermission(Permission) boolean
        +require(Permission)
    }
    class AccessControl {
        <<interface>>
        +require(Permission)
    }
    class Screen {
        <<record>>
        title
        permission
        factory
        +isVisibleTo(User) boolean
    }
    class ScreenRegistry {
        +all()$ List~Screen~
        +visibleTo(User)$ List~Screen~
    }
    class MainFrame
    class LoginDialog
    class Refreshable {
        <<interface>>
        +refresh()
    }
    Main ..> AppContext
    Main ..> LoginDialog
    Main ..> MainFrame
    LoginDialog --> AuthService
    AccessControl <|.. AuthService
    RoomService --> AccessControl : hỏi quyền, các service khác cũng vậy
    MainFrame ..> ScreenRegistry
    ScreenRegistry *-- Screen
    Refreshable <|.. BookingPanel
    Refreshable <|.. StayPanel
    Refreshable <|.. InvoicePanel
    Refreshable <|.. RevenuePanel
```

Mỗi màn hình (`RoomPanel`, `BookingPanel`, `ReservationListPanel`, `StayPanel`, `GuestPanel`, `ServiceUsagePanel`, `ServiceCatalogPanel`, `InvoicePanel`, `RevenuePanel`, `HomePanel`) nhận `AppContext` và chỉ gọi service. Màn hình nào cài đặt `Refreshable` sẽ được tải lại dữ liệu mỗi khi người dùng chuyển sang tab đó.
