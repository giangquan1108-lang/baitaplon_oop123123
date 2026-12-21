package vn.edu.hust.hotel.model;

import java.time.LocalDateTime;

/**
 * Một lần khách gọi dịch vụ trong lượt lưu trú.
 * Tên và đơn giá được chốt tại thời điểm ghi nhận, nên đổi giá danh mục về sau không ảnh hưởng.
 *
 * @param id            mã lần sử dụng
 * @param reservationId mã đặt phòng của lượt lưu trú
 * @param serviceCode   mã dịch vụ trong danh mục
 * @param serviceName   tên dịch vụ lúc ghi nhận
 * @param unitPrice     đơn giá lúc ghi nhận (đồng)
 * @param quantity      số lượng, lớn hơn 0
 * @param usedAt        thời điểm ghi nhận
 */
public record ServiceUsage(
        String id,
        String reservationId,
        String serviceCode,
        String serviceName,
        long unitPrice,
        int quantity,
        LocalDateTime usedAt) {

    /** Thành tiền của lần sử dụng (đồng). */
    public long amount() {
        return unitPrice * quantity;
    }
}
