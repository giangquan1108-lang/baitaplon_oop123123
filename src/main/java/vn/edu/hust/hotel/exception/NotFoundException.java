package vn.edu.hust.hotel.exception;

/**
 * Không tìm thấy đối tượng theo mã đã cho.
 */
public class NotFoundException extends HotelException {

    public NotFoundException(String message) {
        super(message);
    }
}
