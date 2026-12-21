package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Invoice;

/**
 * Lưu trữ hóa đơn cùng các dòng dịch vụ của hóa đơn.
 */
public interface InvoiceRepository {

    List<Invoice> findAll();

    Optional<Invoice> findById(String id);

    Optional<Invoice> findByReservationId(String reservationId);

    /** Thêm mới nếu chưa có mã này, ngược lại ghi đè bản cũ (kể cả các dòng dịch vụ). */
    void save(Invoice invoice);

    /** Mã chưa dùng cho hóa đơn tiếp theo, dạng INV0001. */
    String nextId();
}
