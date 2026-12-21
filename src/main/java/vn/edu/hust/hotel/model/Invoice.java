package vn.edu.hust.hotel.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Hóa đơn của một lượt lưu trú: tiền phòng, các dòng dịch vụ, giảm giá và thuế.
 * <p>
 * Hóa đơn chỉ được tạo qua {@link Builder} (mẫu Builder): các phần được thêm dần, đến {@link Builder#build()}
 * mới kiểm tra dữ liệu và tính tiền. Mọi số tiền tính bằng đồng:
 * <pre>
 * subtotal = tiền phòng + tổng thành tiền các dòng dịch vụ
 * tax      = làm tròn half-up((subtotal - discount) * taxRate)
 * total    = subtotal - discount + tax
 * </pre>
 */
public final class Invoice {

    private final String id;
    private final String reservationId;
    private final String guestId;
    private final String roomNumber;
    private final LocalDate checkInDate;
    private final LocalDate checkOutDate;
    private final long roomCharge;
    private final List<InvoiceLine> serviceLines;
    private final long discount;
    private final double taxRate;
    private final LocalDateTime createdAt;
    private final long serviceTotal;
    private final long tax;
    private final long total;
    private InvoiceStatus status;

    private Invoice(Builder b, long serviceTotal, long tax) {
        this.id = b.id;
        this.reservationId = b.reservationId;
        this.guestId = b.guestId;
        this.roomNumber = b.roomNumber;
        this.checkInDate = b.checkInDate;
        this.checkOutDate = b.checkOutDate;
        this.roomCharge = b.roomCharge;
        this.serviceLines = List.copyOf(b.serviceLines);
        this.discount = b.discount;
        this.taxRate = b.taxRate;
        this.createdAt = b.createdAt;
        this.status = b.status;
        this.serviceTotal = serviceTotal;
        this.tax = tax;
        this.total = roomCharge + serviceTotal - discount + tax;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Tạo builder mang sẵn toàn bộ dữ liệu của hóa đơn này, dùng để dựng lại khi đổi giảm giá. */
    public Builder toBuilder() {
        Builder b = new Builder()
                .id(id)
                .reservationId(reservationId)
                .guestId(guestId)
                .roomNumber(roomNumber)
                .stayPeriod(checkInDate, checkOutDate)
                .roomCharge(roomCharge)
                .discount(discount)
                .taxRate(taxRate)
                .createdAt(createdAt)
                .status(status);
        serviceLines.forEach(b::addServiceLine);
        return b;
    }

    /** Đánh dấu hóa đơn đã được thanh toán. */
    public void markPaid() {
        if (status == InvoiceStatus.PAID) {
            throw new ValidationException("Hóa đơn " + id + " đã được thanh toán trước đó");
        }
        status = InvoiceStatus.PAID;
    }

    public boolean isPaid() {
        return status == InvoiceStatus.PAID;
    }

    public String getId() {
        return id;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getGuestId() {
        return guestId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    public long getRoomCharge() {
        return roomCharge;
    }

    public List<InvoiceLine> getServiceLines() {
        return serviceLines;
    }

    public long getServiceTotal() {
        return serviceTotal;
    }

    public long getSubtotal() {
        return roomCharge + serviceTotal;
    }

    public long getDiscount() {
        return discount;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public long getTax() {
        return tax;
    }

    public long getTotal() {
        return total;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "Hóa đơn " + id + " (đặt phòng " + reservationId + ", tổng " + total + " đ, " + status.getDisplayName() + ")";
    }

    /**
     * Dựng hóa đơn từng phần. Gọi {@link #build()} để kiểm tra dữ liệu và tính tiền.
     */
    public static final class Builder {

        private String id;
        private String reservationId;
        private String guestId;
        private String roomNumber;
        private LocalDate checkInDate;
        private LocalDate checkOutDate;
        private Long roomCharge;
        private final List<InvoiceLine> serviceLines = new ArrayList<>();
        private long discount;
        private double taxRate;
        private LocalDateTime createdAt;
        private InvoiceStatus status = InvoiceStatus.UNPAID;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder reservationId(String reservationId) {
            this.reservationId = reservationId;
            return this;
        }

        public Builder guestId(String guestId) {
            this.guestId = guestId;
            return this;
        }

        public Builder roomNumber(String roomNumber) {
            this.roomNumber = roomNumber;
            return this;
        }

        public Builder stayPeriod(LocalDate checkInDate, LocalDate checkOutDate) {
            this.checkInDate = checkInDate;
            this.checkOutDate = checkOutDate;
            return this;
        }

        /** Lấy mã đặt phòng, khách, phòng, ngày lưu trú và tiền phòng từ sự kiện trả phòng. */
        public Builder fromCheckout(CheckoutEvent event) {
            return reservationId(event.reservationId())
                    .guestId(event.guestId())
                    .roomNumber(event.roomNumber())
                    .stayPeriod(event.checkInDate(), event.checkOutDate())
                    .roomCharge(event.roomCharge());
        }

        public Builder roomCharge(long roomCharge) {
            this.roomCharge = roomCharge;
            return this;
        }

        public Builder addServiceLine(InvoiceLine line) {
            if (line == null) {
                throw new ValidationException("Dòng dịch vụ không được để trống");
            }
            if (line.quantity() <= 0) {
                throw new ValidationException("Số lượng của dòng '" + line.description() + "' phải lớn hơn 0");
            }
            if (line.unitPrice() < 0) {
                throw new ValidationException("Đơn giá của dòng '" + line.description() + "' không được âm");
            }
            serviceLines.add(line);
            return this;
        }

        /** Thêm một dòng dịch vụ từ một lần khách gọi dịch vụ. */
        public Builder addServiceUsage(ServiceUsage usage) {
            return addServiceLine(new InvoiceLine(usage.serviceName(), usage.quantity(), usage.unitPrice()));
        }

        public Builder discount(long discount) {
            this.discount = discount;
            return this;
        }

        public Builder taxRate(double taxRate) {
            this.taxRate = taxRate;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder status(InvoiceStatus status) {
            this.status = status;
            return this;
        }

        public Invoice build() {
            requireText(id, "Mã hóa đơn");
            requireText(reservationId, "Mã đặt phòng");
            requireText(guestId, "Mã khách");
            requireText(roomNumber, "Số phòng");
            if (checkInDate == null || checkOutDate == null) {
                throw new ValidationException("Hóa đơn thiếu ngày nhận hoặc ngày trả phòng");
            }
            if (roomCharge == null) {
                throw new ValidationException("Hóa đơn thiếu tiền phòng");
            }
            if (roomCharge < 0) {
                throw new ValidationException("Tiền phòng không được âm, đang là " + roomCharge);
            }
            if (taxRate < 0 || taxRate > 1) {
                throw new ValidationException("Thuế suất phải nằm trong khoảng 0 đến 1, đang là " + taxRate);
            }
            if (createdAt == null) {
                throw new ValidationException("Hóa đơn thiếu thời điểm lập");
            }
            if (status == null) {
                throw new ValidationException("Hóa đơn thiếu trạng thái");
            }

            long serviceTotal = serviceLines.stream().mapToLong(InvoiceLine::amount).sum();
            long subtotal = roomCharge + serviceTotal;
            if (discount < 0) {
                throw new ValidationException("Giảm giá không được âm, đang là " + discount);
            }
            if (discount > subtotal) {
                throw new ValidationException("Giảm giá " + discount + " đ vượt quá tiền trước thuế " + subtotal + " đ");
            }
            long tax = BigDecimal.valueOf(subtotal - discount)
                    .multiply(BigDecimal.valueOf(taxRate))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();
            return new Invoice(this, serviceTotal, tax);
        }

        private static void requireText(String value, String name) {
            if (value == null || value.isBlank()) {
                throw new ValidationException(name + " không được để trống");
            }
        }
    }
}
