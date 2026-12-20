package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.service.pricing.WeekendSurchargePricing;

class ReservationServiceTest {

    /** Thứ Hai 14/12/2026. */
    private static final LocalDate MON = LocalDate.of(2026, 12, 14);

    @TempDir
    Path dataDir;

    private HotelFixture hotel;
    private String guestId;

    @BeforeEach
    void setUp() {
        hotel = new HotelFixture(dataDir, MON.atTime(9, 0));
        guestId = hotel.guests.addGuest("Nguyễn Văn An", "001090012345", "", "", "").getId();
        hotel.rooms.addRoom("101", RoomType.STANDARD, 500_000);
        hotel.rooms.addRoom("102", RoomType.STANDARD, 500_000);
        hotel.rooms.addRoom("201", RoomType.DELUXE, 800_000);
        hotel.rooms.addRoom("301", RoomType.SUITE, 1_500_000);
    }

    private List<String> available(RoomType type, int fromDay, int toDay, Integer guests) {
        return hotel.reservations.findAvailableRooms(type, day(fromDay), day(toDay), guests).stream()
                .map(Room::getNumber).toList();
    }

    private static LocalDate day(int dayOfDecember) {
        return LocalDate.of(2026, 12, dayOfDecember);
    }

    @Test
    void filtersByTypeAndCapacity() {
        assertEquals(List.of("101", "102", "201", "301"), available(null, 15, 17, null));
        assertEquals(List.of("101", "102"), available(RoomType.STANDARD, 15, 17, null));
        assertEquals(List.of("201", "301"), available(null, 15, 17, 3));
        assertEquals(List.of("301"), available(null, 15, 17, 4));
        assertTrue(available(null, 15, 17, 5).isEmpty());
        assertThrows(ValidationException.class, () -> available(null, 15, 17, 0));
    }

    @Test
    void bookedRoomIsHiddenOnlyForOverlappingDates() {
        hotel.reservations.book(guestId, "101", day(15), day(17), 2);

        assertEquals(List.of("102"), available(RoomType.STANDARD, 16, 18, null));
        assertEquals(List.of("102"), available(RoomType.STANDARD, 14, 16, null));
        assertEquals(List.of("102"), available(RoomType.STANDARD, 15, 17, null));
        // Biên: trả phòng ngày 17 thì ngày 17 nhận khách mới được; ở tới ngày 15 thì không đụng lượt bắt đầu ngày 15.
        assertEquals(List.of("101", "102"), available(RoomType.STANDARD, 17, 19, null));
        assertEquals(List.of("101", "102"), available(RoomType.STANDARD, 14, 15, null));
    }

    @Test
    void inactiveRoomIsNeitherListedNorBookable() {
        hotel.rooms.deactivate("102");

        assertEquals(List.of("101"), available(RoomType.STANDARD, 15, 17, null));
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "102", day(15), day(17), 1));
    }

    @Test
    void bookingSnapshotsRoomAndGetsGeneratedId() {
        Reservation r = hotel.reservations.book(guestId, "201", day(15), day(18), 3);

        assertEquals("R0001", r.getId());
        assertEquals(ReservationStatus.BOOKED, r.getStatus());
        assertEquals(RoomType.DELUXE, r.getRoomType());
        assertEquals(800_000, r.getBookedBasePrice());
        assertEquals(MON.atTime(9, 0), r.getCreatedAt());
        assertEquals(r, hotel.reservations.getReservation("R0001"));
        assertEquals(List.of(r), hotel.reservations.listByGuest(guestId));
        assertEquals(List.of(r), hotel.reservations.listByStatus(ReservationStatus.BOOKED));
    }

    @Test
    void rejectsUnknownGuestOrRoom() {
        assertThrows(NotFoundException.class, () -> hotel.reservations.book("G9999", "101", day(15), day(17), 1));
        assertThrows(NotFoundException.class, () -> hotel.reservations.book(guestId, "999", day(15), day(17), 1));
    }

    @Test
    void rejectsInvalidDates() {
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(13), day(15), 1));
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(15), day(15), 1));
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(16), day(15), 1));
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", null, day(15), 1));
        assertThrows(ValidationException.class,
                () -> hotel.reservations.book(guestId, "101", day(15), day(15).plusDays(31), 1));
        // Đúng 30 đêm và nhận phòng ngay hôm nay đều được.
        hotel.reservations.book(guestId, "101", day(15), day(15).plusDays(30), 1);
        hotel.reservations.book(guestId, "102", MON, day(15), 1);
    }

    @Test
    void rejectsGuestCountOutsideCapacity() {
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(15), day(17), 0));
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(15), day(17), 3));
        hotel.reservations.book(guestId, "101", day(15), day(17), 2);
    }

    @Test
    void rejectsDoubleBooking() {
        hotel.reservations.book(guestId, "101", day(15), day(17), 1);

        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(16), day(18), 1));
        assertEquals(1, hotel.reservations.listAll().size());
        // Nối tiếp ngay ngày trả phòng thì được.
        hotel.reservations.book(guestId, "101", day(17), day(18), 1);
    }

    @Test
    void cancelFreesRoomAndOnlyWorksForBooked() {
        Reservation r = hotel.reservations.book(guestId, "101", day(15), day(17), 1);

        hotel.reservations.cancel(r.getId());

        assertEquals(ReservationStatus.CANCELLED, hotel.reservations.getReservation(r.getId()).getStatus());
        assertThrows(ValidationException.class, () -> hotel.reservations.cancel(r.getId()));
        Reservation again = hotel.reservations.book(guestId, "101", day(15), day(17), 1);
        assertEquals("R0002", again.getId());
        assertThrows(NotFoundException.class, () -> hotel.reservations.cancel("R9999"));
    }

    @Test
    void cannotCancelAfterCheckIn() {
        Reservation r = hotel.reservations.book(guestId, "101", MON, day(16), 1);
        hotel.stays.checkIn(r.getId());

        assertThrows(ValidationException.class, () -> hotel.reservations.cancel(r.getId()));
    }

    @Test
    void quoteFollowsCurrentStrategy() {
        // Thứ Năm 17 → thứ Hai 21: đêm thứ Năm, thứ Sáu, thứ Bảy, Chủ nhật.
        assertEquals(2_000_000, hotel.reservations.quote("101", day(17), day(21)));

        hotel.pricing.setStrategy(new WeekendSurchargePricing(0.2));

        assertEquals(2_200_000, hotel.reservations.quote("101", day(17), day(21)));
        assertThrows(ValidationException.class, () -> hotel.reservations.quote("101", day(17), day(17)));
    }
}
