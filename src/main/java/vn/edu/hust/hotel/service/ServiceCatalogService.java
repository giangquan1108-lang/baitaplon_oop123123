package vn.edu.hust.hotel.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.repository.ServiceItemRepository;

/**
 * UC09 – Quản lý danh mục và giá dịch vụ. Dịch vụ không bị xóa mà chỉ ngừng cung cấp,
 * để các lần sử dụng và hóa đơn cũ vẫn tra được.
 */
public class ServiceCatalogService {

    private static final Pattern CODE = Pattern.compile("[A-Z0-9_-]{1,20}");

    private final ServiceItemRepository items;
    private final AccessControl access;

    public ServiceCatalogService(ServiceItemRepository items, AccessControl access) {
        this.items = Objects.requireNonNull(items);
        this.access = Objects.requireNonNull(access);
    }

    public ServiceItem addService(String code, String name, ServiceCategory category, long unitPrice) {
        access.require(Permission.MANAGE_SERVICE_CATALOG);
        String normalizedCode = normalizeCode(code);
        if (items.findByCode(normalizedCode).isPresent()) {
            throw new ValidationException("Mã dịch vụ " + normalizedCode + " đã tồn tại");
        }
        ServiceItem item = new ServiceItem(normalizedCode, null, null, 0, true);
        applyFields(item, name, category, unitPrice);
        items.save(item);
        return item;
    }

    /** Sửa tên, nhóm và giá. Giá mới chỉ áp dụng cho các lần gọi dịch vụ từ nay về sau. */
    public ServiceItem updateService(String code, String name, ServiceCategory category, long unitPrice) {
        access.require(Permission.MANAGE_SERVICE_CATALOG);
        ServiceItem item = getService(code);
        applyFields(item, name, category, unitPrice);
        items.save(item);
        return item;
    }

    /** Ngừng cung cấp dịch vụ: không ghi nhận thêm được nữa nhưng vẫn giữ trong dữ liệu. */
    public ServiceItem discontinue(String code) {
        return setActive(code, false);
    }

    /** Cung cấp lại một dịch vụ đã ngừng. */
    public ServiceItem reactivate(String code) {
        return setActive(code, true);
    }

    public ServiceItem getService(String code) {
        String normalizedCode = normalizeCode(code);
        return items.findByCode(normalizedCode)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy dịch vụ có mã " + normalizedCode));
    }

    public List<ServiceItem> listAll() {
        return items.findAll();
    }

    /** Các dịch vụ đang cung cấp, dùng khi lễ tân chọn dịch vụ cho khách. */
    public List<ServiceItem> listActive() {
        return items.findAll().stream().filter(ServiceItem::isActive).toList();
    }

    private ServiceItem setActive(String code, boolean active) {
        access.require(Permission.MANAGE_SERVICE_CATALOG);
        ServiceItem item = getService(code);
        item.setActive(active);
        items.save(item);
        return item;
    }

    private static void applyFields(ServiceItem item, String name, ServiceCategory category, long unitPrice) {
        String cleanedName = TextUtils.required(name, "Tên dịch vụ");
        if (category == null) {
            throw new ValidationException("Chưa chọn nhóm dịch vụ");
        }
        if (unitPrice <= 0) {
            throw new ValidationException("Giá dịch vụ phải lớn hơn 0, đang là " + unitPrice);
        }
        item.setName(cleanedName);
        item.setCategory(category);
        item.setUnitPrice(unitPrice);
    }

    static String normalizeCode(String code) {
        String normalized = TextUtils.required(code, "Mã dịch vụ").toUpperCase(Locale.ROOT);
        if (!CODE.matcher(normalized).matches()) {
            throw new ValidationException(
                    "Mã dịch vụ chỉ gồm chữ không dấu, số, '_' hoặc '-', tối đa 20 ký tự, đang là '" + normalized + "'");
        }
        return normalized;
    }
}
