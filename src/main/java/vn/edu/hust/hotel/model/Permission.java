package vn.edu.hust.hotel.model;

/**
 * Các nhóm chức năng cần phân quyền, mỗi nhóm ứng với một hoặc vài use case.
 */
public enum Permission {
    MANAGE_ROOMS("Quản lý danh sách phòng"),
    BOOK_ROOMS("Tìm phòng, đặt và hủy đặt phòng"),
    HANDLE_STAYS("Nhận phòng, trả phòng"),
    MANAGE_GUESTS("Quản lý hồ sơ khách"),
    RECORD_SERVICES("Ghi nhận dịch vụ"),
    MANAGE_SERVICE_CATALOG("Quản lý danh mục và giá dịch vụ"),
    HANDLE_BILLING("Hóa đơn và thanh toán"),
    VIEW_REVENUE("Thống kê doanh thu");

    private final String displayName;

    Permission(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
