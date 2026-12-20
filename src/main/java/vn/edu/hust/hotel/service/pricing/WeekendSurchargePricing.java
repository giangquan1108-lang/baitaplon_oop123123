package vn.edu.hust.hotel.service.pricing;

import java.time.DayOfWeek;
import java.time.LocalDate;

import vn.edu.hust.hotel.model.Room;

/**
 * Đêm thứ Sáu và thứ Bảy được cộng phụ thu theo tỉ lệ; các đêm khác tính giá cơ bản.
 */
public class WeekendSurchargePricing implements PricingStrategy {

    private final double surchargeRate;

    /**
     * @param surchargeRate tỉ lệ phụ thu, ví dụ 0.2 là +20%
     */
    public WeekendSurchargePricing(double surchargeRate) {
        this.surchargeRate = PricingStrategy.requireRate(surchargeRate);
    }

    public double getSurchargeRate() {
        return surchargeRate;
    }

    @Override
    public String getName() {
        return "Phụ thu cuối tuần " + Math.round(surchargeRate * 100) + "%";
    }

    @Override
    public long nightlyRate(Room room, LocalDate night) {
        DayOfWeek day = night.getDayOfWeek();
        if (day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY) {
            return PricingStrategy.withSurcharge(room.getBasePrice(), surchargeRate);
        }
        return room.getBasePrice();
    }
}
