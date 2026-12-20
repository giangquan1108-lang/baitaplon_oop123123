package vn.edu.hust.hotel.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Một lượt đặt phòng. Khoảng lưu trú dự kiến là nửa mở [ngày nhận, ngày trả).
 * <p>
 * Loại phòng và giá cơ bản được chốt lúc đặt, nên quản lý đổi giá phòng sau đó không làm đổi tiền của khách
 * đã đặt. Việc chuyển trạng thái chỉ đi qua {@link #checkIn}, {@link #checkOut} và {@link #cancel}, mỗi hàm tự
 * kiểm tra trạng thái hiện tại.
 */
public class Reservation {

    private final String id;
    private final String guestId;
    private final String roomNumber;
    private final RoomType roomType;
    private final long bookedBasePrice;
    private final LocalDate checkInDate;
    private final LocalDate checkOutDate;
    private final int numberOfGuests;
    private final LocalDateTime createdAt;
    private ReservationStatus status;
    private LocalDateTime checkedInAt;
    private LocalDateTime checkedOutAt;
    private long roomCharge;

    /** Dựng đầy đủ một đặt phòng (dùng khi đọc lại từ file). */
    public Reservation(String id, String guestId, String roomNumber, RoomType roomType, long bookedBasePrice,
            LocalDate checkInDate, LocalDate checkOutDate, int numberOfGuests, LocalDateTime createdAt,
            ReservationStatus status, LocalDateTime checkedInAt, LocalDateTime checkedOutAt, long roomCharge) {
        this.id = Objects.requireNonNull(id, "id");
        this.guestId = Objects.requireNonNull(guestId, "guestId");
        this.roomNumber = Objects.requireNonNull(roomNumber, "roomNumber");
        this.roomType = Objects.requireNonNull(roomType, "roomType");
        this.bookedBasePrice = bookedBasePrice;
        this.checkInDate = Objects.requireNonNull(checkInDate, "checkInDate");
        this.checkOutDate = Objects.requireNonNull(checkOutDate, "checkOutDate");
        this.numberOfGuests = numberOfGuests;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.status = Objects.requireNonNull(status, "status");
        this.checkedInAt = checkedInAt;
        this.checkedOutAt = checkedOutAt;
        this.roomCharge = roomCharge;
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new ValidationException("Ngày trả phòng phải sau ngày nhận phòng");
        }
        if ((status == ReservationStatus.CHECKED_IN || status == ReservationStatus.CHECKED_OUT) && checkedInAt == null) {
            throw new ValidationException("Đặt phòng " + id + " ở trạng thái " + status + " nhưng thiếu thời điểm nhận phòng");
        }
        if (status == ReservationStatus.CHECKED_OUT && checkedOutAt == null) {
            throw new ValidationException("Đặt phòng " + id + " đã trả phòng nhưng thiếu thời điểm trả phòng");
        }
    }

    /** Tạo đặt phòng mới ở trạng thái {@link ReservationStatus#BOOKED}, chốt loại và giá của phòng. */
    public static Reservation book(String id, String guestId, Room room, LocalDate checkInDate,
            LocalDate checkOutDate, int numberOfGuests, LocalDateTime createdAt) {
        return new Reservation(id, guestId, room.getNumber(), room.getType(), room.getBasePrice(), checkInDate,
                checkOutDate, numberOfGuests, createdAt, ReservationStatus.BOOKED, null, null, 0);
    }

    public void cancel() {
        requireStatus(ReservationStatus.BOOKED, "hủy");
        status = ReservationStatus.CANCELLED;
    }

    public void checkIn(LocalDateTime at) {
        requireStatus(ReservationStatus.BOOKED, "nhận phòng");
        checkedInAt = Objects.requireNonNull(at);
        status = ReservationStatus.CHECKED_IN;
    }

    /**
     * @param roomCharge tiền phòng đã tính cho lượt lưu trú (đồng)
     */
    public void checkOut(LocalDateTime at, long roomCharge) {
        requireStatus(ReservationStatus.CHECKED_IN, "trả phòng");
        if (at.isBefore(checkedInAt)) {
            throw new ValidationException("Thời điểm trả phòng trước thời điểm nhận phòng");
        }
        if (roomCharge < 0) {
            throw new ValidationException("Tiền phòng không được âm");
        }
        checkedOutAt = at;
        this.roomCharge = roomCharge;
        status = ReservationStatus.CHECKED_OUT;
    }

    private void requireStatus(ReservationStatus expected, String action) {
        if (status != expected) {
            throw new ValidationException("Không thể " + action + " đặt phòng " + id + " đang ở trạng thái '"
                    + status.getDisplayName() + "'");
        }
    }

    /**
     * Ngày (không tính) mà lượt này giữ phòng tới. Lượt đang ở chiếm phòng ít nhất tới hết hôm nay,
     * kể cả khi khách ở quá ngày trả dự kiến.
     */
    public LocalDate occupiedUntil(LocalDate today) {
        if (status == ReservationStatus.CHECKED_IN && !checkOutDate.isAfter(today)) {
            return today.plusDays(1);
        }
        return checkOutDate;
    }

    /** Lượt này có giữ phòng trong khoảng [from, to) không. */
    public boolean blocks(LocalDate from, LocalDate to, LocalDate today) {
        return status.occupiesRoom() && checkInDate.isBefore(to) && from.isBefore(occupiedUntil(today));
    }

    /** Phòng theo loại và giá đã chốt lúc đặt, dùng để tính tiền. */
    public Room bookedRoom() {
        return RoomFactory.createRoom(roomType, roomNumber, bookedBasePrice, true);
    }

    /** Số đêm dự kiến. */
    public long plannedNights() {
        return ChronoUnit.DAYS.between(checkInDate, checkOutDate);
    }

    public String getId() {
        return id;
    }

    public String getGuestId() {
        return guestId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public long getBookedBasePrice() {
        return bookedBasePrice;
    }

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    public int getNumberOfGuests() {
        return numberOfGuests;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    /** Thời điểm nhận phòng thực tế, null nếu chưa nhận. */
    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }

    /** Thời điểm trả phòng thực tế, null nếu chưa trả. */
    public LocalDateTime getCheckedOutAt() {
        return checkedOutAt;
    }

    /** Tiền phòng đã tính khi trả phòng (đồng); 0 khi chưa trả phòng. */
    public long getRoomCharge() {
        return roomCharge;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Reservation other)) {
            return false;
        }
        return id.equals(other.id) && guestId.equals(other.guestId) && roomNumber.equals(other.roomNumber)
                && roomType == other.roomType && bookedBasePrice == other.bookedBasePrice
                && checkInDate.equals(other.checkInDate) && checkOutDate.equals(other.checkOutDate)
                && numberOfGuests == other.numberOfGuests && createdAt.equals(other.createdAt)
                && status == other.status && Objects.equals(checkedInAt, other.checkedInAt)
                && Objects.equals(checkedOutAt, other.checkedOutAt) && roomCharge == other.roomCharge;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, status);
    }

    @Override
    public String toString() {
        return "Đặt phòng " + id + " (phòng " + roomNumber + ", " + checkInDate + " → " + checkOutDate + ", "
                + status.getDisplayName() + ")";
    }
}
