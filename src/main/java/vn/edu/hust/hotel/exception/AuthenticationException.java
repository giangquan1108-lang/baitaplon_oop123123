package vn.edu.hust.hotel.exception;

/**
 * Đăng nhập không thành công.
 */
public class AuthenticationException extends HotelException {

    public AuthenticationException(String message) {
        super(message);
    }
}
