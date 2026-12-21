package vn.edu.hust.hotel.model;

/**
 * Trạng thái thanh toán của hóa đơn.
 */
public enum InvoiceStatus {
    UNPAID("Chưa thanh toán"),
    PAID("Đã thanh toán");

    private final String displayName;

    InvoiceStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
