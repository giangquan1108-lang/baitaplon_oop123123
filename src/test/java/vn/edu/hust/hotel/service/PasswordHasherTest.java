package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void matchesOnlyTheOriginalPassword() {
        String salt = hasher.newSalt();
        String hash = hasher.hash("bíMật123", salt);

        assertTrue(hasher.matches("bíMật123", salt, hash));
        assertFalse(hasher.matches("biMat123", salt, hash));
        assertFalse(hasher.matches("bíMật1234", salt, hash));
        assertFalse(hasher.matches("", salt, hash));
    }

    @Test
    void samePasswordWithDifferentSaltsGivesDifferentHashes() {
        String salt1 = hasher.newSalt();
        String salt2 = hasher.newSalt();

        assertNotEquals(salt1, salt2);
        assertNotEquals(hasher.hash("admin123", salt1), hasher.hash("admin123", salt2));
    }

    @Test
    void hashIsDeterministicForTheSameSalt() {
        String salt = hasher.newSalt();

        assertEquals(hasher.hash("letan123", salt), hasher.hash("letan123", salt));
    }

    @Test
    void hashDoesNotContainThePassword() {
        String salt = hasher.newSalt();

        assertFalse(hasher.hash("admin123", salt).contains("admin123"));
    }
}
