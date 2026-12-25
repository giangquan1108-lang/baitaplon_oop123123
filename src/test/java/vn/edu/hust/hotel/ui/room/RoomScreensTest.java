package vn.edu.hust.hotel.ui.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.TestContexts;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.service.pricing.WeekendSurchargePricing;
import vn.edu.hust.hotel.ui.RecordingDialogs;

/**
 * Thao tác trên các màn hình phân hệ 1 bằng cách gọi hàm của panel, như khi người dùng bấm nút.
 * Ngày giả lập là thứ Hai 14/12/2026.
 */
class RoomScreensTest {

    @TempDir
    Path tempDir;

    private AppContext context;
    private RecordingDialogs dialogs;

    @BeforeEach
    void setUp() {
        context = TestContexts.withSampleData(tempDir, LocalDateTime.of(2026, 12, 14, 9, 0));
        dialogs = RecordingDialogs.install();
    }

    @AfterEach
    void tearDown() {
        RecordingDialogs.uninstall();
    }

    private BookingPanel searchDeluxe(String from, String to) {
        BookingPanel panel = new BookingPanel(context);
        panel.typeBox.setSelectedItem(RoomType.DELUXE);
        panel.fromField.setText(from);
        panel.toField.setText(to);
        panel.guestsField.setText("2");
        panel.search();
        return panel;
    }

    private static Guest firstGuest(BookingPanel panel) {
        return panel.guestBox.getItemAt(1);
    }

    @Test
    void searchShowsFreeRoomsWithQuote() {
        BookingPanel panel = searchDeluxe("14/12/2026", "16/12/2026");

        assertNull(dialogs.lastError());
        assertEquals(3, panel.table.getRows().size());
        BookingPanel.Offer first = panel.table.getRows().stream()
                .filter(o -> o.room().getNumber().equals("201")).findFirst().orElseThrow();
        assertEquals(1_600_000, first.quote());
    }

    @Test
    void searchWithBadDateShowsErrorAndKeepsTable() {
        BookingPanel panel = searchDeluxe("31/02/2026", "16/12/2026");

        assertNotNull(dialogs.lastError());
        assertTrue(dialogs.lastError().contains("Ngày nhận phòng"), dialogs.lastError());
        assertTrue(panel.table.getRows().isEmpty());
    }

    @Test
    void bookingNeedsSelectedRoomAndGuest() {
        BookingPanel panel = searchDeluxe("14/12/2026", "16/12/2026");

        panel.book();
        assertTrue(dialogs.lastError().contains("chọn một phòng"), dialogs.lastError());

        panel.table.select(panel.table.getRows().get(0));
        panel.book();
        assertTrue(dialogs.lastError().contains("chọn khách"), dialogs.lastError());
        assertTrue(context.getReservations().listAll().isEmpty());
    }

    @Test
    void bookThenRoomDisappearsFromSearchAndCanBeCancelled() {
        BookingPanel panel = searchDeluxe("14/12/2026", "16/12/2026");
        BookingPanel.Offer offer = panel.table.getRows().get(0);
        panel.table.select(offer);
        Guest guest = firstGuest(panel);
        panel.guestBox.setSelectedItem(guest);
        // Sửa ô ngày sau khi tìm không ảnh hưởng lượt đặt: dùng đúng điều kiện đã tìm.
        panel.toField.setText("20/12/2026");

        panel.book();

        assertNull(dialogs.lastError());
        Reservation r = context.getReservations().listAll().get(0);
        assertEquals(offer.room().getNumber(), r.getRoomNumber());
        assertEquals(guest.getId(), r.getGuestId());
        assertEquals(LocalDate.of(2026, 12, 16), r.getCheckOutDate());
        assertEquals(2, r.getNumberOfGuests());
        assertFalse(panel.table.getRows().stream().anyMatch(o -> o.room().equals(offer.room())));

        ReservationListPanel list = new ReservationListPanel(context);
        assertEquals(1, list.table.getRows().size());
        list.table.select(list.table.getRows().get(0));
        list.cancelSelected();

        assertEquals(ReservationStatus.CANCELLED, context.getReservations().getReservation(r.getId()).getStatus());
        list.statusBox.setSelectedItem(ReservationStatus.BOOKED);
        assertTrue(list.table.getRows().isEmpty());
    }

    @Test
    void cancelIsSkippedWhenUserSaysNo() {
        Guest guest = context.getGuests().listAll().get(0);
        Reservation r = context.getReservations().book(guest.getId(), "101",
                LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16), 1);
        ReservationListPanel list = new ReservationListPanel(context);
        list.table.select(list.table.getRows().get(0));
        dialogs.answer = false;

        list.cancelSelected();

