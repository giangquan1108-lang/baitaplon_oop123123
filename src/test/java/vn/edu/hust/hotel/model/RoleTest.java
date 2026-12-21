package vn.edu.hust.hotel.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;

import org.junit.jupiter.api.Test;

class RoleTest {

    @Test
    void managerHasEveryPermission() {
        assertEquals(EnumSet.allOf(Permission.class), Role.MANAGER.getPermissions());
    }

    @Test
    void receptionistLacksRoomCatalogAndRevenueManagement() {
        assertFalse(Role.RECEPTIONIST.has(Permission.MANAGE_ROOMS));
        assertFalse(Role.RECEPTIONIST.has(Permission.MANAGE_SERVICE_CATALOG));
        assertFalse(Role.RECEPTIONIST.has(Permission.VIEW_REVENUE));

        assertEquals(EnumSet.of(Permission.BOOK_ROOMS, Permission.HANDLE_STAYS, Permission.MANAGE_GUESTS,
                Permission.RECORD_SERVICES, Permission.HANDLE_BILLING), Role.RECEPTIONIST.getPermissions());
    }

    @Test
    void managerHasEverythingReceptionistHas() {
        assertTrue(Role.MANAGER.getPermissions().containsAll(Role.RECEPTIONIST.getPermissions()));
    }

    @Test
    void permissionsCannotBeModified() {
        assertThrows(UnsupportedOperationException.class,
                () -> Role.RECEPTIONIST.getPermissions().add(Permission.VIEW_REVENUE));
    }
}
