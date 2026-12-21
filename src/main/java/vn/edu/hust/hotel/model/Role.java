package vn.edu.hust.hotel.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Vai trò của tài khoản. Quản lý có toàn bộ quyền của lễ tân, thêm quản lý phòng, bảng giá dịch vụ và doanh thu.
 */
public enum Role {
    RECEPTIONIST("Lễ tân", EnumSet.of(
            Permission.BOOK_ROOMS,
            Permission.HANDLE_STAYS,
            Permission.MANAGE_GUESTS,
            Permission.RECORD_SERVICES,
            Permission.HANDLE_BILLING)),
    MANAGER("Quản lý", EnumSet.allOf(Permission.class));

    private final String displayName;
    private final Set<Permission> permissions;

    Role(String displayName, Set<Permission> permissions) {
        this.displayName = displayName;
        this.permissions = Collections.unmodifiableSet(permissions);
    }

    public String getDisplayName() {
        return displayName;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }

    public boolean has(Permission permission) {
        return permissions.contains(permission);
    }
}
