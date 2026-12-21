package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.RevenueReport;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvReservationRepository;
import vn.edu.hust.hotel.service.pricing.WeekendSurchargePricing;

/**
 * Trọn một lượt khách qua cả hai phân hệ, dùng service và file CSV thật:
 * đặt phòng → nhận phòng → gọi dịch vụ → trả phòng → hóa đơn tự lập → giảm giá → thanh toán → doanh thu.
 */
class HotelEndToEndTest {

    @TempDir
    Path dataDir;

    @Test
    void fullGuestJourneyAcrossBothSubsystems() {
        // Thứ Năm 17/12/2026.
        HotelFixture hotel = new HotelFixture(dataDir, LocalDateTime.of(2026, 12, 17, 10, 0));
        hotel.pricing.setStrategy(new WeekendSurchargePricing(0.2));
        hotel.invoices.registerWith(hotel.stays);
        String guestId = hotel.guests.addGuest("Trần Thị Bình", "031185004321", "0987654321", "", "Việt Nam").getId();
        hotel.rooms.addRoom("201", RoomType.DELUXE, 800_000);
        hotel.catalog.addService("BF01", "Bữa sáng buffet", ServiceCategory.FOOD_BEVERAGE, 150_000);

        // UC02 + UC03: tìm phòng trống rồi đặt, báo giá 800 + 960 + 960.
        assertEquals(1, hotel.reservations.findAvailableRooms(RoomType.DELUXE,
                LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 20), 2).size());
        assertEquals(2_720_000, hotel.reservations.quote("201",
                LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 20)));
        Reservation booking = hotel.reservations.book(guestId, "201",
                LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 20), 2);

        // Chưa nhận phòng thì chưa ghi dịch vụ được.
        assertThrows(ValidationException.class, () -> hotel.usages.recordUsage(booking.getId(), "BF01", 1));

        // UC05 + UC08.
        hotel.clock.set(LocalDateTime.of(2026, 12, 17, 14, 0));
        hotel.stays.checkIn(booking.getId());
        hotel.clock.set(LocalDateTime.of(2026, 12, 18, 7, 30));
        hotel.usages.recordUsage(booking.getId(), "BF01", 2);

        // UC06 → UC10: trả phòng phát sự kiện, phân hệ 2 tự lập hóa đơn.
        hotel.clock.set(LocalDateTime.of(2026, 12, 20, 11, 0));
        Reservation out = hotel.stays.checkOut(booking.getId());
        assertEquals(2_720_000, out.getRoomCharge());
        assertThrows(ValidationException.class, () -> hotel.usages.recordUsage(booking.getId(), "BF01", 1));

        Invoice invoice = hotel.invoices.findByReservation(booking.getId()).orElseThrow();
        assertEquals(guestId, invoice.getGuestId());
        assertEquals("201", invoice.getRoomNumber());
        assertEquals(2_720_000, invoice.getRoomCharge());
        assertEquals(300_000, invoice.getServiceTotal());

        // Giảm giá rồi thanh toán: (3_020_000 - 20_000) * 1.1 = 3_300_000.
        invoice = hotel.invoices.applyDiscount(invoice.getId(), 20_000);
        assertEquals(300_000, invoice.getTax());
        assertEquals(3_300_000, invoice.getTotal());
        Payment payment = hotel.payments.pay(invoice.getId(), PaymentMethod.CASH, 3_500_000);
        assertEquals(200_000, payment.change());

        // UC12.
        RevenueReport report = hotel.revenue.report(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 20));
        assertEquals(1, report.invoiceCount());
        assertEquals(2_720_000, report.roomRevenue());
        assertEquals(300_000, report.serviceRevenue());
        assertEquals(20_000, report.discount());
        assertEquals(3_300_000, report.total());

        // Đọc lại từ file: dữ liệu của cả hai phân hệ còn nguyên.
        assertEquals(ReservationStatus.CHECKED_OUT,
                new CsvReservationRepository(dataDir).findById(booking.getId()).orElseThrow().getStatus());
        assertTrue(new CsvInvoiceRepository(dataDir).findById(invoice.getId()).orElseThrow().isPaid());
        assertEquals(1, new CsvInvoiceRepository(dataDir).findAll().size());
    }
}
