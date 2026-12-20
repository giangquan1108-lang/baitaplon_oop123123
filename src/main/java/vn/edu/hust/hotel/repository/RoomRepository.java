package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Room;

/**
 * Lưu trữ danh sách phòng.
 */
public interface RoomRepository {

    List<Room> findAll();

    Optional<Room> findByNumber(String number);

    /** Thêm mới nếu chưa có số phòng này, ngược lại ghi đè bản cũ. */
    void save(Room room);
}
