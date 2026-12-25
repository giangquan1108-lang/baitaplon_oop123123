package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.RevenueReport;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvPaymentRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;

class RevenueServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 31);

    @TempDir
    Path dataDir;

    private MutableClock clock;
    private FakeStayLookup stays;
    private ServiceUsageService usages;
    private InvoiceService invoices;
    private PaymentService payments;
    private RevenueService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(LocalDateTime.of(2026, 11, 1, 8, 0));
        stays = new FakeStayLookup();
        CsvServiceItemRepository items = new CsvServiceItemRepository(dataDir);
        CsvServiceUsageRepository usageRepo = new CsvServiceUsageRepository(dataDir);
        new ServiceCatalogService(items, TestAccess.ALLOW_ALL).addService("BF01", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 100_000);
        usages = new ServiceUsageService(usageRepo, items, stays, clock, TestAccess.ALLOW_ALL);
        invoices = new InvoiceService(new CsvInvoiceRepository(dataDir), usageRepo, 0.1, clock, TestAccess.ALLOW_ALL);
        payments = new PaymentService(new CsvInvoiceRepository(dataDir), new CsvPaymentRepository(dataDir), clock, TestAccess.ALLOW_ALL);
        service = new RevenueService(new CsvInvoiceRepository(dataDir), new CsvPaymentRepository(dataDir), TestAccess.ALLOW_ALL);
    }

    /** Lập hóa đơn cho một đặt phòng, có thể kèm dịch vụ và giảm giá, rồi thanh toán vào thời điểm paidAt (nếu có). */
    private Invoice stay(String reservationId, long roomCharge, int breakfasts, long discount, LocalDateTime paidAt) {
        stays.checkIn(reservationId, "G0001", "101");
        if (breakfasts > 0) {
            usages.recordUsage(reservationId, "BF01", breakfasts);
        }
        stays.checkOut(reservationId);
        Invoice invoice = invoices.createInvoice(new CheckoutEvent(reservationId, "G0001", "101",
                LocalDate.of(2026, 11, 28), LocalDate.of(2026, 11, 30), roomCharge));
        if (discount > 0) {
            invoice = invoices.applyDiscount(invoice.getId(), discount);
        }
        if (paidAt != null) {
            clock.set(paidAt);
            payments.pay(invoice.getId(), PaymentMethod.CASH, invoice.getTotal());
        }
        return invoice;
    }

    @Test
    void sumsOnlyPaidInvoicesWithinRangeIncludingBoundaryDays() {
        // Trong khoảng: đúng ngày đầu (00:00) và đúng ngày cuối (23:59)
        stay("R1", 1_000_000, 2, 0, LocalDateTime.of(2026, 12, 1, 0, 0));
        stay("R2", 500_000, 0, 100_000, LocalDateTime.of(2026, 12, 31, 23, 59));
        // Ngoài khoảng
        stay("R3", 700_000, 0, 0, LocalDateTime.of(2026, 11, 30, 23, 59));
        stay("R4", 900_000, 0, 0, LocalDateTime.of(2027, 1, 1, 0, 0));
        // Chưa thanh toán
        stay("R5", 2_000_000, 1, 0, null);

        RevenueReport report = service.report(FROM, TO);

        assertEquals(2, report.invoiceCount());
        assertEquals(1_500_000, report.roomRevenue());
        assertEquals(200_000, report.serviceRevenue());
        assertEquals(100_000, report.discount());
        // R1: 1_200_000 + 120_000 thuế; R2: 400_000 + 40_000 thuế
        assertEquals(160_000, report.tax());
        assertEquals(1_760_000, report.total());
        assertEquals(FROM, report.from());
        assertEquals(TO, report.to());
    }

    @Test
    void singleDayRangeWorks() {
        stay("R1", 1_000_000, 0, 0, LocalDateTime.of(2026, 12, 10, 15, 0));

        assertEquals(1_100_000, service.report(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10)).total());
        assertEquals(0, service.report(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 11)).total());
    }

    @Test
    void emptyDataGivesZeroReport() {
        RevenueReport report = service.report(FROM, TO);

        assertEquals(0, report.invoiceCount());
        assertEquals(0, report.total());
    }

    @Test
    void rejectsReversedOrMissingRange() {
        assertThrows(ValidationException.class, () -> service.report(TO, FROM));
        assertThrows(ValidationException.class, () -> service.report(null, TO));
    }
}
