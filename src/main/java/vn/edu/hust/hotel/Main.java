package vn.edu.hust.hotel;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import vn.edu.hust.hotel.config.AppConfig;

public class Main {

    public static void main(String[] args) {
        AppConfig config;
        try {
            config = AppConfig.load();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Lỗi cấu hình", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> showMainWindow(config));
    }

    private static void showMainWindow(AppConfig config) {
        JFrame frame = new JFrame("Quản lý khách sạn");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);

        String dataPath = config.getDataDir().toAbsolutePath().toString();
        frame.add(new JLabel("Thư mục dữ liệu: " + dataPath, SwingConstants.CENTER), BorderLayout.CENTER);

        frame.setVisible(true);
    }
}
