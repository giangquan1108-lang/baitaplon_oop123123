package vn.edu.hust.hotel.service;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import vn.edu.hust.hotel.exception.DataAccessException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.RevenueReport;
import vn.edu.hust.hotel.repository.InvoiceRepository;
import vn.edu.hust.hotel.repository.PaymentRepository;

/**
 * UC12 – Thống kê doanh thu theo khoảng thời gian. Doanh thu tính theo ngày thanh toán,
 * chỉ gồm các hóa đơn đã thanh toán.
 */
public class RevenueService {

    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final AccessControl access;

    public RevenueService(InvoiceRepository invoices, PaymentRepository payments, AccessControl access) {
        this.invoices = Objects.requireNonNull(invoices);
        this.payments = Objects.requireNonNull(payments);
        this.access = Objects.requireNonNull(access);
    }

    /** Thống kê các hóa đơn thanh toán từ ngày {@code from} đến ngày {@code to}, tính cả hai ngày. */
    public RevenueReport report(LocalDate from, LocalDate to) {
        access.require(Permission.VIEW_REVENUE);
        if (from == null || to == null) {
            throw new ValidationException("Chưa chọn ngày bắt đầu hoặc ngày kết thúc");
        }
        if (from.isAfter(to)) {
            throw new ValidationException("Ngày bắt đầu " + from + " sau ngày kết thúc " + to);
        }
        Map<String, Invoice> byId = invoices.findAll().stream()
                .collect(Collectors.toMap(Invoice::getId, Function.identity()));

        int count = 0;
        long room = 0;
        long service = 0;
        long discount = 0;
        long tax = 0;
        long total = 0;
        for (Payment payment : payments.findAll()) {
            LocalDate paidDate = payment.paidAt().toLocalDate();
            if (paidDate.isBefore(from) || paidDate.isAfter(to)) {
                continue;
            }
            Invoice invoice = byId.get(payment.invoiceId());
            if (invoice == null) {
                throw new DataAccessException("Thanh toán " + payment.id() + " thuộc hóa đơn không tồn tại: "
                        + payment.invoiceId());
            }
            count++;
            room += invoice.getRoomCharge();
            service += invoice.getServiceTotal();
            discount += invoice.getDiscount();
            tax += invoice.getTax();
            total += invoice.getTotal();
        }
        return new RevenueReport(from, to, count, room, service, discount, tax, total);
    }
}
