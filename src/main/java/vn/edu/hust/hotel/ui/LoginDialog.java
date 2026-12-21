package vn.edu.hust.hotel.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import vn.edu.hust.hotel.exception.HotelException;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.service.AuthService;

/**
 * Hộp thoại đăng nhập. Đóng hộp thoại hoặc bấm Thoát thì không có người dùng nào được trả về.
 */
public class LoginDialog extends JDialog {

    private final AuthService auth;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel errorLabel = new JLabel(" ");
    private User loggedIn;

    public LoginDialog(AuthService auth) {
        super((java.awt.Frame) null, "Đăng nhập – Quản lý khách sạn", true);
        this.auth = auth;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel title = new JLabel("Quản lý khách sạn");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        form.add(title, c);
        c.gridwidth = 1;
        c.gridy++;
        form.add(new JLabel("Tên đăng nhập"), c);
        c.gridx = 1;
        form.add(usernameField, c);
        c.gridx = 0;
        c.gridy++;
        form.add(new JLabel("Mật khẩu"), c);
        c.gridx = 1;
        form.add(passwordField, c);
        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 2;
        errorLabel.setForeground(new Color(0xB00020));
        form.add(errorLabel, c);

        JButton loginButton = new JButton("Đăng nhập");
        JButton exitButton = new JButton("Thoát");
        loginButton.addActionListener(e -> attemptLogin());
        exitButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(exitButton);
        buttons.add(loginButton);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        content.add(form, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(loginButton);

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void attemptLogin() {
        char[] password = passwordField.getPassword();
        try {
            loggedIn = auth.login(usernameField.getText(), new String(password));
            dispose();
        } catch (HotelException e) {
            errorLabel.setText(e.getMessage());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    /** Hiện hộp thoại và chờ tới khi người dùng đăng nhập được hoặc đóng hộp thoại. */
    public Optional<User> showDialog() {
        setVisible(true);
        return Optional.ofNullable(loggedIn);
    }
}
