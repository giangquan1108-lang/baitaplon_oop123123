package vn.edu.hust.hotel.config;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Đọc các giá trị cấu hình từ file properties.
 */
public class AppConfig {

    public static final Path DEFAULT_FILE = Path.of("config", "app.properties");

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load() {
        return load(DEFAULT_FILE);
    }

    public static AppConfig load(Path file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được file cấu hình: " + file.toAbsolutePath(), e);
        }
        return new AppConfig(properties);
    }

    public Path getDataDir() {
        return Path.of(getString("data.dir"));
    }

    public int getCheckInHour() {
        return getHour("checkin.hour");
    }

    public int getCheckOutHour() {
        return getHour("checkout.hour");
    }

    public double getTaxRate() {
        String key = "tax.rate";
        double rate = parseDouble(key);
        if (rate < 0 || rate > 1) {
            throw new IllegalStateException(key + " phải nằm trong khoảng 0 đến 1, đang là " + rate);
        }
        return rate;
    }

    private String getString(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Thiếu cấu hình: " + key);
        }
        return value.trim();
    }

    private int getHour(String key) {
        String value = getString(key);
        int hour;
        try {
            hour = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(key + " phải là số nguyên, đang là '" + value + "'", e);
        }
        if (hour < 0 || hour > 23) {
            throw new IllegalStateException(key + " phải nằm trong khoảng 0 đến 23, đang là " + hour);
        }
        return hour;
    }

    private double parseDouble(String key) {
        String value = getString(key);
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(key + " phải là số, đang là '" + value + "'", e);
        }
    }
}
