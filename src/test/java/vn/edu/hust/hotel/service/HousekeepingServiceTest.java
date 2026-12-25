package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.exception.AccessDeniedException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;

class HousekeepingServiceTest {

    private final HousekeepingService service = new HousekeepingService(TestAccess.ALLOW_ALL);

    private static CheckoutEvent checkout(String reservationId, String room) {
        return new CheckoutEvent(reservationId, "G0001", room, LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 15), 500_000);
    }

    @Test
    void checkedOutRoomsWaitInOrderAndOnlyOnce() {
        service.onCheckout(checkout("R0001", "201"));
        service.onCheckout(checkout("R0002", "101"));
        service.onCheckout(checkout("R0001", "201"));

        assertEquals(List.of("201", "101"), service.listPending());
    }

    @Test
    void cleanedRoomLeavesTheList() {
        service.onCheckout(checkout("R0001", "201"));

        service.markCleaned("201");

        assertTrue(service.listPending().isEmpty());
        assertThrows(ValidationException.class, () -> service.markCleaned("201"));
    }

    @Test
    void markCleanedNeedsPermission() {
        HousekeepingService denied = new HousekeepingService(permission -> {
            throw new AccessDeniedException("không có quyền");
        });
        denied.onCheckout(checkout("R0001", "201"));

        assertThrows(AccessDeniedException.class, () -> denied.markCleaned("201"));
        assertEquals(List.of("201"), denied.listPending());
    }
}
