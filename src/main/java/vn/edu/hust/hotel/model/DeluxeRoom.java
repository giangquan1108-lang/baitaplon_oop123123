package vn.edu.hust.hotel.model;

import java.util.List;

/**
 * Phòng Deluxe: tối đa 3 khách, rộng hơn và có thêm minibar, bồn tắm.
 */
public class DeluxeRoom extends Room {

    private static final List<String> AMENITIES =
            List.of("Giường đôi lớn", "Điều hòa", "TV", "Wi-Fi", "Minibar", "Bồn tắm");

    DeluxeRoom(String number, long basePrice, boolean active) {
        super(number, basePrice, active);
    }

    @Override
    public RoomType getType() {
        return RoomType.DELUXE;
    }

    @Override
    public int getCapacity() {
        return 3;
    }

    @Override
    public List<String> getAmenities() {
        return AMENITIES;
    }
}
