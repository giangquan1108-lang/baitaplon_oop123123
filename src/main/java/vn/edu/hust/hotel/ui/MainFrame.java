package vn.edu.hust.hotel.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.model.User;

/**
 * Cửa sổ chính sau khi đăng nhập. Chỉ có các tab mà tài khoản hiện tại có quyền dùng.
 */
public class MainFrame extends JFrame {

    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(AppContext context, User user, Runnable onLogout) {
        super("Quản lý khách sạn");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel userLabel = new JLabel("Xin chào, " + user.getFullName() + " – " + user.getRole().getDisplayName());
        userLabel.setFont(userLabel.getFont().deriveFont(Font.BOLD));
        JButton logoutButton = new JButton("Đăng xuất");
        logoutButton.addActionListener(e -> {
            if (UiUtils.confirm(this, "Đăng xuất khỏi tài khoản " + user.getUsername() + "?")) {
                dispose();
                onLogout.run();
            }
        });
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        header.add(userLabel, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);

        for (Screen screen : ScreenRegistry.visibleTo(user)) {
            JComponent content = screen.factory().apply(context);
            tabs.addTab(screen.title(), content);
        }
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof Refreshable refreshable) {
                refreshable.refresh();
            }
        });

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        setSize(1100, 680);
        setLocationRelativeTo(null);
    }
}
