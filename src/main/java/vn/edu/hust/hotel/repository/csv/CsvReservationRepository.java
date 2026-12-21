package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.repository.ReservationRepository;

/**
 * Lưu các lượt đặt phòng trong file {@code reservations.csv}.
 * Thời điểm nhận/trả phòng thực tế để trống khi chưa xảy ra.
 */
public class CsvReservationRepository extends AbstractCsvRepository<Reservation> implements ReservationRepository {

    public static final String FILE_NAME = "reservations.csv";
    private static final List<String> HEADER = List.of("id", "guest_id", "room_number", "room_type",
            "booked_base_price", "check_in", "check_out", "guests", "created_at", "status", "checked_in_at",
            "checked_out_at", "room_charge");

    public CsvReservationRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(Reservation r) {
        return List.of(r.getId(), r.getGuestId(), r.getRoomNumber(), r.getRoomType().name(),
                Long.toString(r.getBookedBasePrice()), r.getCheckInDate().toString(), r.getCheckOutDate().toString(),
                Integer.toString(r.getNumberOfGuests()), r.getCreatedAt().toString(), r.getStatus().name(),
                format(r.getCheckedInAt()), format(r.getCheckedOutAt()), Long.toString(r.getRoomCharge()));
    }

    @Override
    protected Reservation fromRow(CsvFile.Row r) {
        return new Reservation(r.get(0), r.get(1), r.get(2), RoomType.valueOf(r.get(3).trim()),
                parseLong(r.get(4)), parseDate(r.get(5)), parseDate(r.get(6)), parseInt(r.get(7)),
                parseDateTime(r.get(8)), ReservationStatus.valueOf(r.get(9).trim()), parseOptional(r.get(10)),
                parseOptional(r.get(11)), parseLong(r.get(12)));
    }

    @Override
    protected String keyOf(Reservation reservation) {
        return reservation.getId();
    }

    @Override
    public Optional<Reservation> findById(String id) {
        return findByKey(id);
    }

    @Override
    public List<Reservation> findByRoomNumber(String roomNumber) {
        return findAll().stream().filter(r -> r.getRoomNumber().equals(roomNumber)).toList();
    }

    @Override
    public String nextId() {
        return nextId("R");
    }

    private static String format(LocalDateTime value) {
        return value == null ? "" : value.toString();
    }

    private static LocalDateTime parseOptional(String value) {
        return value.isBlank() ? null : parseDateTime(value);
    }
}
