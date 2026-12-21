package vn.edu.hust.hotel.service.pricing;

import java.time.LocalDate;
import java.util.Objects;

import vn.edu.hust.hotel.model.Room;

/**
 * Giữ chiến lược tính giá đang áp dụng (vai "context" của mẫu Strategy). Các service dùng chung một context,
 * nên khi quản lý đổi chiến lược thì báo giá lúc đặt phòng và tiền phòng lúc trả phòng cùng đổi theo.
 */
public class PricingContext {

    private PricingStrategy strategy;

    public PricingContext() {
        this(new FlatRatePricing());
    }

    public PricingContext(PricingStrategy strategy) {
        setStrategy(strategy);
    }

    public PricingStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(PricingStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    /** Tiền các đêm trong khoảng [from, to) theo chiến lược hiện hành. */
    public long calculate(Room room, LocalDate from, LocalDate to) {
        return strategy.calculate(room, from, to);
    }
}
