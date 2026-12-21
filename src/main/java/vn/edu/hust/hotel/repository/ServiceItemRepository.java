package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.ServiceItem;

/**
 * Lưu trữ danh mục dịch vụ.
 */
public interface ServiceItemRepository {

    List<ServiceItem> findAll();

    Optional<ServiceItem> findByCode(String code);

    /** Thêm mới nếu chưa có mã này, ngược lại ghi đè bản cũ. */
    void save(ServiceItem item);
}
