package vn.edu.hust.hotel.model;

/**
 * Nhóm dịch vụ khách có thể gọi trong thời gian lưu trú.
 */
public enum ServiceCategory {
    FOOD_BEVERAGE("Ăn uống"),
    LAUNDRY("Giặt là"),
    SPA("Spa"),
    TRANSPORT("Đưa đón"),
    OTHER("Khác");

    private final String displayName;

    ServiceCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
