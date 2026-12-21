package vn.edu.hust.hotel.service;

import vn.edu.hust.hotel.model.CheckoutEvent;

/**
 * Người nghe sự kiện trả phòng (mẫu Observer). Giao diện dùng chung giữa hai phân hệ:
 * phân hệ 1 gọi {@link #onCheckout(CheckoutEvent)} khi khách trả phòng, phân hệ 2 cài đặt để lập hóa đơn.
 */
public interface CheckoutListener {

    void onCheckout(CheckoutEvent event);
}