        assertEquals(ReservationStatus.BOOKED, context.getReservations().getReservation(r.getId()).getStatus());
    }

    @Test
    void reservationListFiltersByKeyword() {
        Guest a = context.getGuests().listAll().get(0);
        Guest b = context.getGuests().listAll().get(1);
        context.getReservations().book(a.getId(), "101", LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16), 1);
        context.getReservations().book(b.getId(), "301", LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16), 1);
        ReservationListPanel list = new ReservationListPanel(context);

        list.keywordField.setText(b.getFullName().toUpperCase());
        list.refresh();
        assertEquals(1, list.table.getRows().size());
        assertEquals(b.getId(), list.table.getRows().get(0).getGuestId());

        list.keywordField.setText("301");
        list.refresh();
        assertEquals(1, list.table.getRows().size());
        assertEquals("301", list.table.getRows().get(0).getRoomNumber());
    }

    @Test
    void checkInThenCheckOutReportsTheNewInvoice() {
        Guest guest = context.getGuests().listAll().get(0);
        Reservation r = context.getReservations().book(guest.getId(), "201",
                LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 16), 2);
        StayPanel panel = new StayPanel(context);
        assertEquals(1, panel.arrivals.getRows().size());

        panel.checkOutSelected();
        assertTrue(dialogs.lastError().contains("khách đang ở"), dialogs.lastError());

        panel.arrivals.select(panel.arrivals.getRows().get(0));
        panel.checkInSelected();
        assertTrue(panel.arrivals.getRows().isEmpty());
        assertEquals(1, panel.inHouse.getRows().size());

        panel.inHouse.select(panel.inHouse.getRows().get(0));
        panel.checkOutSelected();

        assertTrue(panel.inHouse.getRows().isEmpty());
        Invoice invoice = context.getInvoices().findByReservation(r.getId()).orElseThrow();
        assertTrue(dialogs.lastInfo().contains(invoice.getId()), dialogs.lastInfo());
        assertEquals(ReservationStatus.CHECKED_OUT, context.getReservations().getReservation(r.getId()).getStatus());
    }

    @Test
    void checkedOutRoomWaitsForCleaningUntilMarked() {
        Guest guest = context.getGuests().listAll().get(0);
        Reservation r = context.getReservations().book(guest.getId(), "201",
                LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 16), 2);
        context.getStays().checkIn(r.getId());
        StayPanel panel = new StayPanel(context);
        assertEquals(0, panel.cleaningBox.getItemCount());

        panel.inHouse.select(panel.inHouse.getRows().get(0));
        panel.checkOutSelected();
        assertEquals(1, panel.cleaningBox.getItemCount());
        assertEquals("201", panel.cleaningBox.getItemAt(0));

        panel.markCleaned();
        assertNull(dialogs.lastError());
        assertEquals(0, panel.cleaningBox.getItemCount());
    }

    @Test
    void checkInBeforeArrivalDateShowsError() {
        Guest guest = context.getGuests().listAll().get(0);
        context.getReservations().book(guest.getId(), "201", LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22), 1);
        StayPanel panel = new StayPanel(context);
        panel.arrivals.select(panel.arrivals.getRows().get(0));

        panel.checkInSelected();

        assertTrue(dialogs.lastError().contains("Chưa đến ngày nhận phòng"), dialogs.lastError());
        assertTrue(context.getStays().listCurrentStays().isEmpty());
    }

    @Test
    void roomPanelAddsUpdatesAndDeactivatesRooms() {
        RoomPanel panel = new RoomPanel(context);
        panel.numberField.setText("105");
        panel.typeBox.setSelectedItem(RoomType.STANDARD);
        panel.priceField.setText("520.000");
        panel.addRoom();

        assertNull(dialogs.lastError());
        Room added = context.getRooms().getRoom("105");
        assertEquals(520_000, added.getBasePrice());
        assertEquals(10, panel.table.getRows().size());

        panel.typeBox.setSelectedItem(RoomType.DELUXE);
        panel.priceField.setText("900000");
        panel.updateRoom();
        assertEquals(RoomType.DELUXE, context.getRooms().getRoom("105").getType());

        panel.deactivateRoom();
        assertFalse(context.getRooms().getRoom("105").isActive());
        panel.reactivateRoom();
        assertTrue(context.getRooms().getRoom("105").isActive());

        panel.priceField.setText("không biết");
        panel.addRoom();
        assertTrue(dialogs.lastError().contains("Giá phòng"), dialogs.lastError());
    }

    @Test
    void holidayPricingCanBeChosenByManager() {
        RoomPanel rooms = new RoomPanel(context);
        rooms.strategyBox.setSelectedIndex(3);
        rooms.applyStrategy();

        assertTrue(dialogs.lastInfo().contains("ngày lễ 50%"), dialogs.lastInfo());
        // Đêm 31/12 giá thường 800.000, đêm 1/1 phụ thu 50%.
        BookingPanel.Offer offer = searchDeluxe("31/12/2026", "02/01/2027").table.getRows().stream()
                .filter(o -> o.room().getNumber().equals("201")).findFirst().orElseThrow();
        assertEquals(2_000_000, offer.quote());
    }

    @Test
    void changingPricingStrategyChangesQuote() {
        RoomPanel rooms = new RoomPanel(context);
        rooms.strategyBox.setSelectedIndex(1);
        rooms.applyStrategy();

        assertTrue(context.getPricing().getStrategy() instanceof WeekendSurchargePricing);
        // Thứ Sáu 18/12 → Chủ nhật 20/12: hai đêm cuối tuần, phụ thu 20%.
        BookingPanel booking = searchDeluxe("18/12/2026", "20/12/2026");
        BookingPanel.Offer offer = booking.table.getRows().stream()
                .filter(o -> o.room().getNumber().equals("201")).findFirst().orElseThrow();
        assertEquals(1_920_000, offer.quote());
    }
}
