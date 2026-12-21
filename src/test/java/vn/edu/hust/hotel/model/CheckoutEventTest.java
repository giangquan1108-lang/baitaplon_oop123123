package vn.edu.hust.hotel.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.exception.ValidationException;

class CheckoutEventTest {

    private static final LocalDate IN = LocalDate.of(2026, 12, 1);
    private static final LocalDate OUT = LocalDate.of(2026, 12, 3);

    @Test
    void acceptsValidEvent() {
        assertDoesNotThrow(() -> new CheckoutEvent("R001", "G0001", "101", IN, OUT, 1_000_000));
    }

    @Test
    void acceptsSameDayCheckoutAndZeroCharge() {
        assertDoesNotThrow(() -> new CheckoutEvent("R001", "G0001", "101", IN, IN, 0));
    }

    @Test
    void rejectsBlankIds() {
        assertThrows(ValidationException.class, () -> new CheckoutEvent(" ", "G0001", "101", IN, OUT, 1));
        assertThrows(ValidationException.class, () -> new CheckoutEvent("R001", null, "101", IN, OUT, 1));
        assertThrows(ValidationException.class, () -> new CheckoutEvent("R001", "G0001", "", IN, OUT, 1));
    }

    @Test
    void rejectsMissingOrReversedDates() {
        assertThrows(ValidationException.class, () -> new CheckoutEvent("R001", "G0001", "101", null, OUT, 1));
        assertThrows(ValidationException.class, () -> new CheckoutEvent("R001", "G0001", "101", OUT, IN, 1));
    }

    @Test
    void rejectsNegativeRoomCharge() {
        assertThrows(ValidationException.class, () -> new CheckoutEvent("R001", "G0001", "101", IN, OUT, -1));
    }
}
