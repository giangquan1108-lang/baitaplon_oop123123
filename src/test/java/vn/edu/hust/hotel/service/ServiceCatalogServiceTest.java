package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.repository.csv.CsvServiceItemRepository;

class ServiceCatalogServiceTest {

    @TempDir
    Path dataDir;

    private ServiceCatalogService service;

    @BeforeEach
    void setUp() {
        service = new ServiceCatalogService(new CsvServiceItemRepository(dataDir), TestAccess.ALLOW_ALL);
    }

    @Test
    void addsServiceWithNormalizedCode() {
        ServiceItem item = service.addService(" bf01 ", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 150_000);

        assertEquals("BF01", item.getCode());
        assertTrue(item.isActive());
        assertEquals(item, service.getService("bf01"));
    }

    @Test
    void rejectsDuplicateCode() {
        service.addService("BF01", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 150_000);

        assertThrows(ValidationException.class,
                () -> service.addService("bf01", "Bữa sáng khác", ServiceCategory.FOOD_BEVERAGE, 100_000));
    }

    @Test
    void rejectsBlankNameInvalidCodeMissingCategoryAndNonPositivePrice() {
        assertThrows(ValidationException.class, () -> service.addService("BF01", " ", ServiceCategory.OTHER, 1));
        assertThrows(ValidationException.class, () -> service.addService("BỮA", "Bữa", ServiceCategory.OTHER, 1));
        assertThrows(ValidationException.class, () -> service.addService("BF01", "Bữa", null, 1));
        assertThrows(ValidationException.class, () -> service.addService("BF01", "Bữa", ServiceCategory.OTHER, 0));
        assertThrows(ValidationException.class, () -> service.addService("BF01", "Bữa", ServiceCategory.OTHER, -5));
    }

    @Test
    void updatesPrice() {
        service.addService("LD01", "Giặt ủi", ServiceCategory.LAUNDRY, 50_000);

        service.updateService("LD01", "Giặt ủi (kg)", ServiceCategory.LAUNDRY, 60_000);

        ServiceItem reloaded = new ServiceCatalogService(new CsvServiceItemRepository(dataDir), TestAccess.ALLOW_ALL).getService("LD01");
        assertEquals(60_000, reloaded.getUnitPrice());
        assertEquals("Giặt ủi (kg)", reloaded.getName());
        assertThrows(ValidationException.class,
                () -> service.updateService("LD01", "Giặt ủi", ServiceCategory.LAUNDRY, 0));
        assertThrows(NotFoundException.class,
                () -> service.updateService("XX99", "Không có", ServiceCategory.LAUNDRY, 1));
    }

    @Test
    void discontinuedServiceLeavesActiveListButStaysInData() {
        service.addService("BF01", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 150_000);
        service.addService("LD01", "Giặt ủi", ServiceCategory.LAUNDRY, 50_000);

        service.discontinue("BF01");

        assertEquals(1, service.listActive().size());
        assertEquals("LD01", service.listActive().get(0).getCode());
        assertEquals(2, service.listAll().size());
        assertFalse(service.getService("BF01").isActive());

        service.reactivate("BF01");
        assertEquals(2, service.listActive().size());
    }
}
