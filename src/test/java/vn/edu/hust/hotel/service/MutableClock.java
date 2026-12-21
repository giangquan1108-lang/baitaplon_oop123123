package vn.edu.hust.hotel.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Đồng hồ cho test, chỉnh được thời điểm hiện tại. */
class MutableClock extends Clock {

    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private Instant instant;

    MutableClock(LocalDateTime now) {
        set(now);
    }

    void set(LocalDateTime now) {
        this.instant = now.atZone(ZONE).toInstant();
    }

    @Override
    public ZoneId getZone() {
        return ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
