package vn.edu.hust.hotel.model;

import java.util.List;

/**
 * Phòng Suite: tối đa 4 khách, có phòng khách riêng.
 */
public class SuiteRoom extends Room {

    private static final List<String> AMENITIES = List.of("Phòng ngủ riêng", "Phòng khách", "Điều hòa", "TV",
            "Wi-Fi", "Minibar", "Bồn tắm", "Ban công");

    SuiteRoom(String number, long basePrice, boolean active) {
        super(number, basePrice, active);
    }

    @Override
    public RoomType getType() {
        return RoomType.SUITE;
    }

    @Override
    public int getCapacity() {
        return 4;
    }

    @Override
    public List<String> getAmenities() {
        return AMENITIES;
    }
}
