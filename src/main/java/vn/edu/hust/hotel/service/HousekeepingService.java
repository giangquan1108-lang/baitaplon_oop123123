package vn.edu.hust.hotel.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Permission;

/**
 * Danh sách phòng chờ dọn sau khi khách trả phòng.
 * <p>
 * Đây là người nghe thứ hai của sự kiện trả phòng (mẫu Observer), độc lập với {@link InvoiceService}.
 * Danh sách chỉ để nhắc việc, giữ trong bộ nhớ và mất khi tắt chương trình.
 */
public class HousekeepingService implements CheckoutListener {

    private final Set<String> pending = new LinkedHashSet<>();
    private final AccessControl access;

    public HousekeepingService(AccessControl access) {
        this.access = Objects.requireNonNull(access);
    }

    /** Đăng ký nhận sự kiện trả phòng. */
    public void registerWith(CheckoutEventSource source) {
        source.addCheckoutListener(this);
    }

    /** Mỗi phòng chỉ có một dòng, dù sự kiện được báo lại nhiều lần. */
    @Override
    public void onCheckout(CheckoutEvent event) {
        pending.add(event.roomNumber());
    }

    /** Số các phòng chờ dọn, phòng trả trước đứng trước. */
    public List<String> listPending() {
        return List.copyOf(pending);
    }

    /** Đánh dấu đã dọn xong. */
    public void markCleaned(String roomNumber) {
        access.require(Permission.HANDLE_STAYS);
        if (!pending.remove(roomNumber)) {
            throw new ValidationException("Phòng " + roomNumber + " không có trong danh sách chờ dọn");
        }
    }
}
