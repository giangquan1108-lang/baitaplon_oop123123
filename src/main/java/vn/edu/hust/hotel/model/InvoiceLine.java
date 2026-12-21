package vn.edu.hust.hotel.model;

/**
 * Một dòng dịch vụ trên hóa đơn.
 *
 * @param description tên dịch vụ
 * @param quantity    số lượng
 * @param unitPrice   đơn giá (đồng)
 */
public record InvoiceLine(String description, int quantity, long unitPrice) {

    /** Thành tiền của dòng (đồng). */
    public long amount() {
        return unitPrice * quantity;
    }
}
