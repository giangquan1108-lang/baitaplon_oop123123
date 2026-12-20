package vn.edu.hust.hotel.service.pricing;

import java.time.LocalDate;

import vn.edu.hust.hotel.model.Room;

/**
 * Mọi đêm đều tính theo giá cơ bản của phòng.
 */
public class FlatRatePricing implements PricingStrategy {

    @Override
    public String getName() {
        return "Giá cố định";
    }

    @Override
    public long nightlyRate(Room room, LocalDate night) {
        return room.getBasePrice();
    }
}
