package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.HotelException;
import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.model.StayInfo;
import vn.edu.hust.hotel.repository.csv.CsvReservationRepository;
import vn.edu.hust.hotel.service.pricing.WeekendSurchargePricing;

class StayServiceTest {

    @TempDir
    Path dataDir;

    private HotelFixture hotel;
    private String guestId;
    private final List<CheckoutEvent> received = new ArrayList<>();

    @BeforeEach
    void setUp() {
        hotel = new HotelFixture(dataDir, at(14, 9));
        guestId = hotel.guests.addGuest("Nguyễn Văn An", "001090012345", "", "", "").getId();
        hotel.rooms.addRoom("101", RoomType.STANDARD, 500_000);
        hotel.stays.addCheckoutListener(received::add);
    }

    /** Thời điểm trong tháng 12/2026 (14/12 là thứ Hai). */
    private static LocalDateTime at(int day, int hour) {
        return LocalDateTime.of(2026, 12, day, hour, 0);
    }

    private static LocalDate day(int day) {
        return LocalDate.of(2026, 12, day);
    }

    private Reservation book(int from, int to) {
        return hotel.reservations.book(guestId, "101", day(from), day(to), 2);
    }

    @Test
    void checkInOnlyWithinBookedWindow() {
        Reservation early = book(16, 18);
        assertThrows(ValidationException.class, () -> hotel.stays.checkIn(early.getId()));

        Reservation tooLate = hotel.reservations.book(guestId, "101", day(14), day(15), 1);
        hotel.clock.set(at(15, 8));
        assertThrows(ValidationException.class, () -> hotel.stays.checkIn(tooLate.getId()));

        hotel.clock.set(at(17, 10));
        Reservation lateArrival = hotel.stays.checkIn(early.getId());
        assertEquals(ReservationStatus.CHECKED_IN, lateArrival.getStatus());
        assertEquals(at(17, 10), lateArrival.getCheckedInAt());
    }

    @Test
    void cannotCheckInTwiceOrAfterCancel() {
        Reservation r = book(14, 16);
        hotel.stays.checkIn(r.getId());
        assertThrows(ValidationException.class, () -> hotel.stays.checkIn(r.getId()));

        Reservation other = hotel.reservations.book(guestId, "101", day(16), day(17), 1);
        hotel.reservations.cancel(other.getId());
        hotel.clock.set(at(16, 9));
        assertThrows(ValidationException.class, () -> hotel.stays.checkIn(other.getId()));
        assertThrows(NotFoundException.class, () -> hotel.stays.checkIn("R9999"));
    }

    @Test
    void stayLookupReportsOnlyCheckedInStays() {
        Reservation r = book(14, 16);
        assertTrue(hotel.stays.findActiveStay(r.getId()).isEmpty());

        hotel.stays.checkIn(r.getId());
        assertEquals(new StayInfo(r.getId(), guestId, "101"), hotel.stays.findActiveStay(r.getId()).orElseThrow());
        assertEquals(1, hotel.stays.listCurrentStays().size());

        hotel.clock.set(at(16, 11));
        hotel.stays.checkOut(r.getId());
        assertTrue(hotel.stays.findActiveStay(r.getId()).isEmpty());
        assertTrue(hotel.stays.findActiveStay("R9999").isEmpty());
    }

    @Test
    void fullStayIsChargedPerNightAndListenerGetsEvent() {
        Reservation r = book(14, 17);
        hotel.clock.set(at(14, 14));
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(17, 11));

        Reservation out = hotel.stays.checkOut(r.getId());

