package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.DeluxeRoom;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.model.StandardRoom;

class RoomServiceTest {

    private static final LocalDate D15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate D17 = LocalDate.of(2026, 12, 17);

    @TempDir
    Path dataDir;

    private HotelFixture hotel;
    private String guestId;

    @BeforeEach
    void setUp() {
        hotel = new HotelFixture(dataDir, LocalDateTime.of(2026, 12, 14, 9, 0));
        guestId = hotel.guests.addGuest("Nguyễn Văn An", "001090012345", "", "", "").getId();
    }

    @Test
    void addsRoomOfTheRequestedType() {
        Room room = hotel.rooms.addRoom(" a12 ", RoomType.DELUXE, 800_000);

        assertEquals("A12", room.getNumber());
        assertInstanceOf(DeluxeRoom.class, room);
        assertTrue(room.isActive());
        assertEquals(room, hotel.rooms.getRoom("a12"));
    }

    @Test
    void rejectsDuplicateInvalidNumberMissingTypeAndNonPositivePrice() {
        hotel.rooms.addRoom("101", RoomType.STANDARD, 500_000);

        assertThrows(ValidationException.class, () -> hotel.rooms.addRoom("101", RoomType.SUITE, 1));
        assertThrows(ValidationException.class, () -> hotel.rooms.addRoom("1 01", RoomType.STANDARD, 1));
        assertThrows(ValidationException.class, () -> hotel.rooms.addRoom("P.101", RoomType.STANDARD, 1));
        assertThrows(ValidationException.class, () -> hotel.rooms.addRoom("", RoomType.STANDARD, 1));
        assertThrows(ValidationException.class, () -> hotel.rooms.addRoom("102", null, 1));
        assertThrows(ValidationException.class, () -> hotel.rooms.addRoom("102", RoomType.STANDARD, 0));
        assertEquals(1, hotel.rooms.listAll().size());
    }

    @Test
    void updatesPriceAndTypeWhenRoomIsFree() {
        hotel.rooms.addRoom("101", RoomType.STANDARD, 500_000);

        Room updated = hotel.rooms.updateRoom("101", RoomType.DELUXE, 750_000);

        assertInstanceOf(DeluxeRoom.class, updated);
        assertEquals(750_000, hotel.rooms.getRoom("101").getBasePrice());
        assertEquals(3, hotel.rooms.getRoom("101").getCapacity());
        assertThrows(ValidationException.class, () -> hotel.rooms.updateRoom("101", RoomType.DELUXE, -1));
        assertThrows(NotFoundException.class, () -> hotel.rooms.updateRoom("999", RoomType.DELUXE, 1));
    }

    @Test
    void typeChangeBlockedButPriceChangeAllowedWhileBooked() {
        hotel.rooms.addRoom("101", RoomType.STANDARD, 500_000);
        hotel.reservations.book(guestId, "101", D15, D17, 2);

        assertThrows(ValidationException.class, () -> hotel.rooms.updateRoom("101", RoomType.SUITE, 500_000));
        Room repriced = hotel.rooms.updateRoom("101", RoomType.STANDARD, 600_000);

        assertInstanceOf(StandardRoom.class, repriced);
        assertEquals(600_000, repriced.getBasePrice());
    }

    @Test
    void deactivateBlockedWhileBookedAndAllowedAfterCancel() {
        hotel.rooms.addRoom("101", RoomType.STANDARD, 500_000);
        hotel.rooms.addRoom("102", RoomType.STANDARD, 500_000);
        Reservation booking = hotel.reservations.book(guestId, "101", D15, D17, 1);

        assertThrows(ValidationException.class, () -> hotel.rooms.deactivate("101"));
        hotel.reservations.cancel(booking.getId());
        hotel.rooms.deactivate("101");

        assertFalse(hotel.rooms.getRoom("101").isActive());
        assertEquals(1, hotel.rooms.listActive().size());
        assertEquals(2, hotel.rooms.listAll().size());
        hotel.rooms.reactivate("101");
        assertEquals(2, hotel.rooms.listActive().size());
    }

    @Test
    void unknownRoomThrowsNotFound() {
        assertThrows(NotFoundException.class, () -> hotel.rooms.getRoom("999"));
        assertThrows(NotFoundException.class, () -> hotel.rooms.deactivate("999"));
    }
}
