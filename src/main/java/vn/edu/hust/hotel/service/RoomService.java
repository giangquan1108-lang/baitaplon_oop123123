package vn.edu.hust.hotel.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomFactory;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.repository.ReservationRepository;
import vn.edu.hust.hotel.repository.RoomRepository;
import vn.edu.hust.hotel.service.pricing.PricingContext;
import vn.edu.hust.hotel.service.pricing.PricingStrategy;

/**
 * UC01 – Quản lý danh sách phòng: thêm, sửa, ngừng sử dụng. Phòng không bị xóa để lịch sử đặt phòng
 * vẫn tra được.
 */
public class RoomService {

    private static final Pattern NUMBER = Pattern.compile("[A-Z0-9]{1,10}");

    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final PricingContext pricing;
    private final AccessControl access;

    public RoomService(RoomRepository rooms, ReservationRepository reservations, PricingContext pricing,
            AccessControl access) {
        this.rooms = Objects.requireNonNull(rooms);
        this.reservations = Objects.requireNonNull(reservations);
        this.pricing = Objects.requireNonNull(pricing);
        this.access = Objects.requireNonNull(access);
    }

    public Room addRoom(String number, RoomType type, long basePrice) {
        access.require(Permission.MANAGE_ROOMS);
        String normalized = normalizeNumber(number);
        if (rooms.findByNumber(normalized).isPresent()) {
            throw new ValidationException("Phòng " + normalized + " đã tồn tại");
        }
        requirePrice(basePrice);
        Room room = RoomFactory.createRoom(type, normalized, basePrice, true);
        rooms.save(room);
        return room;
    }

    /**
     * Sửa loại phòng và giá cơ bản. Giá mới áp dụng cho các lượt đặt từ nay; lượt đã đặt giữ giá đã chốt.
     * Không đổi được loại phòng khi phòng còn lượt đặt đang giữ phòng, vì sức chứa có thể thay đổi.
     */
    public Room updateRoom(String number, RoomType type, long basePrice) {
        access.require(Permission.MANAGE_ROOMS);
        Room current = getRoom(number);
        if (type == null) {
            throw new ValidationException("Chưa chọn loại phòng");
        }
        requirePrice(basePrice);
        if (type != current.getType() && hasActiveReservations(current.getNumber())) {
            throw new ValidationException("Phòng " + current.getNumber()
                    + " đang có lượt đặt chưa kết thúc, không thể đổi loại phòng");
        }
        Room updated = RoomFactory.createRoom(type, current.getNumber(), basePrice, current.isActive());
        rooms.save(updated);
        return updated;
    }

    /** Ngừng sử dụng phòng; không được khi phòng còn lượt đặt chưa kết thúc. */
    public Room deactivate(String number) {
        access.require(Permission.MANAGE_ROOMS);
        Room room = getRoom(number);
        if (hasActiveReservations(room.getNumber())) {
            throw new ValidationException("Phòng " + room.getNumber()
                    + " đang có lượt đặt chưa kết thúc, hãy hủy hoặc hoàn tất trước khi ngừng sử dụng");
        }
        room.setActive(false);
        rooms.save(room);
        return room;
    }

    public Room reactivate(String number) {
        access.require(Permission.MANAGE_ROOMS);
        Room room = getRoom(number);
        room.setActive(true);
        rooms.save(room);
        return room;
    }

    /** Đổi cách tính giá phòng cho mọi báo giá và mọi lần trả phòng từ nay. */
    public void changePricing(PricingStrategy strategy) {
        access.require(Permission.MANAGE_ROOMS);
        if (strategy == null) {
            throw new ValidationException("Chưa chọn cách tính giá");
        }
        pricing.setStrategy(strategy);
    }

    public Room getRoom(String number) {
        String normalized = normalizeNumber(number);
        return rooms.findByNumber(normalized)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phòng " + normalized));
    }

    public List<Room> listAll() {
        return rooms.findAll();
    }

    public List<Room> listActive() {
        return rooms.findAll().stream().filter(Room::isActive).toList();
    }

    private boolean hasActiveReservations(String roomNumber) {
        return reservations.findByRoomNumber(roomNumber).stream().anyMatch(r -> r.getStatus().occupiesRoom());
    }

    private static void requirePrice(long basePrice) {
        if (basePrice <= 0) {
            throw new ValidationException("Giá phòng phải lớn hơn 0, đang là " + basePrice);
        }
    }

    static String normalizeNumber(String number) {
        String normalized = TextUtils.required(number, "Số phòng").toUpperCase(Locale.ROOT);
        if (!NUMBER.matcher(normalized).matches()) {
            throw new ValidationException("Số phòng chỉ gồm chữ không dấu và số, tối đa 10 ký tự, đang là '"
                    + normalized + "'");
        }
        return normalized;
    }
}
