package vn.edu.hust.hotel.model;

import java.util.List;

/**
 * Phòng tiêu chuẩn: tối đa 2 khách.
 */
public class StandardRoom extends Room {

    private static final List<String> AMENITIES = List.of("Giường đôi", "Điều hòa", "TV", "Wi-Fi");

    StandardRoom(String number, long basePrice, boolean active) {
        super(number, basePrice, active);
    }

    @Override
    public RoomType getType() {
        return RoomType.STANDARD;
    }

    @Override
    public int getCapacity() {
        return 2;
    }

    @Override
    public List<String> getAmenities() {
        return AMENITIES;
    }
}
