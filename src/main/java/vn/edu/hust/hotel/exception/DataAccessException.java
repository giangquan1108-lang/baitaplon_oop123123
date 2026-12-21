package vn.edu.hust.hotel.exception;

/**
 * Lỗi khi đọc hoặc ghi file dữ liệu.
 */
public class DataAccessException extends HotelException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
