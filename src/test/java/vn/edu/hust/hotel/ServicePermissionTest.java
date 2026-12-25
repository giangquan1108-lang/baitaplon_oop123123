package vn.edu.hust.hotel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.AccessDeniedException;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.service.pricing.FlatRatePricing;
import vn.edu.hust.hotel.service.pricing.WeekendSurchargePricing;

/**
 * Quyền được kiểm tra ngay trong service, kể cả khi lời gọi không đi qua giao diện.
 */
class ServicePermissionTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    @TempDir
    Path tempDir;

    private AppContext context;
    private String guestId;

    @BeforeEach
    void setUp() {
        context = TestContexts.withSampleData(tempDir, TODAY.atTime(9, 0));
        guestId = context.getGuests().listAll().get(0).getId();
    }

    private static void assertAllDenied(List<Executable> actions) {
        for (Executable action : actions) {
            assertThrows(AccessDeniedException.class, action);
        }
    }

    @Test
    void receptionistCannotCallManagerFunctions() {
        context.getAuth().login("letan", "letan123");

        assertAllDenied(List.of(
                () -> context.getRooms().addRoom("105", RoomType.STANDARD, 500_000),
                () -> context.getRooms().updateRoom("101", RoomType.STANDARD, 1),
                () -> context.getRooms().deactivate("101"),
                () -> context.getRooms().reactivate("101"),
                () -> context.getRooms().changePricing(new WeekendSurchargePricing(0.2)),
                () -> context.getCatalog().addService("SP02", "Xông hơi", ServiceCategory.SPA, 200_000),
                () -> context.getCatalog().updateService("BF01", "Bữa sáng", ServiceCategory.FOOD_BEVERAGE, 1),
                () -> context.getCatalog().discontinue("BF01"),
                () -> context.getCatalog().reactivate("BF01"),
                () -> context.getRevenue().report(TODAY, TODAY)));

        assertEquals(9, context.getRooms().listAll().size());
        assertTrue(context.getRooms().getRoom("101").isActive());
        assertTrue(context.getCatalog().getService("BF01").isActive());
        assertTrue(context.getPricing().getStrategy() instanceof FlatRatePricing);
    }

    @Test
    void receptionistCanServeAGuestFromBookingToPayment() {
        context.getAuth().login("letan", "letan123");

        Reservation r = context.getReservations().book(guestId, "101", TODAY, TODAY.plusDays(1), 1);
        context.getStays().checkIn(r.getId());
        context.getUsages().recordUsage(r.getId(), "BF01", 1);
        context.getStays().checkOut(r.getId());
        Invoice invoice = context.getInvoices().findByReservation(r.getId()).orElseThrow();
        context.getPayments().pay(invoice.getId(), PaymentMethod.CARD, invoice.getTotal());

        assertTrue(context.getInvoices().getInvoice(invoice.getId()).isPaid());
    }

    @Test
    void nobodyLoggedInCannotChangeAnything() {
        Reservation booked = context.getReservations().book(guestId, "101", TODAY, TODAY.plusDays(1), 1);
        Reservation done = context.getReservations().book(guestId, "102", TODAY, TODAY.plusDays(1), 1);
        context.getStays().checkIn(done.getId());
        context.getStays().checkOut(done.getId());
        String invoiceId = context.getInvoices().findByReservation(done.getId()).orElseThrow().getId();
        context.getAuth().logout();

        assertAllDenied(List.of(
                () -> context.getReservations().book(guestId, "201", TODAY, TODAY.plusDays(1), 1),
                () -> context.getReservations().cancel(booked.getId()),
                () -> context.getStays().checkIn(booked.getId()),
                () -> context.getStays().checkOut(booked.getId()),
                () -> context.getStays().republishCheckout(done.getId()),
                () -> context.getGuests().addGuest("Phạm Thị Hồng", "079300112233", "", "", ""),
                () -> context.getGuests().updateGuest(guestId, "Tên khác", "079300112233", "", "", ""),
                () -> context.getUsages().recordUsage(booked.getId(), "BF01", 1),
                () -> context.getInvoices().applyDiscount(invoiceId, 1_000),
                () -> context.getPayments().pay(invoiceId, PaymentMethod.CASH, 10_000_000)));

        assertEquals(2, context.getReservations().listAll().size());
    }
}
