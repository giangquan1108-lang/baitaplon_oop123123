package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.AccessDeniedException;
import vn.edu.hust.hotel.exception.AuthenticationException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Permission;
import vn.edu.hust.hotel.model.Role;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.repository.csv.CsvUserRepository;

class AuthServiceTest {

    @TempDir
    Path dataDir;

    private CsvUserRepository repo;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        repo = new CsvUserRepository(dataDir);
        auth = new AuthService(repo, new PasswordHasher());
        auth.createUser("admin", "Quản lý", Role.MANAGER, "admin123");
        auth.createUser("letan", "Lễ tân", Role.RECEPTIONIST, "letan123");
    }

    @Test
    void logsInWithCorrectPasswordAndBecomesCurrentUser() {
        User user = auth.login("letan", "letan123");

        assertEquals("letan", user.getUsername());
        assertEquals(Role.RECEPTIONIST, user.getRole());
        assertEquals(user, auth.getCurrentUser().orElseThrow());
    }

    @Test
    void usernameIgnoresCaseAndSurroundingSpaces() {
        assertEquals("admin", auth.login("  ADMIN ", "admin123").getUsername());
    }

    @Test
    void passwordIsCaseSensitive() {
        assertThrows(AuthenticationException.class, () -> auth.login("admin", "ADMIN123"));
    }

    @Test
    void wrongPasswordUnknownUserAndBlankInputGiveTheSameMessage() {
        String wrongPassword = assertThrows(AuthenticationException.class,
                () -> auth.login("admin", "sai")).getMessage();
        String unknownUser = assertThrows(AuthenticationException.class,
                () -> auth.login("khongco", "admin123")).getMessage();
        String blankUser = assertThrows(AuthenticationException.class, () -> auth.login(" ", "x")).getMessage();
        String blankPassword = assertThrows(AuthenticationException.class, () -> auth.login("admin", "")).getMessage();
        String nulls = assertThrows(AuthenticationException.class, () -> auth.login(null, null)).getMessage();

        assertEquals(AuthService.LOGIN_FAILED, wrongPassword);
        assertEquals(wrongPassword, unknownUser);
        assertEquals(wrongPassword, blankUser);
        assertEquals(wrongPassword, blankPassword);
        assertEquals(wrongPassword, nulls);
        assertTrue(auth.getCurrentUser().isEmpty());
    }

    @Test
    void failedLoginKeepsThePreviousUser() {
        auth.login("letan", "letan123");

        assertThrows(AuthenticationException.class, () -> auth.login("admin", "sai"));
        assertEquals("letan", auth.getCurrentUser().orElseThrow().getUsername());
    }

    @Test
    void inactiveAccountCannotLogIn() {
        User admin = repo.findByUsername("admin").orElseThrow();
        repo.save(new User("admin", admin.getFullName(), admin.getRole(), admin.getSalt(),
                admin.getPasswordHash(), false));

        String message = assertThrows(AuthenticationException.class,
                () -> auth.login("admin", "admin123")).getMessage();
        assertEquals(AuthService.LOGIN_FAILED, message);
    }

    @Test
    void receptionistPermissions() {
        auth.login("letan", "letan123");

        assertTrue(auth.hasPermission(Permission.BOOK_ROOMS));
        assertTrue(auth.hasPermission(Permission.HANDLE_BILLING));
        assertFalse(auth.hasPermission(Permission.MANAGE_ROOMS));
        assertFalse(auth.hasPermission(Permission.MANAGE_SERVICE_CATALOG));
        assertFalse(auth.hasPermission(Permission.VIEW_REVENUE));
        auth.require(Permission.HANDLE_STAYS);
        assertThrows(AccessDeniedException.class, () -> auth.require(Permission.VIEW_REVENUE));
    }

    @Test
    void managerHasAllPermissions() {
        auth.login("admin", "admin123");

        for (Permission p : Permission.values()) {
            assertTrue(auth.hasPermission(p), p.name());
            auth.require(p);
        }
    }

    @Test
    void noPermissionBeforeLoginAndAfterLogout() {
        assertFalse(auth.hasPermission(Permission.BOOK_ROOMS));
        assertThrows(AccessDeniedException.class, () -> auth.require(Permission.BOOK_ROOMS));

        auth.login("admin", "admin123");
        auth.logout();

        assertTrue(auth.getCurrentUser().isEmpty());
        assertFalse(auth.hasPermission(Permission.BOOK_ROOMS));
        assertThrows(AccessDeniedException.class, () -> auth.require(Permission.BOOK_ROOMS));
    }

    @Test
    void createUserValidatesInput() {
        assertThrows(ValidationException.class, () -> auth.createUser("ADMIN", "Trùng", Role.MANAGER, "123456"));
        assertThrows(ValidationException.class, () -> auth.createUser("ab", "Ngắn", Role.MANAGER, "123456"));
        assertThrows(ValidationException.class, () -> auth.createUser("lê tân", "Dấu", Role.MANAGER, "123456"));
        assertThrows(ValidationException.class, () -> auth.createUser("moi", "Mật khẩu ngắn", Role.MANAGER, "12345"));
        assertThrows(ValidationException.class, () -> auth.createUser("moi", " ", Role.MANAGER, "123456"));
    }

    @Test
    void fileStoresHashNotPlainPassword() throws IOException {
        String content = Files.readString(dataDir.resolve(CsvUserRepository.FILE_NAME), StandardCharsets.UTF_8);

        assertFalse(content.contains("admin123"));
        assertFalse(content.contains("letan123"));
    }
}
