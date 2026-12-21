package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Guest;

/**
 * Lưu trữ hồ sơ khách.
 */
public interface GuestRepository {

    List<Guest> findAll();

    Optional<Guest> findById(String id);

    /** Thêm mới nếu chưa có mã này, ngược lại ghi đè bản cũ. */
    void save(Guest guest);

    /** Mã chưa dùng cho khách tiếp theo, dạng G0001. */
    String nextId();
}
