package vn.edu.hust.hotel.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.repository.InvoiceRepository;
import vn.edu.hust.hotel.repository.PaymentRepository;

/**
 * UC11 – Thanh toán hóa đơn. Mỗi hóa đơn được trả đủ trong một lần.
 */
public class PaymentService {

    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final Clock clock;
    private final AccessControl access;

    public PaymentService(InvoiceRepository invoices, PaymentRepository payments, Clock clock,
            AccessControl access) {
        this.invoices = Objects.requireNonNull(invoices);
        this.payments = Objects.requireNonNull(payments);
        this.clock = Objects.requireNonNull(clock);
        this.access = Objects.requireNonNull(access);
    }

    /**
     * Thanh toán hóa đơn.
     *
     * @param amountReceived số tiền khách đưa; trả tiền mặt được đưa dư và nhận lại tiền thối,
     *                       thẻ hoặc chuyển khoản phải đúng bằng tổng hóa đơn
     */
    public Payment pay(String invoiceId, PaymentMethod method, long amountReceived) {
        access.require(Permission.HANDLE_BILLING);
        Invoice invoice = invoices.findById(invoiceId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn có mã " + invoiceId));
        if (invoice.isPaid() || payments.findByInvoiceId(invoiceId).isPresent()) {
            throw new ValidationException("Hóa đơn " + invoiceId + " đã được thanh toán trước đó");
        }
        if (method == null) {
            throw new ValidationException("Chưa chọn hình thức thanh toán");
        }
        long total = invoice.getTotal();
        if (amountReceived < total) {
            throw new ValidationException("Số tiền khách đưa " + amountReceived + " đ chưa đủ, hóa đơn cần "
                    + total + " đ");
        }
        if (method != PaymentMethod.CASH && amountReceived != total) {
            throw new ValidationException("Thanh toán bằng " + method.getDisplayName().toLowerCase()
                    + " phải đúng số tiền hóa đơn " + total + " đ");
        }

        Payment payment = new Payment(payments.nextId(), invoiceId, method, total, amountReceived,
                LocalDateTime.now(clock));
        // Ghi thanh toán trước: bản ghi thanh toán là căn cứ chính, nên dù ghi hóa đơn lỗi
        // thì hóa đơn vẫn không bị thu tiền lần hai.
        payments.save(payment);
        invoice.markPaid();
        invoices.save(invoice);
        return payment;
    }

    public Optional<Payment> findByInvoice(String invoiceId) {
        return payments.findByInvoiceId(invoiceId);
    }
}
