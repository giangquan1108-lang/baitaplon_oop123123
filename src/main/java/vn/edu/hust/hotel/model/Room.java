package vn.edu.hust.hotel.model;

import java.util.List;
import java.util.Objects;

/**
 * Một phòng của khách sạn. Mỗi loại phòng là một lớp con, tự quy định sức chứa và tiện nghi.
 * Đối tượng phòng được tạo qua {@link RoomFactory}, nơi gọi không cần biết lớp cụ thể.
 */
public abstract class Room {

    private final String number;
    private long basePrice;
    private boolean active;

    protected Room(String number, long basePrice, boolean active) {
        this.number = Objects.requireNonNull(number, "number");
        this.basePrice = basePrice;
        this.active = active;
    }

    public abstract RoomType getType();

    /** Số khách tối đa ở được trong phòng. */
    public abstract int getCapacity();

    /** Các tiện nghi của loại phòng. */
    public abstract List<String> getAmenities();

    public String getNumber() {
        return number;
    }

    /** Giá cơ bản một đêm (đồng), trước khi áp chiến lược tính giá. */
    public long getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(long basePrice) {
        this.basePrice = basePrice;
    }

    /** Phòng đang sử dụng; phòng ngừng sử dụng không được đặt. */
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Room other)) {
            return false;
        }
        return number.equals(other.number)
                && getType() == other.getType()
                && basePrice == other.basePrice
                && active == other.active;
    }

    @Override
    public int hashCode() {
        return Objects.hash(number, getType(), basePrice, active);
    }

    @Override
    public String toString() {
        return "Phòng " + number + " (" + getType().getDisplayName() + ")";
    }
}
