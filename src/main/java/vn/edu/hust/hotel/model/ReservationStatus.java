package vn.edu.hust.hotel.model;

/**
 * Trạng thái của một đặt phòng.
 * <pre>
 * BOOKED ──nhận phòng──► CHECKED_IN ──trả phòng──► CHECKED_OUT
 *    └─────hủy─────► CANCELLED
 * </pre>
 */
public enum ReservationStatus {
    BOOKED("Đã đặt"),
    CHECKED_IN("Đang ở"),
    CHECKED_OUT("Đã trả phòng"),
    CANCELLED("Đã hủy");

    private final String displayName;

    ReservationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Lượt đặt ở trạng thái này đang giữ phòng. */
    public boolean occupiesRoom() {
        return this == BOOKED || this == CHECKED_IN;
    }
}
