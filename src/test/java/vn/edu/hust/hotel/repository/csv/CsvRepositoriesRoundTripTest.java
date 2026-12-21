package vn.edu.hust.hotel.repository.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.DataAccessException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.InvoiceLine;
import vn.edu.hust.hotel.model.InvoiceStatus;
import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.model.ServiceUsage;

/**
 * Điểm tích hợp "Lưu trữ": ghi bằng một bộ repository, khởi tạo bộ mới trên cùng thư mục và đọc lại.
 */
class CsvRepositoriesRoundTripTest {

    @TempDir
    Path dataDir;

    private static final LocalDateTime AT = LocalDateTime.of(2026, 12, 3, 9, 30, 15);

    @Test
    void guestsSurviveReload() {
        Guest tricky = new Guest("G0001", "Đỗ \"Bé\" Thu Hà, Jr.", "001090012345", "0912345678",
                "ha@example.com", "Việt Nam");
        Guest plain = new Guest("G0002", "Trần Bình", "C1234567", "", "", "");
        CsvGuestRepository repo = new CsvGuestRepository(dataDir);
        repo.save(tricky);
        repo.save(plain);

        CsvGuestRepository reloaded = new CsvGuestRepository(dataDir);

        assertEquals(List.of(tricky, plain), reloaded.findAll());
        assertEquals("G0003", reloaded.nextId());
    }

    @Test
    void saveReplacesExistingEntityInsteadOfDuplicating() {
        CsvGuestRepository repo = new CsvGuestRepository(dataDir);
        repo.save(new Guest("G0001", "Tên cũ", "001090012345", "", "", ""));
        repo.save(new Guest("G0001", "Tên mới", "001090012345", "", "", ""));

        List<Guest> all = new CsvGuestRepository(dataDir).findAll();

        assertEquals(1, all.size());
        assertEquals("Tên mới", all.get(0).getFullName());
    }

    @Test
    void serviceItemsSurviveReload() {
        ServiceItem item = new ServiceItem("LD01", "Giặt ủi, sấy khô", ServiceCategory.LAUNDRY, 50_000, false);
        new CsvServiceItemRepository(dataDir).save(item);

        assertEquals(item, new CsvServiceItemRepository(dataDir).findByCode("LD01").orElseThrow());
    }

    @Test
    void serviceUsagesSurviveReload() {
        ServiceUsage usage = new ServiceUsage("SU0001", "R001", "BF01", "Bữa sáng \"buffet\", 2 người", 150_000, 2, AT);
        CsvServiceUsageRepository repo = new CsvServiceUsageRepository(dataDir);
        repo.save(usage);
        repo.save(new ServiceUsage("SU0002", "R002", "BF01", "Bữa sáng", 150_000, 1, AT));

        CsvServiceUsageRepository reloaded = new CsvServiceUsageRepository(dataDir);

        assertEquals(List.of(usage), reloaded.findByReservationId("R001"));
        assertEquals("SU0003", reloaded.nextId());
    }

    @Test
    void invoicesWithLinesSurviveReload() {
        Invoice invoice = Invoice.builder()
                .id("INV0001").reservationId("R001").guestId("G0001").roomNumber("101")
                .stayPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3))
                .roomCharge(1_000_000)
                .addServiceLine(new InvoiceLine("Bữa sáng, \"buffet\"", 2, 150_000))
                .addServiceLine(new InvoiceLine("Giặt ủi", 1, 50_000))
                .discount(50_000).taxRate(0.1).createdAt(AT)
                .build();
        Invoice other = Invoice.builder()
                .id("INV0002").reservationId("R002").guestId("G0002").roomNumber("202")
                .stayPeriod(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4))
                .roomCharge(800_000).taxRate(0.08).createdAt(AT).status(InvoiceStatus.PAID)
                .build();
        CsvInvoiceRepository repo = new CsvInvoiceRepository(dataDir);
        repo.save(invoice);
        repo.save(other);

        CsvInvoiceRepository reloaded = new CsvInvoiceRepository(dataDir);
        Invoice loaded = reloaded.findById("INV0001").orElseThrow();

        assertEquals(invoice.getServiceLines(), loaded.getServiceLines());
        assertEquals(invoice.getTotal(), loaded.getTotal());
        assertEquals(invoice.getTax(), loaded.getTax());
        assertEquals(invoice.getDiscount(), loaded.getDiscount());
        assertEquals(invoice.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(InvoiceStatus.UNPAID, loaded.getStatus());
        assertEquals(InvoiceStatus.PAID, reloaded.findByReservationId("R002").orElseThrow().getStatus());
        assertTrue(reloaded.findByReservationId("R002").orElseThrow().getServiceLines().isEmpty());
        assertEquals("INV0003", reloaded.nextId());
    }

    @Test
    void paymentsSurviveReload() {
        Payment payment = new Payment("PAY0001", "INV0001", PaymentMethod.CASH, 1_375_000, 1_500_000, AT);
        new CsvPaymentRepository(dataDir).save(payment);

        assertEquals(payment, new CsvPaymentRepository(dataDir).findByInvoiceId("INV0001").orElseThrow());
    }

    @Test
    void corruptValueReportsFileAndLine() throws IOException {
        Files.writeString(dataDir.resolve(CsvServiceItemRepository.FILE_NAME),
                "code,name,category,unit_price,active\nBF01,Bữa sáng,FOOD_BEVERAGE,mot tram,true\n",
                StandardCharsets.UTF_8);

        DataAccessException e = assertThrows(DataAccessException.class,
                () -> new CsvServiceItemRepository(dataDir).findAll());
        assertTrue(e.getMessage().contains("services.csv dòng 2"), e.getMessage());
    }
}
