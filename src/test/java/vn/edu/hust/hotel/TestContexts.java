package vn.edu.hust.hotel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import vn.edu.hust.hotel.config.AppConfig;

/**
 * Dựng {@link AppContext} trên bản sao của thư mục data/ mẫu, để test không làm bẩn dữ liệu thật.
 */
public final class TestContexts {

    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private TestContexts() {
    }

    public static AppContext withSampleData(Path tempDir, LocalDateTime now) {
        try {
            Path dataDir = Files.createDirectories(tempDir.resolve("data"));
            try (DirectoryStream<Path> files = Files.newDirectoryStream(Path.of("data"), "*.csv")) {
                for (Path file : files) {
                    Files.copy(file, dataDir.resolve(file.getFileName()));
                }
            }
            Path configFile = tempDir.resolve("app.properties");
            Files.writeString(configFile, "data.dir=" + dataDir.toString().replace('\\', '/') + "\n"
                    + "checkin.hour=14\ncheckout.hour=12\ntax.rate=0.08\n", StandardCharsets.UTF_8);
            Clock clock = Clock.fixed(now.atZone(ZONE).toInstant(), ZONE);
            return new AppContext(AppConfig.load(configFile), clock);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
