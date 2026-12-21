package vn.edu.hust.hotel.exception;

/**
 * Dữ liệu nhập vào hoặc thao tác không thỏa quy tắc nghiệp vụ.
 */
public class ValidationException extends HotelException {

    public ValidationException(String message) {
        super(message);
    }
}
