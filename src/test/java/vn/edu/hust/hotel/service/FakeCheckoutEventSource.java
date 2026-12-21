package vn.edu.hust.hotel.service;

import java.util.ArrayList;
import java.util.List;

import vn.edu.hust.hotel.model.CheckoutEvent;

/** Cài đặt giả của nơi phát sự kiện trả phòng (phân hệ 1). */
class FakeCheckoutEventSource implements CheckoutEventSource {

    private final List<CheckoutListener> listeners = new ArrayList<>();

    @Override
    public void addCheckoutListener(CheckoutListener listener) {
        listeners.add(listener);
    }

    @Override
    public void removeCheckoutListener(CheckoutListener listener) {
        listeners.remove(listener);
    }

    int listenerCount() {
        return listeners.size();
    }

    /** Giả lập phân hệ 1 hoàn tất trả phòng và báo cho mọi người nghe. */
    void publish(CheckoutEvent event) {
        for (CheckoutListener listener : List.copyOf(listeners)) {
            listener.onCheckout(event);
        }
    }
}
