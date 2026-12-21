package vn.edu.hust.hotel.model;

import java.util.Objects;

/**
 * Một dịch vụ trong danh mục, kèm giá hiện hành.
 * Dịch vụ không bị xóa mà chỉ ngừng cung cấp, để các lần sử dụng cũ vẫn tra được.
 */
public class ServiceItem {

    private final String code;
    private String name;
    private ServiceCategory category;
    private long unitPrice;
    private boolean active;

    public ServiceItem(String code, String name, ServiceCategory category, long unitPrice, boolean active) {
        this.code = Objects.requireNonNull(code, "code");
        this.name = name;
        this.category = category;
        this.unitPrice = unitPrice;
        this.active = active;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ServiceCategory getCategory() {
        return category;
    }

    public void setCategory(ServiceCategory category) {
        this.category = category;
    }

    /** Đơn giá hiện hành (đồng). */
    public long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServiceItem other)) {
            return false;
        }
        return code.equals(other.code)
                && Objects.equals(name, other.name)
                && category == other.category
                && unitPrice == other.unitPrice
                && active == other.active;
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, category, unitPrice, active);
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
