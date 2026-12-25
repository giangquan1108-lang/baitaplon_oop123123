package vn.edu.hust.hotel.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.model.ServiceUsage;
import vn.edu.hust.hotel.repository.ServiceItemRepository;
import vn.edu.hust.hotel.repository.ServiceUsageRepository;

/**
 * UC08 – Ghi nhận dịch vụ khách gọi trong thời gian lưu trú.
 */
public class ServiceUsageService {

    private final ServiceUsageRepository usages;
    private final ServiceItemRepository items;
    private final StayLookup stays;
    private final Clock clock;
    private final AccessControl access;

    public ServiceUsageService(ServiceUsageRepository usages, ServiceItemRepository items, StayLookup stays,
            Clock clock, AccessControl access) {
        this.usages = Objects.requireNonNull(usages);
        this.items = Objects.requireNonNull(items);
        this.stays = Objects.requireNonNull(stays);
        this.clock = Objects.requireNonNull(clock);
        this.access = Objects.requireNonNull(access);
    }

    /**
     * Ghi một lần gọi dịch vụ cho lượt lưu trú đang diễn ra. Tên và đơn giá được chốt tại thời điểm ghi,
     * nên đổi giá trong danh mục sau này không làm đổi số tiền đã ghi.
     */
    public ServiceUsage recordUsage(String reservationId, String serviceCode, int quantity) {
        access.require(Permission.RECORD_SERVICES);
        String resId = TextUtils.required(reservationId, "Mã đặt phòng");
        if (stays.findActiveStay(resId).isEmpty()) {
            throw new ValidationException("Đặt phòng " + resId + " không có lượt lưu trú đang diễn ra"
                    + " (chưa nhận phòng hoặc đã trả phòng)");
        }
        String code = ServiceCatalogService.normalizeCode(serviceCode);
        ServiceItem item = items.findByCode(code)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy dịch vụ có mã " + code));
        if (!item.isActive()) {
            throw new ValidationException("Dịch vụ " + item.getName() + " đã ngừng cung cấp");
        }
        if (quantity <= 0) {
            throw new ValidationException("Số lượng phải lớn hơn 0, đang là " + quantity);
        }
        ServiceUsage usage = new ServiceUsage(usages.nextId(), resId, item.getCode(), item.getName(),
                item.getUnitPrice(), quantity, LocalDateTime.now(clock));
        usages.save(usage);
        return usage;
    }

    /** Các dịch vụ đã ghi cho một đặt phòng, theo thứ tự ghi nhận. */
    public List<ServiceUsage> listByReservation(String reservationId) {
        return usages.findByReservationId(reservationId);
    }

    /** Tổng tiền dịch vụ đã ghi cho một đặt phòng (đồng). */
    public long totalForReservation(String reservationId) {
        return listByReservation(reservationId).stream().mapToLong(ServiceUsage::amount).sum();
    }
}
