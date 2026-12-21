package vn.edu.hust.hotel.repository;

import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Payment;

/**
 * Lưu trữ các lần thanh toán hóa đơn.
 */
public interface PaymentRepository {

    List<Payment> findAll();

    Optional<Payment> findByInvoiceId(String invoiceId);

    /** Thêm mới nếu chưa có mã này, ngược lại ghi đè bản cũ. */
    void save(Payment payment);

    /** Mã chưa dùng cho lần thanh toán tiếp theo, dạng PAY0001. */
    String nextId();
}
