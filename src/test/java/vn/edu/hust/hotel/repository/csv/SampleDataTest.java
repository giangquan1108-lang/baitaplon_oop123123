package vn.edu.hust.hotel.repository.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.ServiceItem;

/**
 * Các file CSV mẫu trong thư mục data/ của dự án phải đọc được bằng repository.
 */
class SampleDataTest {

    private static final Path DATA_DIR = Path.of("data");

    @Test
    void sampleGuestsAreReadable() {
        List<Guest> guests = new CsvGuestRepository(DATA_DIR).findAll();

        assertTrue(guests.size() >= 5, "Cần ít nhất 5 khách mẫu, đang có " + guests.size());
        long distinctIdNumbers = guests.stream().map(Guest::getIdNumber).distinct().count();
        assertEquals(guests.size(), distinctIdNumbers, "Số giấy tờ trong dữ liệu mẫu bị trùng");
    }

    @Test
    void sampleServicesCoverSeveralCategories() {
        List<ServiceItem> items = new CsvServiceItemRepository(DATA_DIR).findAll();

        assertTrue(items.size() >= 6, "Cần ít nhất 6 dịch vụ mẫu, đang có " + items.size());
        assertTrue(items.stream().map(ServiceItem::getCategory).collect(Collectors.toSet()).size() >= 2);
        assertTrue(items.stream().allMatch(i -> i.getUnitPrice() > 0));
    }

    @Test
    void otherSampleFilesAreReadable() {
        new CsvServiceUsageRepository(DATA_DIR).findAll();
        new CsvInvoiceRepository(DATA_DIR).findAll();
        new CsvPaymentRepository(DATA_DIR).findAll();
    }
}
