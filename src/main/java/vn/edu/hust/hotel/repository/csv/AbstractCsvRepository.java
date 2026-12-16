package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import vn.edu.hust.hotel.exception.DataAccessException;
import vn.edu.hust.hotel.exception.HotelException;

/**
 * Phần chung của các repository lưu mỗi đối tượng thành một dòng trong một file CSV.
 * Lớp con chỉ cần mô tả cách chuyển đối tượng thành dòng và ngược lại.
 *
 * @param <T> kiểu đối tượng được lưu
 */
public abstract class AbstractCsvRepository<T> {

    private final Path file;
    private final List<String> header;

    protected AbstractCsvRepository(Path file, List<String> header) {
        this.file = file;
        this.header = List.copyOf(header);
    }

    /** Chuyển đối tượng thành các giá trị của một dòng, đúng thứ tự cột trong tiêu đề. */
    protected abstract List<String> toRow(T entity);

    /** Dựng lại đối tượng từ một dòng đã đọc. */
    protected abstract T fromRow(CsvFile.Row row);

    /** Khóa dùng để nhận ra một đối tượng đã có trong file. */
    protected abstract String keyOf(T entity);

    public Path getFile() {
        return file;
    }

    public List<T> findAll() {
        List<T> result = new ArrayList<>();
        for (CsvFile.Row row : CsvFile.read(file, header.size())) {
            result.add(convertRow(file, row, this::fromRow));
        }
        return result;
    }

    /** Chạy hàm chuyển đổi một dòng, đổi mọi lỗi định dạng thành {@link DataAccessException} có tên file và số dòng. */
    static <R> R convertRow(Path file, CsvFile.Row row, Function<CsvFile.Row, R> converter) {
        try {
            return converter.apply(row);
        } catch (DataAccessException e) {
            throw e;
        } catch (DateTimeParseException | HotelException | IllegalArgumentException e) {
            throw new DataAccessException(file.getFileName() + " dòng " + row.lineNumber()
                    + ": dữ liệu không hợp lệ (" + e.getMessage() + ")", e);
        }
    }

    protected Optional<T> findByKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        return findAll().stream().filter(e -> keyOf(e).equals(key)).findFirst();
    }

    public void save(T entity) {
        List<T> all = findAll();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (keyOf(all.get(i)).equals(keyOf(entity))) {
                all.set(i, entity);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            all.add(entity);
        }
        writeAll(all);
    }

    protected void writeAll(List<T> entities) {
        List<List<String>> rows = new ArrayList<>();
        for (T entity : entities) {
            rows.add(toRow(entity));
        }
        CsvFile.write(file, header, rows);
    }

    /** Mã tiếp theo có dạng tiền tố + 4 chữ số, lớn hơn mọi mã đang có cùng tiền tố. */
    protected String nextId(String prefix) {
        return nextId(prefix, findAll().stream().map(this::keyOf).toList());
    }

    static String nextId(String prefix, List<String> existingIds) {
        int max = 0;
        for (String id : existingIds) {
            if (id.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException e) {
                    // Mã không theo mẫu tự sinh thì bỏ qua khi tính mã tiếp theo.
                }
            }
        }
        return String.format("%s%04d", prefix, max + 1);
    }

    // Các hàm chuyển đổi dùng chung cho lớp con.

    protected static long parseLong(String value) {
        return Long.parseLong(value.trim());
    }

    protected static int parseInt(String value) {
        return Integer.parseInt(value.trim());
    }

    protected static double parseDouble(String value) {
        return Double.parseDouble(value.trim());
    }

    protected static boolean parseBoolean(String value) {
        String v = value.trim().toLowerCase();
        if (v.equals("true")) {
            return true;
        }
        if (v.equals("false")) {
            return false;
        }
        throw new IllegalArgumentException("'" + value + "' không phải true/false");
    }

    protected static LocalDate parseDate(String value) {
        return LocalDate.parse(value.trim());
    }

    protected static LocalDateTime parseDateTime(String value) {
        return LocalDateTime.parse(value.trim());
    }
}
