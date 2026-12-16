package vn.edu.hust.hotel.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppConfigTest {

    @TempDir
    Path tempDir;

    private AppConfig loadFrom(String content) throws IOException {
        Path file = tempDir.resolve("app.properties");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return AppConfig.load(file);
    }

    @Test
    void readsAllValues() throws IOException {
        AppConfig config = loadFrom("""
                data.dir=data
                checkin.hour=14
                checkout.hour=12
                tax.rate=0.1
                """);

        assertEquals(Path.of("data"), config.getDataDir());
        assertEquals(14, config.getCheckInHour());
        assertEquals(12, config.getCheckOutHour());
        assertEquals(0.1, config.getTaxRate(), 1e-9);
    }

    @Test
    void missingFileThrows() {
        assertThrows(UncheckedIOException.class, () -> AppConfig.load(tempDir.resolve("khong-ton-tai.properties")));
    }

    @Test
    void missingKeyThrows() throws IOException {
        AppConfig config = loadFrom("checkin.hour=14\n");

        assertThrows(IllegalStateException.class, config::getDataDir);
    }

    @Test
    void hourOutOfRangeThrows() throws IOException {
        AppConfig config = loadFrom("checkin.hour=25\n");

        assertThrows(IllegalStateException.class, config::getCheckInHour);
    }

    @Test
    void nonNumericTaxRateThrows() throws IOException {
        AppConfig config = loadFrom("tax.rate=muoi phan tram\n");

        assertThrows(IllegalStateException.class, config::getTaxRate);
    }
}
