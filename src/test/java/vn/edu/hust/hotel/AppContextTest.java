package vn.edu.hust.hotel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.Role;

class AppContextTest {

    @TempDir
    Path tempDir;

    @Test
    void sampleAccountsCanLogIn() {
        AppContext context = TestContexts.withSampleData(tempDir, LocalDateTime.of(2026, 12, 14, 9, 0));

        assertEquals(Role.MANAGER, context.getAuth().login("admin", "admin123").getRole());
        assertEquals(Role.RECEPTIONIST, context.getAuth().login("letan", "letan123").getRole());
    }

    @Test
    void checkoutThroughContextCreatesInvoiceWithConfiguredTax() {
        AppContext context = TestContexts.withSampleData(tempDir, LocalDateTime.of(2026, 12, 14, 9, 0));
        Guest guest = context.getGuests().listAll().get(0);

        Reservation r = context.getReservations().book(guest.getId(), "101",
                LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 16), 1);
        context.getStays().checkIn(r.getId());
        assertTrue(context.getInvoices().findByReservation(r.getId()).isEmpty());

        context.getStays().checkOut(r.getId());

        Invoice invoice = context.getInvoices().findByReservation(r.getId()).orElseThrow();
        assertEquals(0.08, invoice.getTaxRate(), 1e-9);
        assertEquals(r.getId(), invoice.getReservationId());
        assertFalse(invoice.isPaid());
    }

    @Test
    void usesTheDataDirectoryFromConfig() {
        AppContext context = TestContexts.withSampleData(tempDir, LocalDateTime.of(2026, 12, 14, 9, 0));

        assertEquals(tempDir.resolve("data").toAbsolutePath(), context.getConfig().getDataDir().toAbsolutePath());
        assertEquals(9, context.getRooms().listAll().size());
    }
}
