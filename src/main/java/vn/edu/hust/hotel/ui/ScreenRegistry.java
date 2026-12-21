package vn.edu.hust.hotel.ui;

import java.util.List;

import vn.edu.hust.hotel.model.User;

/**
 * Danh sách các tab của chương trình theo thứ tự hiển thị.
 */
public final class ScreenRegistry {

    private static final List<Screen> SCREENS = List.of(
            new Screen("Trang chủ", null, HomePanel::new));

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
