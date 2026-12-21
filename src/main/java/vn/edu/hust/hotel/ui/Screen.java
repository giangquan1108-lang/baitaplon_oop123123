package vn.edu.hust.hotel.ui;

import java.util.Objects;
import java.util.function.Function;

import javax.swing.JComponent;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.User;

/**
 * Mô tả một tab của cửa sổ chính: tiêu đề, quyền cần có và cách dựng nội dung.
 *
 * @param title      tiêu đề tab
 * @param permission quyền cần có, null nếu mọi tài khoản đều xem được
 * @param factory    hàm dựng nội dung tab
 */
public record Screen(String title, Permission permission, Function<AppContext, JComponent> factory) {

    public Screen {
        Objects.requireNonNull(title);
        Objects.requireNonNull(factory);
    }

    public boolean isVisibleTo(User user) {
        return permission == null || (user != null && user.has(permission));
    }
}
