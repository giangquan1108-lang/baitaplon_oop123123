package vn.edu.hust.hotel.ui;

import java.util.List;

import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.ui.customer.GuestPanel;
import vn.edu.hust.hotel.ui.customer.InvoicePanel;
import vn.edu.hust.hotel.ui.customer.RevenuePanel;
import vn.edu.hust.hotel.ui.customer.ServiceCatalogPanel;
import vn.edu.hust.hotel.ui.customer.ServiceUsagePanel;
import vn.edu.hust.hotel.ui.room.BookingPanel;
import vn.edu.hust.hotel.ui.room.ReservationListPanel;
import vn.edu.hust.hotel.ui.room.RoomPanel;
import vn.edu.hust.hotel.ui.room.StayPanel;

/**
 * Danh sách các tab của chương trình theo thứ tự hiển thị.
 */
public final class ScreenRegistry {

    private static final List<Screen> SCREENS = List.of(
            new Screen("Trang chủ", null, HomePanel::new),
            new Screen("Đặt phòng", Permission.BOOK_ROOMS, BookingPanel::new),
            new Screen("Danh sách đặt phòng", Permission.BOOK_ROOMS, ReservationListPanel::new),
            new Screen("Nhận / Trả phòng", Permission.HANDLE_STAYS, StayPanel::new),
            new Screen("Khách hàng", Permission.MANAGE_GUESTS, GuestPanel::new),
            new Screen("Dịch vụ phòng", Permission.RECORD_SERVICES, ServiceUsagePanel::new),
            new Screen("Hóa đơn", Permission.HANDLE_BILLING, InvoicePanel::new),
            new Screen("Phòng", Permission.MANAGE_ROOMS, RoomPanel::new),
            new Screen("Danh mục dịch vụ", Permission.MANAGE_SERVICE_CATALOG, ServiceCatalogPanel::new),
            new Screen("Doanh thu", Permission.VIEW_REVENUE, RevenuePanel::new));

    private ScreenRegistry() {
    }

    public static List<Screen> all() {
        return SCREENS;
    }

    /** Các tab tài khoản này được xem. */
    public static List<Screen> visibleTo(User user) {
        return SCREENS.stream().filter(s -> s.isVisibleTo(user)).toList();
    }
}
