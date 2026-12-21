package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Reservation;

/**
 * Lưu trữ các lượt đặt phòng.
 */
public interface ReservationRepository {

    List<Reservation> findAll();

    Optional<Reservation> findById(String id);

    List<Reservation> findByRoomNumber(String roomNumber);

    /** Thêm mới nếu chưa có mã này, ngược lại ghi đè bản cũ. */
    void save(Reservation reservation);

    /** Mã chưa dùng cho đặt phòng tiếp theo, dạng R0001. */
    String nextId();
}
