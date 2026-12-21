package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.User;

/**
 * Lưu trữ tài khoản đăng nhập.
 */
public interface UserRepository {

    List<User> findAll();

    /** Tìm theo tên đăng nhập đã chuẩn hóa (chữ thường, bỏ khoảng trắng hai đầu). */
    Optional<User> findByUsername(String username);

    /** Thêm mới nếu chưa có tên đăng nhập này, ngược lại ghi đè bản cũ. */
    void save(User user);
}
