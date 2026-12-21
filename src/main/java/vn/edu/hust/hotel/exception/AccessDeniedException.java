package vn.edu.hust.hotel.exception;

/**
 * Người dùng chưa đăng nhập hoặc không có quyền thực hiện chức năng.
 */
public class AccessDeniedException extends HotelException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
