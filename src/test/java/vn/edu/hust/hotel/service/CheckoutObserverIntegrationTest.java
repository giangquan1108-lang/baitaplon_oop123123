package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.InvoiceLine;
import vn.edu.hust.hotel.model.InvoiceStatus;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;

/**
 * Điểm tích hợp Observer: phân hệ 1 (giả lập) phát sự kiện trả phòng, phân hệ 2 tự lập hóa đơn.
 */
class CheckoutObserverIntegrationTest {

    @TempDir
    Path dataDir;

    @Test
    void checkoutEventProducesExactlyOneCorrectInvoice() {
        MutableClock clock = new MutableClock(LocalDateTime.of(2026, 12, 5, 10, 0));
        FakeStayLookup stays = new FakeStayLookup();
        FakeCheckoutEventSource checkoutDesk = new FakeCheckoutEventSource();
        CsvServiceItemRepository items = new CsvServiceItemRepository(dataDir);
        CsvServiceUsageRepository usages = new CsvServiceUsageRepository(dataDir);
        ServiceCatalogService catalog = new ServiceCatalogService(items, TestAccess.ALLOW_ALL);
        catalog.addService("SP01", "Massage 60 phút", ServiceCategory.SPA, 450_000);
        catalog.addService("MB01", "Nước suối", ServiceCategory.FOOD_BEVERAGE, 20_000);
        ServiceUsageService usageService = new ServiceUsageService(usages, items, stays, clock, TestAccess.ALLOW_ALL);
        InvoiceService invoiceService = new InvoiceService(new CsvInvoiceRepository(dataDir), usages, 0.1, clock, TestAccess.ALLOW_ALL);
        invoiceService.registerWith(checkoutDesk);

        stays.checkIn("R100", "G0005", "305");
        usageService.recordUsage("R100", "SP01", 1);
        usageService.recordUsage("R100", "MB01", 3);
        stays.checkOut("R100");
        CheckoutEvent event = new CheckoutEvent("R100", "G0005", "305",
                LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 5), 3_600_000);

        checkoutDesk.publish(event);
        checkoutDesk.publish(event);

        List<Invoice> all = new CsvInvoiceRepository(dataDir).findAll();
        assertEquals(1, all.size());
        Invoice invoice = all.get(0);
        assertEquals("R100", invoice.getReservationId());
        assertEquals("G0005", invoice.getGuestId());
        assertEquals("305", invoice.getRoomNumber());
        assertEquals(3_600_000, invoice.getRoomCharge());
        assertEquals(List.of(new InvoiceLine("Massage 60 phút", 1, 450_000), new InvoiceLine("Nước suối", 3, 20_000)),
                invoice.getServiceLines());
        assertEquals(4_110_000, invoice.getSubtotal());
        assertEquals(411_000, invoice.getTax());
        assertEquals(4_521_000, invoice.getTotal());
        assertEquals(InvoiceStatus.UNPAID, invoice.getStatus());
        assertTrue(invoiceService.findByReservation("R100").isPresent());
    }
}
