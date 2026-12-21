package vn.edu.hust.hotel.model;

import java.time.LocalDateTime;

/**
 * Một lần thanh toán hóa đơn.
 *
 * @param id             mã thanh toán
 * @param invoiceId      mã hóa đơn được thanh toán
 * @param method         hình thức thanh toán
 * @param amountDue      số tiền phải trả (bằng tổng hóa đơn)
 * @param amountReceived số tiền khách đưa
 * @param paidAt         thời điểm thanh toán
 */
public record Payment(
        String id,
        String invoiceId,
        PaymentMethod method,
        long amountDue,
        long amountReceived,
        LocalDateTime paidAt) {

    /** Tiền thối lại cho khách (đồng). */
    public long change() {
        return amountReceived - amountDue;
    }
}
