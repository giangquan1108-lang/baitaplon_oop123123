package vn.edu.hust.hotel.service.pricing;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Objects;

import vn.edu.hust.hotel.model.Room;

/**
 * Các đêm trong mùa cao điểm được cộng phụ thu theo tỉ lệ. Mùa được cho bằng ngày-tháng bắt đầu và kết thúc
 * (tính cả hai ngày), lặp lại mỗi năm, và được phép vắt qua năm mới (ví dụ 20/12 đến 05/01).
 */
public class PeakSeasonPricing implements PricingStrategy {

    private final MonthDay seasonStart;
    private final MonthDay seasonEnd;
    private final double surchargeRate;

    public PeakSeasonPricing(MonthDay seasonStart, MonthDay seasonEnd, double surchargeRate) {
        this.seasonStart = Objects.requireNonNull(seasonStart, "seasonStart");
        this.seasonEnd = Objects.requireNonNull(seasonEnd, "seasonEnd");
        this.surchargeRate = PricingStrategy.requireRate(surchargeRate);
    }

    @Override
    public String getName() {
        return "Mùa cao điểm " + format(seasonStart) + "–" + format(seasonEnd) + " +"
                + Math.round(surchargeRate * 100) + "%";
    }

    /** Ngày đã cho có nằm trong mùa cao điểm không. */
    public boolean isPeak(LocalDate date) {
        MonthDay day = MonthDay.from(date);
        if (!seasonStart.isAfter(seasonEnd)) {
            return !day.isBefore(seasonStart) && !day.isAfter(seasonEnd);
        }
        // Mùa vắt qua năm mới: từ seasonStart tới 31/12 và từ 01/01 tới seasonEnd.
        return !day.isBefore(seasonStart) || !day.isAfter(seasonEnd);
    }

    @Override
    public long nightlyRate(Room room, LocalDate night) {
        if (isPeak(night)) {
            return PricingStrategy.withSurcharge(room.getBasePrice(), surchargeRate);
        }
        return room.getBasePrice();
    }

    private static String format(MonthDay day) {
        return String.format("%02d/%02d", day.getDayOfMonth(), day.getMonthValue());
    }
}
