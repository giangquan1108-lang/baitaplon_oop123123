package vn.edu.hust.hotel.service.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Room;

/**
 * Cách tính giá phòng theo từng đêm (mẫu Strategy). Đổi cách tính chỉ cần đổi chiến lược trong
 * {@link PricingContext}, không phải sửa {@link vn.edu.hust.hotel.model.Reservation} hay tầng service.
 */
public interface PricingStrategy {

    /** Tên hiển thị của chiến lược. */
    String getName();

    /**
     * Giá của một đêm (đồng).
     *
     * @param night ngày bắt đầu đêm đó (đêm 24/12 là từ ngày 24 sang ngày 25)
     */
    long nightlyRate(Room room, LocalDate night);

    /** Tổng tiền các đêm trong khoảng [from, to). */
    default long calculate(Room room, LocalDate from, LocalDate to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new ValidationException("Khoảng tính giá không hợp lệ: " + from + " → " + to);
        }
        long total = 0;
        for (LocalDate night = from; night.isBefore(to); night = night.plusDays(1)) {
            total = Math.addExact(total, nightlyRate(room, night));
        }
        return total;
    }

    /** Giá cơ bản cộng phụ thu theo tỉ lệ, làm tròn half-up về đồng. */
    static long withSurcharge(long basePrice, double surchargeRate) {
        return BigDecimal.valueOf(basePrice)
                .multiply(BigDecimal.ONE.add(BigDecimal.valueOf(surchargeRate)))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    /** Kiểm tra tỉ lệ phụ thu nằm trong khoảng 0 đến 5 (tối đa +500%). */
    static double requireRate(double surchargeRate) {
        if (Double.isNaN(surchargeRate) || surchargeRate < 0 || surchargeRate > 5) {
            throw new ValidationException("Tỉ lệ phụ thu phải nằm trong khoảng 0 đến 5, đang là " + surchargeRate);
        }
        return surchargeRate;
    }
}
