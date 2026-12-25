package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.repository.csv.CsvGuestRepository;

class GuestServiceTest {

    @TempDir
    Path dataDir;

    private GuestService service;

    @BeforeEach
    void setUp() {
        service = new GuestService(new CsvGuestRepository(dataDir), TestAccess.ALLOW_ALL);
    }

    @Test
    void addsValidGuestWithGeneratedIdAndCleanedFields() {
        Guest guest = service.addGuest("  Nguyễn   Văn An ", "001090012345", "0912 345.678", "an@example.com", "Việt Nam");

        assertEquals("G0001", guest.getId());
        assertEquals("Nguyễn Văn An", guest.getFullName());
        assertEquals("0912345678", guest.getPhone());
        assertEquals(guest, service.getGuest("G0001"));
    }

    @Test
    void phoneAndEmailAreOptional() {
        Guest guest = service.addGuest("Trần Bình", "C1234567", "", null, null);

        assertEquals("", guest.getPhone());
        assertEquals("", guest.getEmail());
    }

    @Test
    void rejectsMissingName() {
        assertThrows(ValidationException.class, () -> service.addGuest("  ", "001090012345", "", "", ""));
    }

    @Test
    void rejectsMissingOrMalformedIdNumber() {
        assertThrows(ValidationException.class, () -> service.addGuest("An", "", "", "", ""));
        assertThrows(ValidationException.class, () -> service.addGuest("An", "12-34", "", "", ""));
    }

    @Test
    void rejectsDuplicateIdNumberOnAdd() {
        service.addGuest("An", "c1234567", "", "", "");

        assertThrows(ValidationException.class, () -> service.addGuest("Bình", "C1234567", "", "", ""));
    }

    @Test
    void rejectsDuplicateIdNumberOnUpdate() {
        service.addGuest("An", "001090012345", "", "", "");
        Guest binh = service.addGuest("Bình", "031185004321", "", "", "");

        assertThrows(ValidationException.class,
                () -> service.updateGuest(binh.getId(), "Bình", "001090012345", "", "", ""));
    }

    @Test
    void rejectsMalformedPhoneAndEmail() {
        assertThrows(ValidationException.class, () -> service.addGuest("An", "001090012345", "09abc", "", ""));
        assertThrows(ValidationException.class, () -> service.addGuest("An", "001090012345", "123", "", ""));
        assertThrows(ValidationException.class, () -> service.addGuest("An", "001090012345", "", "an@", ""));
    }

    @Test
    void updatesExistingGuestKeepingOwnIdNumber() {
        Guest guest = service.addGuest("An", "001090012345", "0912345678", "", "");

        service.updateGuest(guest.getId(), "Nguyễn Văn An", "001090012345", "+84912345678", "an@example.com", "VN");

        Guest reloaded = new GuestService(new CsvGuestRepository(dataDir), TestAccess.ALLOW_ALL).getGuest(guest.getId());
        assertEquals("Nguyễn Văn An", reloaded.getFullName());
        assertEquals("+84912345678", reloaded.getPhone());
        assertEquals(1, service.listAll().size());
    }

    @Test
    void updatingUnknownGuestThrowsNotFound() {
        assertThrows(NotFoundException.class, () -> service.updateGuest("G9999", "An", "001090012345", "", "", ""));
    }

    @Test
    void searchesByPartOfNameIgnoringCaseAndAccents() {
        service.addGuest("Nguyễn Văn An", "001090012345", "0912345678", "", "");
        service.addGuest("Trần Thị Bình", "031185004321", "0987654321", "", "");
        service.addGuest("Đỗ Đức Nguyên", "079095006789", "", "", "");

        assertEquals(List.of("Nguyễn Văn An", "Đỗ Đức Nguyên"), names(service.search("NGUY")));
        assertEquals(List.of("Nguyễn Văn An", "Đỗ Đức Nguyên"), names(service.search("nguyen")));
        assertEquals(List.of("Đỗ Đức Nguyên"), names(service.search("do duc")));
        assertEquals(List.of("Trần Thị Bình"), names(service.search("thị bình")));
    }

    @Test
    void searchesByPhoneAndIdNumber() {
        service.addGuest("Nguyễn Văn An", "001090012345", "0912345678", "", "");
        service.addGuest("Trần Thị Bình", "031185004321", "0987654321", "", "");

        assertEquals(List.of("Trần Thị Bình"), names(service.search("0987 654")));
        assertEquals(List.of("Nguyễn Văn An"), names(service.search("001090012345")));
        assertTrue(service.search("khong ai ten nay").isEmpty());
        assertEquals(2, service.search(" ").size());
    }

    private static List<String> names(List<Guest> guests) {
        return guests.stream().map(Guest::getFullName).toList();
    }
}
