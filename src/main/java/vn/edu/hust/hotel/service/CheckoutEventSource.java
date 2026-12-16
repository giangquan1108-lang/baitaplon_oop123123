package vn.edu.hust.hotel.service;

/**
 * Nơi phát sự kiện trả phòng (chủ thể trong mẫu Observer). Phân hệ 1 cài đặt;
 * phân hệ 2 chỉ đăng ký người nghe, không cần biết lớp cụ thể của phân hệ 1.
 */
public interface CheckoutEventSource {

    void addCheckoutListener(CheckoutListener listener);

    void removeCheckoutListener(CheckoutListener listener);
}
