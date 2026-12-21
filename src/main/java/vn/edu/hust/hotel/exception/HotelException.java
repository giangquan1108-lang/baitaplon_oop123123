package vn.edu.hust.hotel.exception;

/**
 * Lớp gốc của mọi ngoại lệ nghiệp vụ trong chương trình.
 */
public class HotelException extends RuntimeException {

    public HotelException(String message) {
        super(message);
    }

    public HotelException(String message, Throwable cause) {
        super(message, cause);
    }
}
