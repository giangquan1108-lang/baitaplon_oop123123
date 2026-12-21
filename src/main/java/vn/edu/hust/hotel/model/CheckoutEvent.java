package vn.edu.hust.hotel.model;

import java.time.LocalDate;

import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Sự kiện trả phòng do phân hệ 1 phát ra khi một lượt lưu trú kết thúc.
 * Đây là dữ liệu dùng chung giữa hai phân hệ: phân hệ 2 chỉ đọc sự kiện này để lập hóa đơn.
 *
 * @param reservationId mã đặt phòng của lượt lưu trú
 * @param guestId       mã khách đứng tên
 * @param roomNumber    số phòng
 * @param checkInDate   ngày nhận phòng
 * @param checkOutDate  ngày trả phòng
 * @param roomCharge    tiền phòng đã tính xong (đồng), không âm
 */
public record CheckoutEvent(
        String reservationId,
        String guestId,
        String roomNumber,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        long roomCharge) {

    public CheckoutEvent {
        requireText(reservationId, "Mã đặt phòng");
        requireText(guestId, "Mã khách");
        requireText(roomNumber, "Số phòng");
        if (checkInDate == null || checkOutDate == null) {
            throw new ValidationException("Sự kiện trả phòng thiếu ngày nhận hoặc ngày trả phòng");
        }
        if (checkOutDate.isBefore(checkInDate)) {
            throw new ValidationException("Ngày trả phòng " + checkOutDate + " trước ngày nhận phòng " + checkInDate);
        }
        if (roomCharge < 0) {
            throw new ValidationException("Tiền phòng không được âm, đang là " + roomCharge);
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(name + " trong sự kiện trả phòng không được để trống");
        }
    }
}
