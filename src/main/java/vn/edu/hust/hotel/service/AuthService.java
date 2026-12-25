package vn.edu.hust.hotel.service;

import java.util.Objects;
import java.util.Optional;

import vn.edu.hust.hotel.exception.AccessDeniedException;
import vn.edu.hust.hotel.exception.AuthenticationException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.Role;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.repository.UserRepository;

/**
 * Đăng nhập, đăng xuất và kiểm tra quyền của người đang dùng chương trình.
 */
public class AuthService implements AccessControl {

    /** Một thông báo chung cho mọi lần đăng nhập sai, để không lộ tên đăng nhập nào đang tồn tại. */
    static final String LOGIN_FAILED = "Tên đăng nhập hoặc mật khẩu không đúng";
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserRepository users;
    private final PasswordHasher hasher;
    private User currentUser;

    public AuthService(UserRepository users, PasswordHasher hasher) {
        this.users = Objects.requireNonNull(users);
        this.hasher = Objects.requireNonNull(hasher);
    }

    /** Đăng nhập; thành công thì người này trở thành người dùng hiện tại. */
    public User login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AuthenticationException(LOGIN_FAILED);
        }
        Optional<User> found = users.findByUsername(User.normalizeUsername(username));
        if (found.isEmpty()) {
            // Vẫn băm một lần để thời gian trả lời giống trường hợp sai mật khẩu.
            hasher.hash(password, hasher.newSalt());
            throw new AuthenticationException(LOGIN_FAILED);
        }
        User user = found.get();
        if (!hasher.matches(password, user.getSalt(), user.getPasswordHash()) || !user.isActive()) {
            throw new AuthenticationException(LOGIN_FAILED);
        }
        currentUser = user;
        return user;
    }

    public void logout() {
        currentUser = null;
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    /** Người dùng hiện tại có quyền này hay không; chưa đăng nhập thì không có quyền nào. */
    public boolean hasPermission(Permission permission) {
        return currentUser != null && currentUser.has(permission);
    }

    /** Báo lỗi nếu chưa đăng nhập hoặc người dùng hiện tại không có quyền này. */
    @Override
    public void require(Permission permission) {
        if (currentUser == null) {
            throw new AccessDeniedException("Bạn cần đăng nhập để dùng chức năng này");
        }
        if (!currentUser.has(permission)) {
            throw new AccessDeniedException("Tài khoản " + currentUser.getUsername() + " không có quyền: "
                    + permission.getDisplayName());
        }
    }

    /** Tạo tài khoản mới với mật khẩu được băm kèm muối riêng. */
    public User createUser(String username, String fullName, Role role, String password) {
        String normalized = User.normalizeUsername(username);
        if (!normalized.matches("[a-z0-9._]{3,30}")) {
            throw new ValidationException("Tên đăng nhập chỉ gồm chữ không dấu, số, dấu chấm, gạch dưới, 3-30 ký tự");
        }
        if (users.findByUsername(normalized).isPresent()) {
            throw new ValidationException("Tên đăng nhập " + normalized + " đã tồn tại");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
        }
        String salt = hasher.newSalt();
        User user = new User(normalized, fullName, role, salt, hasher.hash(password, salt), true);
        users.save(user);
        return user;
    }
}
