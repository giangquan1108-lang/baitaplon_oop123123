package vn.edu.hust.hotel.service.pricing;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;

import vn.edu.hust.hotel.model.Room;

/**
 * Các đêm bắt đầu vào ngày lễ được cộng phụ thu theo tỉ lệ; các đêm khác tính giá cơ bản.
 * Ngày lễ cho bằng ngày-tháng dương lịch và lặp lại mỗi năm, nên chưa gồm Tết Nguyên đán và Giỗ Tổ
 * (tính theo âm lịch).
 */
public class HolidayPricing implements PricingStrategy {

    /** Tết Dương lịch, 30/4, 1/5 và Quốc khánh. */
    public static final Set<MonthDay> SOLAR_HOLIDAYS = Set.of(
            MonthDay.of(1, 1), MonthDay.of(4, 30), MonthDay.of(5, 1), MonthDay.of(9, 2));

    private final Set<MonthDay> holidays;
    private final double surchargeRate;

    /**
     * @param holidays      các ngày lễ, theo ngày-tháng
     * @param surchargeRate tỉ lệ phụ thu, ví dụ 0.5 là +50%
     */
    public HolidayPricing(Set<MonthDay> holidays, double surchargeRate) {
        this.holidays = Set.copyOf(holidays);
        this.surchargeRate = PricingStrategy.requireRate(surchargeRate);
    }

    @Override
    public String getName() {
        return "Phụ thu ngày lễ " + Math.round(surchargeRate * 100) + "%";
    }

    public boolean isHoliday(LocalDate date) {
        return holidays.contains(MonthDay.from(date));
    }

    @Override
    public long nightlyRate(Room room, LocalDate night) {
        if (isHoliday(night)) {
            return PricingStrategy.withSurcharge(room.getBasePrice(), surchargeRate);
        }
        return room.getBasePrice();
    }
}