        assertEquals(ReservationStatus.CHECKED_OUT, out.getStatus());
        assertEquals(1_500_000, out.getRoomCharge());
        assertEquals(List.of(new CheckoutEvent(r.getId(), guestId, "101", day(14), day(17), 1_500_000)), received);
        Reservation stored = new CsvReservationRepository(dataDir).findById(r.getId()).orElseThrow();
        assertEquals(ReservationStatus.CHECKED_OUT, stored.getStatus());
        assertEquals(1_500_000, stored.getRoomCharge());
    }

    @Test
    void earlyCheckoutChargesNightsActuallyStayedAndFreesRoom() {
        Reservation r = book(14, 17);
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(15, 10));

        assertEquals(500_000, hotel.stays.checkOut(r.getId()).getRoomCharge());
        List<Room> free = hotel.reservations.findAvailableRooms(RoomType.STANDARD, day(15), day(17), null);
        assertEquals(1, free.size());
    }

    @Test
    void sameDayCheckoutChargesOneNight() {
        Reservation r = book(14, 16);
        hotel.clock.set(at(14, 14));
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(14, 20));

        assertEquals(500_000, hotel.stays.checkOut(r.getId()).getRoomCharge());
        assertEquals(day(14), received.get(0).checkInDate());
        assertEquals(day(14), received.get(0).checkOutDate());
    }

    @Test
    void overstayKeepsRoomOccupiedAndIsCharged() {
        Reservation r = book(14, 16);
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(17, 9));

        assertTrue(hotel.reservations.findAvailableRooms(RoomType.STANDARD, day(17), day(18), null).isEmpty());
        assertThrows(ValidationException.class, () -> hotel.reservations.book(guestId, "101", day(17), day(18), 1));

        hotel.clock.set(at(18, 11));
        assertEquals(2_000_000, hotel.stays.checkOut(r.getId()).getRoomCharge());
    }

    @Test
    void priceChangeAfterBookingDoesNotChangeCharge() {
        Reservation r = book(14, 16);
        hotel.rooms.updateRoom("101", RoomType.STANDARD, 900_000);
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(16, 11));

        assertEquals(1_000_000, hotel.stays.checkOut(r.getId()).getRoomCharge());
    }

    @Test
    void switchingStrategyChangesChargeWithoutTouchingReservation() {
        Reservation r = book(17, 20);
        hotel.clock.set(at(17, 14));
        hotel.stays.checkIn(r.getId());
        hotel.pricing.setStrategy(new WeekendSurchargePricing(0.2));
        hotel.clock.set(at(20, 11));

        // Đêm thứ Năm 500, thứ Sáu 600, thứ Bảy 600.
        assertEquals(1_700_000, hotel.stays.checkOut(r.getId()).getRoomCharge());
    }

    @Test
    void checkoutRequiresCheckedInStay() {
        Reservation r = book(14, 16);

        assertThrows(ValidationException.class, () -> hotel.stays.checkOut(r.getId()));
        assertTrue(received.isEmpty());
    }

    @Test
    void failingListenerDoesNotUndoCheckoutOrSilenceOthers() {
        List<CheckoutEvent> second = new ArrayList<>();
        CheckoutListener failing = e -> {
            throw new IllegalStateException("lỗi lập hóa đơn");
        };
        hotel.stays.addCheckoutListener(failing);
        hotel.stays.addCheckoutListener(second::add);
        Reservation r = book(14, 16);
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(16, 11));

        HotelException e = assertThrows(HotelException.class, () -> hotel.stays.checkOut(r.getId()));

        assertTrue(e.getMessage().contains("lỗi lập hóa đơn"), e.getMessage());
        assertEquals(ReservationStatus.CHECKED_OUT, hotel.reservations.getReservation(r.getId()).getStatus());
        assertEquals(1, received.size());
        assertEquals(1, second.size());

        hotel.stays.removeCheckoutListener(failing);
        hotel.stays.republishCheckout(r.getId());
        assertEquals(2, received.size());
        assertEquals(received.get(0), received.get(1));
    }

    @Test
    void republishRequiresCheckedOutStay() {
        Reservation r = book(14, 16);

        assertThrows(ValidationException.class, () -> hotel.stays.republishCheckout(r.getId()));
    }

    @Test
    void sameListenerIsRegisteredOnce() {
        List<CheckoutEvent> events = new ArrayList<>();
        CheckoutListener listener = events::add;
        hotel.stays.addCheckoutListener(listener);
        hotel.stays.addCheckoutListener(listener);
        Reservation r = book(14, 15);
        hotel.stays.checkIn(r.getId());
        hotel.clock.set(at(15, 11));

        hotel.stays.checkOut(r.getId());

        assertEquals(1, events.size());
        assertThrows(NullPointerException.class, () -> hotel.stays.addCheckoutListener(null));
    }

    @Test
    void cannotCheckInWhilePreviousGuestIsStillThere() {
        Reservation first = book(14, 15);
        hotel.stays.checkIn(first.getId());
        Reservation next = book(15, 16);

        hotel.clock.set(at(15, 9));
        assertThrows(ValidationException.class, () -> hotel.stays.checkIn(next.getId()));

        hotel.stays.checkOut(first.getId());
        assertEquals(ReservationStatus.CHECKED_IN, hotel.stays.checkIn(next.getId()).getStatus());
    }    
}
