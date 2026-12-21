package vn.edu.hust.hotel.model;

import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Tạo đối tượng phòng đúng lớp con theo loại phòng (mẫu Factory Method).
 * Nơi gọi (đọc file, tầng service) chỉ cần biết {@link RoomType}, không cần biết
 * {@link StandardRoom}, {@link DeluxeRoom} hay {@link SuiteRoom}. Thêm loại phòng mới chỉ cần sửa ở đây.
 */
public final class RoomFactory {

    private RoomFactory() {
    }

    public static Room createRoom(RoomType type, String number, long basePrice, boolean active) {
        if (type == null) {
            throw new ValidationException("Chưa chọn loại phòng");
        }
        return switch (type) {
            case STANDARD -> new StandardRoom(number, basePrice, active);
            case DELUXE -> new DeluxeRoom(number, basePrice, active);
            case SUITE -> new SuiteRoom(number, basePrice, active);
        };
    }
}
