package vn.edu.hust.hotel;

import java.util.Optional;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import vn.edu.hust.hotel.config.AppConfig;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.ui.LoginDialog;
import vn.edu.hust.hotel.ui.MainFrame;

public class Main {

    public static void main(String[] args) {
        AppContext context;
        try {
            context = new AppContext(AppConfig.load());
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Lỗi cấu hình", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            useSystemLookAndFeel();
            showLogin(context);
        });
    }

    /** Hiện hộp đăng nhập; đăng nhập xong mở cửa sổ chính, đóng hộp đăng nhập thì thoát chương trình. */
    private static void showLogin(AppContext context) {
        Optional<User> user = new LoginDialog(context.getAuth()).showDialog();
        if (user.isEmpty()) {
            System.exit(0);
            return;
        }
        new MainFrame(context, user.get(), () -> {
            context.getAuth().logout();
            showLogin(context);
        }).setVisible(true);
    }

    private static void useSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // Giữ giao diện mặc định của Swing nếu không dùng được giao diện hệ điều hành.
        }
    }
}
