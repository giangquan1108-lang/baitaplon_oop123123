package vn.edu.hust.hotel.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.ServiceUsage;
import vn.edu.hust.hotel.repository.InvoiceRepository;
import vn.edu.hust.hotel.repository.ServiceUsageRepository;

/**
 * UC10 – Lập hóa đơn khi trả phòng.
 * <p>
 * Lớp này là người nghe trong mẫu Observer: đăng ký với nguồn phát sự kiện trả phòng của phân hệ 1
 * qua {@link #registerWith(CheckoutEventSource)}, mỗi khi khách trả phòng sẽ tự lập hóa đơn bằng
 * {@link Invoice.Builder}. Phân hệ 2 chỉ biết các interface dùng chung, không biết lớp cụ thể của phân hệ 1.
 */
public class InvoiceService implements CheckoutListener {

    private final InvoiceRepository invoices;
    private final ServiceUsageRepository usages;
    private final double taxRate;
    private final Clock clock;
    private final AccessControl access;

    /**
     * @param taxRate thuế suất áp cho hóa đơn mới, từ 0 đến 1 (lấy từ {@code tax.rate} trong file cấu hình)
     */
    public InvoiceService(InvoiceRepository invoices, ServiceUsageRepository usages, double taxRate, Clock clock,
            AccessControl access) {
        if (taxRate < 0 || taxRate > 1) {
            throw new ValidationException("Thuế suất phải nằm trong khoảng 0 đến 1, đang là " + taxRate);
        }
        this.invoices = Objects.requireNonNull(invoices);
        this.usages = Objects.requireNonNull(usages);
        this.taxRate = taxRate;
        this.clock = Objects.requireNonNull(clock);
        this.access = Objects.requireNonNull(access);
    }

    /** Đăng ký nhận sự kiện trả phòng. */
    public void registerWith(CheckoutEventSource source) {
        source.addCheckoutListener(this);
    }

    @Override
    public void onCheckout(CheckoutEvent event) {
        createInvoice(event);
    }

    /**
     * Lập hóa đơn cho lượt lưu trú vừa trả phòng: tiền phòng lấy từ sự kiện, các dòng dịch vụ lấy từ
     * những lần khách gọi dịch vụ đã ghi. Mỗi đặt phòng chỉ có một hóa đơn; nếu đã có thì trả về hóa đơn cũ.
     * Hàm này không hỏi quyền vì là bước tự động của việc trả phòng, mà quyền trả phòng đã được kiểm tra.
     */
    public Invoice createInvoice(CheckoutEvent event) {
        Objects.requireNonNull(event, "event");
        Optional<Invoice> existing = invoices.findByReservationId(event.reservationId());
        if (existing.isPresent()) {
            return existing.get();
        }
        Invoice.Builder builder = Invoice.builder()
                .id(invoices.nextId())
                .fromCheckout(event)
                .taxRate(taxRate)
                .createdAt(LocalDateTime.now(clock));
        for (ServiceUsage usage : usages.findByReservationId(event.reservationId())) {
            builder.addServiceUsage(usage);
        }
        Invoice invoice = builder.build();
        invoices.save(invoice);
        return invoice;
    }

    /** Áp mức giảm giá (đồng) cho hóa đơn chưa thanh toán; thuế và tổng tiền được tính lại. */
    public Invoice applyDiscount(String invoiceId, long discount) {
        access.require(Permission.HANDLE_BILLING);
        Invoice invoice = getInvoice(invoiceId);
        if (invoice.isPaid()) {
            throw new ValidationException("Hóa đơn " + invoiceId + " đã thanh toán, không thể giảm giá");
        }
        Invoice updated = invoice.toBuilder().discount(discount).build();
        invoices.save(updated);
        return updated;
    }

    public Invoice getInvoice(String invoiceId) {
        return invoices.findById(invoiceId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn có mã " + invoiceId));
    }

    public Optional<Invoice> findByReservation(String reservationId) {
        return invoices.findByReservationId(reservationId);
    }

    public List<Invoice> listAll() {
        return invoices.findAll();
    }

    public List<Invoice> listUnpaid() {
        return invoices.findAll().stream().filter(i -> !i.isPaid()).toList();
    }
}
