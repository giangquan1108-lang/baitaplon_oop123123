package vn.edu.hust.hotel.repository;

import java.util.List;

import vn.edu.hust.hotel.model.ServiceUsage;

/**
 * Lưu trữ các lần khách gọi dịch vụ.
 */
public interface ServiceUsageRepository {

    List<ServiceUsage> findAll();

    List<ServiceUsage> findByReservationId(String reservationId);

    /** Thêm mới nếu chưa có mã này, ngược lại ghi đè bản cũ. */
    void save(ServiceUsage usage);

    /** Mã chưa dùng cho lần sử dụng tiếp theo, dạng SU0001. */
    String nextId();
}
