package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceUsage;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;

class ServiceUsageServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 20, 15);

    @TempDir
    Path dataDir;

    private FakeStayLookup stays;
    private ServiceCatalogService catalog;
    private ServiceUsageService service;

    @BeforeEach
    void setUp() {
        stays = new FakeStayLookup();
        CsvServiceItemRepository items = new CsvServiceItemRepository(dataDir);
        catalog = new ServiceCatalogService(items, TestAccess.ALLOW_ALL);
        service = new ServiceUsageService(new CsvServiceUsageRepository(dataDir), items, stays, new MutableClock(NOW), TestAccess.ALLOW_ALL);
        catalog.addService("BF01", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 150_000);
        stays.checkIn("R001", "G0001", "101");
    }

    @Test
    void recordsUsageForActiveStayWithPriceSnapshot() {
        ServiceUsage usage = service.recordUsage("R001", "bf01", 2);

        assertEquals("SU0001", usage.id());
        assertEquals("BF01", usage.serviceCode());
        assertEquals("Bữa sáng", usage.serviceName());
        assertEquals(150_000, usage.unitPrice());
        assertEquals(300_000, usage.amount());
        assertEquals(NOW, usage.usedAt());
        assertEquals(1, service.listByReservation("R001").size());
        assertEquals(300_000, service.totalForReservation("R001"));
    }

    @Test
    void rejectsWhenNoActiveStay() {
        assertThrows(ValidationException.class, () -> service.recordUsage("R404", "BF01", 1));

        stays.checkOut("R001");
        assertThrows(ValidationException.class, () -> service.recordUsage("R001", "BF01", 1));
    }

    @Test
    void rejectsUnknownService() {
        assertThrows(NotFoundException.class, () -> service.recordUsage("R001", "XX99", 1));
    }

    @Test
    void rejectsDiscontinuedService() {
        catalog.discontinue("BF01");

        assertThrows(ValidationException.class, () -> service.recordUsage("R001", "BF01", 1));
    }

    @Test
    void rejectsNonPositiveQuantity() {
        assertThrows(ValidationException.class, () -> service.recordUsage("R001", "BF01", 0));
        assertThrows(ValidationException.class, () -> service.recordUsage("R001", "BF01", -2));
        assertTrue(service.listByReservation("R001").isEmpty());
    }

    @Test
    void laterPriceChangeDoesNotAffectRecordedUsage() {
        service.recordUsage("R001", "BF01", 1);

        catalog.updateService("BF01", "Bữa sáng buffet", ServiceCategory.FOOD_BEVERAGE, 200_000);
        service.recordUsage("R001", "BF01", 1);

        var recorded = service.listByReservation("R001");
        assertEquals(150_000, recorded.get(0).unitPrice());
        assertEquals("Bữa sáng", recorded.get(0).serviceName());
        assertEquals(200_000, recorded.get(1).unitPrice());
        assertEquals(350_000, service.totalForReservation("R001"));
    }
}
