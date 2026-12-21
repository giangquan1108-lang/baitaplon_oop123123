package vn.edu.hust.hotel.model;

import java.util.Locale;
import java.util.Objects;

import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Tài khoản đăng nhập. Chỉ lưu muối và giá trị băm của mật khẩu, không lưu mật khẩu thô.
 */
public class User {

    private final String username;
    private final String fullName;
    private final Role role;
    private final String salt;
    private final String passwordHash;
    private final boolean active;

    public User(String username, String fullName, Role role, String salt, String passwordHash, boolean active) {
        this.username = normalizeUsername(username);
        this.fullName = requireText(fullName, "Họ tên");
        this.role = Objects.requireNonNull(role, "Vai trò không được để trống");
        this.salt = requireText(salt, "Muối mật khẩu");
        this.passwordHash = requireText(passwordHash, "Mật khẩu đã băm");
        this.active = active;
    }

    /** Tên đăng nhập không phân biệt hoa thường và khoảng trắng hai đầu. */
    public static String normalizeUsername(String username) {
        return requireText(username, "Tên đăng nhập").toLowerCase(Locale.ROOT);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " không được để trống");
        }
        return value.trim();
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public String getSalt() {
        return salt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return active;
    }

    public boolean has(Permission permission) {
        return role.has(permission);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof User other && username.equals(other.username);
    }

    @Override
    public int hashCode() {
        return username.hashCode();
    }

    /** Không in muối và mật khẩu đã băm. */
    @Override
    public String toString() {
        return username + " (" + role.getDisplayName() + ")";
    }
}
