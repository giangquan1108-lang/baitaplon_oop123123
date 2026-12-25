package vn.edu.hust.hotel.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.repository.GuestRepository;
import vn.edu.hust.hotel.repository.ReservationRepository;
import vn.edu.hust.hotel.repository.RoomRepository;
import vn.edu.hust.hotel.service.pricing.PricingContext;

/**
 * UC02 – Tìm phòng trống, UC03 – Đặt phòng, UC04 – Hủy đặt phòng.
 * Khoảng lưu trú là nửa mở [ngày nhận, ngày trả): khách trả phòng ngày D thì phòng nhận khách mới được ngay ngày D.
 */
public class ReservationService {

    /** Số đêm tối đa của một lượt đặt. */
    public static final int MAX_NIGHTS = 30;

    private final ReservationRepository reservations;
    private final RoomRepository rooms;
    private final GuestRepository guests;
    private final PricingContext pricing;
    private final Clock clock;
    private final AccessControl access;

    public ReservationService(ReservationRepository reservations, RoomRepository rooms, GuestRepository guests,
            PricingContext pricing, Clock clock, AccessControl access) {
        this.reservations = Objects.requireNonNull(reservations);
        this.rooms = Objects.requireNonNull(rooms);
        this.guests = Objects.requireNonNull(guests);
        this.pricing = Objects.requireNonNull(pricing);
        this.clock = Objects.requireNonNull(clock);
        this.access = Objects.requireNonNull(access);
    }

    /**
     * Các phòng đang sử dụng còn trống trong cả khoảng [from, to).
     *
     * @param type           loại phòng cần tìm, null là mọi loại
     * @param numberOfGuests số khách, null là không lọc theo sức chứa
     */
    public List<Room> findAvailableRooms(RoomType type, LocalDate from, LocalDate to, Integer numberOfGuests) {
        validateStay(from, to);
        if (numberOfGuests != null && numberOfGuests < 1) {
            throw new ValidationException("Số khách phải từ 1 trở lên, đang là " + numberOfGuests);
        }
        LocalDate today = today();
        List<Reservation> all = reservations.findAll();
        return rooms.findAll().stream()
                .filter(Room::isActive)
                .filter(room -> type == null || room.getType() == type)
                .filter(room -> numberOfGuests == null || room.getCapacity() >= numberOfGuests)
                .filter(room -> isFree(room.getNumber(), from, to, all, today))
                .toList();
    }

    /** Tiền phòng dự kiến cho khoảng [from, to) theo giá và chiến lược hiện hành. */
    public long quote(String roomNumber, LocalDate from, LocalDate to) {
        validateStay(from, to);
        return pricing.calculate(getRoom(roomNumber), from, to);
    }

    /** Đặt phòng cho khách. Loại và giá cơ bản của phòng được chốt vào đặt phòng. */
    public Reservation book(String guestId, String roomNumber, LocalDate from, LocalDate to, int numberOfGuests) {
        access.require(Permission.BOOK_ROOMS);
        String gid = TextUtils.required(guestId, "Mã khách");
        if (guests.findById(gid).isEmpty()) {
            throw new NotFoundException("Không tìm thấy khách có mã " + gid);
        }
        validateStay(from, to);
        Room room = getRoom(roomNumber);
        if (!room.isActive()) {
            throw new ValidationException(room + " đang ngừng sử dụng");
        }
        if (numberOfGuests < 1 || numberOfGuests > room.getCapacity()) {
            throw new ValidationException(room + " nhận tối đa " + room.getCapacity() + " khách, đang đặt cho "
                    + numberOfGuests + " khách");
        }
        if (!isFree(room.getNumber(), from, to, reservations.findAll(), today())) {
            throw new ValidationException(room + " đã có khách trong khoảng " + from + " → " + to);
        }
        Reservation reservation = Reservation.book(reservations.nextId(), gid, room, from, to, numberOfGuests,
                LocalDateTime.now(clock));
        reservations.save(reservation);
        return reservation;
    }

    /** Hủy đặt phòng chưa nhận phòng. */
    public Reservation cancel(String reservationId) {
        access.require(Permission.BOOK_ROOMS);
        Reservation reservation = getReservation(reservationId);
        reservation.cancel();
        reservations.save(reservation);
        return reservation;
    }

    public Reservation getReservation(String reservationId) {
        return reservations.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đặt phòng có mã " + reservationId));
    }

    public List<Reservation> listAll() {
        return reservations.findAll();
    }

    public List<Reservation> listByGuest(String guestId) {
        return reservations.findAll().stream().filter(r -> r.getGuestId().equals(guestId)).toList();
    }

    public List<Reservation> listByStatus(ReservationStatus status) {
        return reservations.findAll().stream().filter(r -> r.getStatus() == status).toList();
    }

    private Room getRoom(String roomNumber) {
        String number = RoomService.normalizeNumber(roomNumber);
        return rooms.findByNumber(number).orElseThrow(() -> new NotFoundException("Không tìm thấy phòng " + number));
    }

    private static boolean isFree(String roomNumber, LocalDate from, LocalDate to, List<Reservation> all,
            LocalDate today) {
        return all.stream()
                .filter(r -> r.getRoomNumber().equals(roomNumber))
                .noneMatch(r -> r.blocks(from, to, today));
    }

    private void validateStay(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ValidationException("Chưa chọn ngày nhận hoặc ngày trả phòng");
        }
        if (from.isBefore(today())) {
            throw new ValidationException("Ngày nhận phòng " + from + " đã qua");
        }
        if (!to.isAfter(from)) {
            throw new ValidationException("Ngày trả phòng phải sau ngày nhận phòng");
        }
        long nights = ChronoUnit.DAYS.between(from, to);
        if (nights > MAX_NIGHTS) {
            throw new ValidationException("Mỗi lượt đặt tối đa " + MAX_NIGHTS + " đêm, đang là " + nights + " đêm");
        }
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
