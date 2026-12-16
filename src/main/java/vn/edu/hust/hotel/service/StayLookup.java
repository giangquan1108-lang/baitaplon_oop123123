package vn.edu.hust.hotel.service;

import java.util.Optional;

import vn.edu.hust.hotel.model.StayInfo;

/**
 * Tra cứu lượt lưu trú đang diễn ra. Phân hệ 1 cài đặt; phân hệ 2 dùng để kiểm tra
 * trước khi ghi nhận dịch vụ cho khách.
 */
public interface StayLookup {

    /**
     * Trả lượt lưu trú của mã đặt phòng đã cho nếu khách đã nhận phòng và chưa trả phòng,
     * ngược lại trả {@link Optional#empty()}.
     */
    Optional<StayInfo> findActiveStay(String reservationId);
}
