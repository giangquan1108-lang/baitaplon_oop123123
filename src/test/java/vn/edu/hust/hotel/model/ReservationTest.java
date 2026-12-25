package vn.edu.hust.hotel.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.exception.ValidationException;

class ReservationTest {

    private static final LocalDate D15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate D17 = LocalDate.of(2026, 12, 17);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 9, 0);

    private static Reservation booking() {
        Room room = RoomFactory.createRoom(RoomType.DELUXE, "201", 800_000, true);
        return Reservation.book("R0001", "G0001", room, D15, D17, 2, NOW);
    }

    private static Reservation checkedOut() {
        Reservation r = booking();
        r.checkIn(D15.atTime(14, 0));
        r.checkOut(D17.atTime(11, 0), 1_600_000);
        return r;
    }

    @Test
    void bookSnapshotsRoomTypeAndPrice() {
        Reservation r = booking();

        assertEquals(ReservationStatus.BOOKED, r.getStatus());
        assertEquals(RoomType.DELUXE, r.getRoomType());
        assertEquals(800_000, r.getBookedBasePrice());
        assertEquals(2, r.plannedNights());
        assertNull(r.getCheckedInAt());
        assertInstanceOf(DeluxeRoom.class, r.bookedRoom());
        assertEquals(800_000, r.bookedRoom().getBasePrice());
    }

    @Test
    void followsBookedCheckedInCheckedOut() {
        Reservation r = booking();
        LocalDateTime in = LocalDateTime.of(2026, 12, 15, 14, 0);
        LocalDateTime out = LocalDateTime.of(2026, 12, 17, 11, 0);

        r.checkIn(in);
        assertThrows(ValidationException.class, r::cancel);
        assertThrows(ValidationException.class, () -> r.checkIn(in));
        r.checkOut(out, 1_600_000);

        assertEquals(ReservationStatus.CHECKED_OUT, r.getStatus());
        assertEquals(in, r.getCheckedInAt());
        assertEquals(out, r.getCheckedOutAt());
        assertEquals(1_600_000, r.getRoomCharge());
        assertThrows(ValidationException.class, () -> r.checkOut(out, 1));
    }

    @Test
    void cancelOnlyFromBookedAndCannotCheckOutBeforeCheckIn() {
        Reservation r = booking();
        assertThrows(ValidationException.class, () -> r.checkOut(NOW, 1));

        r.cancel();

        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertThrows(ValidationException.class, r::cancel);
        assertThrows(ValidationException.class, () -> r.checkIn(NOW));
    }

    @Test
    void checkedOutReservationCannotBeCancelled() {
        Reservation r = checkedOut();

        assertThrows(ValidationException.class, r::cancel);
        assertEquals(ReservationStatus.CHECKED_OUT, r.getStatus());
    }

    @Test
    void checkedOutReservationCannotCheckInAgain() {
        Reservation r = checkedOut();

        assertThrows(ValidationException.class, () -> r.checkIn(D17.atTime(14, 0)));
        assertEquals(ReservationStatus.CHECKED_OUT, r.getStatus());
    }

    @Test
    void cancelledReservationCannotCheckOut() {
        Reservation r = booking();
        r.cancel();

        assertThrows(ValidationException.class, () -> r.checkOut(D17.atTime(11, 0), 1));
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertEquals(0, r.getRoomCharge());
    }

    @Test
    void rejectsCheckOutTimeBeforeCheckInTime() {
        Reservation r = booking();
        r.checkIn(LocalDateTime.of(2026, 12, 15, 14, 0));

        assertThrows(ValidationException.class, () -> r.checkOut(LocalDateTime.of(2026, 12, 15, 13, 0), 1));
    }

    @Test
    void blocksUsesHalfOpenRange() {
        Reservation r = booking(); // [15, 17)

        assertTrue(r.blocks(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 18), TODAY));
        assertTrue(r.blocks(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 16), TODAY));
        assertFalse(r.blocks(D17, LocalDate.of(2026, 12, 19), TODAY));
        assertFalse(r.blocks(TODAY, D15, TODAY));
    }

    @Test
    void cancelledOrCheckedOutDoNotBlock() {
        Reservation cancelled = booking();
        cancelled.cancel();
        Reservation done = booking();
        done.checkIn(LocalDateTime.of(2026, 12, 15, 14, 0));
        done.checkOut(LocalDateTime.of(2026, 12, 16, 10, 0), 800_000);

        assertFalse(cancelled.blocks(D15, D17, TODAY));
        assertFalse(done.blocks(D15, D17, TODAY));
    }

    @Test
    void guestStayingPastCheckOutDateStillBlocksToday() {
        Reservation r = booking();
        r.checkIn(LocalDateTime.of(2026, 12, 15, 14, 0));
        LocalDate overstayDay = LocalDate.of(2026, 12, 18);

        assertEquals(LocalDate.of(2026, 12, 19), r.occupiedUntil(overstayDay));
        assertTrue(r.blocks(overstayDay, LocalDate.of(2026, 12, 19), overstayDay));
        assertEquals(D17, r.occupiedUntil(D15));
    }

    @Test
    void constructorRejectsInconsistentData() {
        assertThrows(ValidationException.class, () -> new Reservation("R1", "G1", "101", RoomType.STANDARD, 1,
                D17, D15, 1, NOW, ReservationStatus.BOOKED, null, null, 0));
        assertThrows(ValidationException.class, () -> new Reservation("R1", "G1", "101", RoomType.STANDARD, 1,
                D15, D17, 1, NOW, ReservationStatus.CHECKED_IN, null, null, 0));
        assertThrows(ValidationException.class, () -> new Reservation("R1", "G1", "101", RoomType.STANDARD, 1,
                D15, D17, 1, NOW, ReservationStatus.CHECKED_OUT, NOW, null, 0));
    }
}
