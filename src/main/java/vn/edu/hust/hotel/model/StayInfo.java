package vn.edu.hust.hotel.model;

/**
 * Thông tin tóm tắt của một lượt lưu trú đang diễn ra (đã nhận phòng, chưa trả phòng).
 * Phân hệ 1 cung cấp qua {@link vn.edu.hust.hotel.service.StayLookup}.
 */
public record StayInfo(String reservationId, String guestId, String roomNumber) {
}
