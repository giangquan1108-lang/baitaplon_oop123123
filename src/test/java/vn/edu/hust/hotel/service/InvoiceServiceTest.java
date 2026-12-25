package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.InvoiceStatus;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvPaymentRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;

class InvoiceServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 11, 45);

    @TempDir
    Path dataDir;

    private FakeStayLookup stays;
    private ServiceUsageService usageService;
    private InvoiceService service;
    private MutableClock clock;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(NOW);
        stays = new FakeStayLookup();
        CsvServiceItemRepository items = new CsvServiceItemRepository(dataDir);
        CsvServiceUsageRepository usages = new CsvServiceUsageRepository(dataDir);
        new ServiceCatalogService(items, TestAccess.ALLOW_ALL).addService("BF01", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 150_000);
        new ServiceCatalogService(items, TestAccess.ALLOW_ALL).addService("LD01", "Giặt ủi", ServiceCategory.LAUNDRY, 50_000);
        usageService = new ServiceUsageService(usages, items, stays, clock, TestAccess.ALLOW_ALL);
        service = new InvoiceService(new CsvInvoiceRepository(dataDir), usages, 0.1, clock, TestAccess.ALLOW_ALL);
    }

    private static CheckoutEvent checkout(String reservationId, long roomCharge) {
        return new CheckoutEvent(reservationId, "G0001", "101",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), roomCharge);
    }

    @Test
    void createsInvoiceWithRoomChargeAndRecordedServices() {
        stays.checkIn("R001", "G0001", "101");
        usageService.recordUsage("R001", "BF01", 2);
        usageService.recordUsage("R001", "LD01", 1);
        stays.checkIn("R002", "G0002", "102");
        usageService.recordUsage("R002", "BF01", 5);

        Invoice invoice = service.createInvoice(checkout("R001", 1_000_000));

        assertEquals("INV0001", invoice.getId());
        assertEquals(2, invoice.getServiceLines().size());
        assertEquals(350_000, invoice.getServiceTotal());
        assertEquals(135_000, invoice.getTax());
        assertEquals(1_485_000, invoice.getTotal());
        assertEquals(NOW, invoice.getCreatedAt());
        assertEquals(InvoiceStatus.UNPAID, invoice.getStatus());
    }

    @Test
    void secondEventForSameReservationReturnsExistingInvoice() {
        Invoice first = service.createInvoice(checkout("R001", 1_000_000));

        Invoice second = service.createInvoice(checkout("R001", 9_999_999));

        assertEquals(first.getId(), second.getId());
        assertEquals(1_100_000, second.getTotal());
        assertEquals(1, service.listAll().size());
    }

    @Test
    void appliesDiscountToUnpaidInvoiceAndRecomputesTotals() {
        Invoice invoice = service.createInvoice(checkout("R001", 1_000_000));

        Invoice discounted = service.applyDiscount(invoice.getId(), 200_000);

        assertEquals(200_000, discounted.getDiscount());
        assertEquals(80_000, discounted.getTax());
        assertEquals(880_000, discounted.getTotal());
        assertEquals(880_000, service.getInvoice(invoice.getId()).getTotal());
    }

    @Test
    void rejectsDiscountAboveSubtotal() {
        Invoice invoice = service.createInvoice(checkout("R001", 1_000_000));

        assertThrows(ValidationException.class, () -> service.applyDiscount(invoice.getId(), 1_000_001));
        assertEquals(0, service.getInvoice(invoice.getId()).getDiscount());
    }

    @Test
    void rejectsDiscountAfterPayment() {
        Invoice invoice = service.createInvoice(checkout("R001", 1_000_000));
        new PaymentService(new CsvInvoiceRepository(dataDir), new CsvPaymentRepository(dataDir), clock, TestAccess.ALLOW_ALL)
                .pay(invoice.getId(), PaymentMethod.CARD, invoice.getTotal());

        assertThrows(ValidationException.class, () -> service.applyDiscount(invoice.getId(), 10_000));
    }

    @Test
    void unknownInvoiceThrowsNotFound() {
        assertThrows(NotFoundException.class, () -> service.getInvoice("INV9999"));
        assertThrows(NotFoundException.class, () -> service.applyDiscount("INV9999", 1));
    }

    @Test
    void rejectsInvalidTaxRate() {
        assertThrows(ValidationException.class, () -> new InvoiceService(
                new CsvInvoiceRepository(dataDir), new CsvServiceUsageRepository(dataDir), 1.2, clock, TestAccess.ALLOW_ALL));
    }

    @Test
    void listsUnpaidInvoices() {
        service.createInvoice(checkout("R001", 100_000));
        Invoice paid = service.createInvoice(checkout("R002", 200_000));
        new PaymentService(new CsvInvoiceRepository(dataDir), new CsvPaymentRepository(dataDir), clock, TestAccess.ALLOW_ALL)
                .pay(paid.getId(), PaymentMethod.TRANSFER, paid.getTotal());

        assertEquals(1, service.listUnpaid().size());
        assertEquals("R001", service.listUnpaid().get(0).getReservationId());
        assertTrue(service.findByReservation("R002").orElseThrow().isPaid());
    }

    @Test
    void registerWithAddsItselfAsListener() {
        FakeCheckoutEventSource source = new FakeCheckoutEventSource();

        service.registerWith(source);

        assertEquals(1, source.listenerCount());
        source.removeCheckoutListener(service);
        assertEquals(0, source.listenerCount());
    }
}
