package vn.edu.hust.hotel.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import vn.edu.hust.hotel.model.StayInfo;

/** Cài đặt giả của phần tra cứu lượt lưu trú (phân hệ 1). */
class FakeStayLookup implements StayLookup {

    private final Map<String, StayInfo> active = new HashMap<>();

    void checkIn(String reservationId, String guestId, String roomNumber) {
        active.put(reservationId, new StayInfo(reservationId, guestId, roomNumber));
    }

    void checkOut(String reservationId) {
        active.remove(reservationId);
    }

    @Override
    public Optional<StayInfo> findActiveStay(String reservationId) {
        return Optional.ofNullable(active.get(reservationId));
    }
}
