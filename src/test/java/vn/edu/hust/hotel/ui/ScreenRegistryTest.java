package vn.edu.hust.hotel.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import javax.swing.JComponent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.TestContexts;
import vn.edu.hust.hotel.model.Role;
import vn.edu.hust.hotel.model.User;

class ScreenRegistryTest {

    @TempDir
    Path tempDir;

    private static User user(Role role) {
        return new User("u", "Người dùng", role, "cw==", "aA==", true);
    }

    @Test
    void screensWithoutPermissionAreVisibleToEveryone() {
        for (Screen screen : ScreenRegistry.all()) {
            if (screen.permission() == null) {
                assertTrue(screen.isVisibleTo(user(Role.RECEPTIONIST)), screen.title());
                assertTrue(screen.isVisibleTo(user(Role.MANAGER)), screen.title());
            }
        }
        assertEquals("Trang chủ", ScreenRegistry.all().get(0).title());
    }

    @Test
    void eachRoleSeesExactlyTheScreensItHasPermissionFor() {
        for (Role role : Role.values()) {
            List<Screen> visible = ScreenRegistry.visibleTo(user(role));
            for (Screen screen : ScreenRegistry.all()) {
                boolean allowed = screen.permission() == null || role.has(screen.permission());
                assertEquals(allowed, visible.contains(screen), role + " / " + screen.title());
            }
        }
    }

    @Test
    void receptionistSeesTheFrontDeskScreensOnly() {
        List<String> titles = ScreenRegistry.visibleTo(user(Role.RECEPTIONIST)).stream().map(Screen::title).toList();

        assertEquals(List.of("Trang chủ", "Đặt phòng", "Danh sách đặt phòng", "Nhận / Trả phòng", "Khách hàng",
                "Dịch vụ phòng", "Hóa đơn"), titles);
    }

    @Test
    void managerSeesEveryScreen() {
        assertEquals(ScreenRegistry.all(), ScreenRegistry.visibleTo(user(Role.MANAGER)));
    }

    @Test
    void nobodyLoggedInSeesOnlyPublicScreens() {
        assertFalse(ScreenRegistry.visibleTo(null).stream().anyMatch(s -> s.permission() != null));
    }

    @Test
    void everyScreenCanBeBuiltOnSampleData() {
        AppContext context = TestContexts.withSampleData(tempDir, LocalDateTime.of(2026, 12, 14, 9, 0));

        for (Screen screen : ScreenRegistry.all()) {
            JComponent component = screen.factory().apply(context);
            if (component instanceof Refreshable refreshable) {
                refreshable.refresh();
            }
        }
    }
}
