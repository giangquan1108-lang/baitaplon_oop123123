package vn.edu.hust.hotel.repository.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.DataAccessException;
import vn.edu.hust.hotel.model.Role;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.service.AuthService;
import vn.edu.hust.hotel.service.PasswordHasher;

class CsvUserRepositoryTest {

    @TempDir
    Path dataDir;

    @Test
    void roundTripKeepsAllFields() {
        CsvUserRepository repo = new CsvUserRepository(dataDir);
        User user = new User("Quan.Ly", "Nguyễn Văn \"An\", quản lý", Role.MANAGER, "c2FsdA==", "aGFzaA==", false);
        repo.save(user);

        User read = new CsvUserRepository(dataDir).findByUsername("quan.ly").orElseThrow();
        assertEquals("quan.ly", read.getUsername());
        assertEquals("Nguyễn Văn \"An\", quản lý", read.getFullName());
        assertEquals(Role.MANAGER, read.getRole());
        assertEquals("c2FsdA==", read.getSalt());
        assertEquals("aGFzaA==", read.getPasswordHash());
        assertFalse(read.isActive());
    }

    @Test
    void saveReplacesExistingUser() {
        CsvUserRepository repo = new CsvUserRepository(dataDir);
        repo.save(new User("letan", "Cũ", Role.RECEPTIONIST, "cw==", "aA==", true));
        repo.save(new User("LETAN", "Mới", Role.MANAGER, "cw==", "aA==", true));

        List<User> all = repo.findAll();
        assertEquals(1, all.size());
        assertEquals("Mới", all.get(0).getFullName());
        assertEquals(Role.MANAGER, all.get(0).getRole());
    }

    @Test
    void badRoleIsReportedWithLineNumber() throws IOException {
        Files.writeString(dataDir.resolve(CsvUserRepository.FILE_NAME),
                "username,full_name,role,salt,password_hash,active\nadmin,A,MANAGER,cw==,aA==,true\nx,B,BOSS,cw==,aA==,true\n",
                StandardCharsets.UTF_8);

        DataAccessException e = assertThrows(DataAccessException.class,
                () -> new CsvUserRepository(dataDir).findAll());
        assertTrue(e.getMessage().contains("dòng 3"), e.getMessage());
    }

    @Test
    void sampleAccountsFromReadmeCanLogIn() {
        CsvUserRepository sample = new CsvUserRepository(Path.of("data"));
        AuthService auth = new AuthService(sample, new PasswordHasher());

        assertEquals(Role.MANAGER, auth.login("admin", "admin123").getRole());
        assertEquals(Role.RECEPTIONIST, auth.login("letan", "letan123").getRole());
        assertEquals(2, sample.findAll().size());
    }

    @Test
    void sampleFileHasNoPlainPasswords() throws IOException {
        String content = Files.readString(Path.of("data", CsvUserRepository.FILE_NAME), StandardCharsets.UTF_8);

        assertFalse(content.contains("admin123"));
        assertFalse(content.contains("letan123"));
    }
}
