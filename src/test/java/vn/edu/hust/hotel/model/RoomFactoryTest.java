package vn.edu.hust.hotel.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.exception.ValidationException;

class RoomFactoryTest {

    @Test
    void createsMatchingSubclassForEachType() {
        Room standard = RoomFactory.createRoom(RoomType.STANDARD, "101", 500_000, true);
        Room deluxe = RoomFactory.createRoom(RoomType.DELUXE, "201", 800_000, true);
        Room suite = RoomFactory.createRoom(RoomType.SUITE, "301", 1_500_000, false);

        assertInstanceOf(StandardRoom.class, standard);
        assertInstanceOf(DeluxeRoom.class, deluxe);
        assertInstanceOf(SuiteRoom.class, suite);
        assertEquals(RoomType.SUITE, suite.getType());
        assertEquals(1_500_000, suite.getBasePrice());
        assertFalse(suite.isActive());
    }

    @Test
    void eachTypeHasItsOwnCapacityAndAmenities() {
        assertEquals(2, RoomFactory.createRoom(RoomType.STANDARD, "1", 1, true).getCapacity());
        assertEquals(3, RoomFactory.createRoom(RoomType.DELUXE, "2", 1, true).getCapacity());
        assertEquals(4, RoomFactory.createRoom(RoomType.SUITE, "3", 1, true).getCapacity());
        assertTrue(RoomFactory.createRoom(RoomType.SUITE, "3", 1, true).getAmenities().contains("Ban công"));
    }

    @Test
    void everyRoomTypeIsSupported() {
        for (RoomType type : RoomType.values()) {
            assertEquals(type, RoomFactory.createRoom(type, "X1", 1, true).getType());
        }
    }

    @Test
    void rejectsMissingType() {
        assertThrows(ValidationException.class, () -> RoomFactory.createRoom(null, "101", 1, true));
    }
}
