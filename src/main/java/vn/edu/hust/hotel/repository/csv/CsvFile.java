package vn.edu.hust.hotel.repository.csv;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hust.hotel.exception.DataAccessException;

/**
 * Đọc và ghi file CSV (UTF-8, dòng đầu là tiêu đề) theo quy ước RFC 4180:
 * giá trị chứa dấu phẩy, dấu ngoặc kép hoặc xuống dòng được bọc trong ngoặc kép,
 * dấu ngoặc kép bên trong được nhân đôi.
 */
public final class CsvFile {

    private static final char SEPARATOR = ',';
    private static final char QUOTE = '"';

    private CsvFile() {
    }

    /**
     * Một dòng dữ liệu đọc từ file.
     *
     * @param lineNumber số thứ tự dòng trong file (dòng tiêu đề là 1)
     * @param values     các giá trị của dòng
     */
    public record Row(int lineNumber, List<String> values) {

        public String get(int index) {
            return values.get(index);
        }
    }

    /**
     * Đọc các dòng dữ liệu (bỏ dòng tiêu đề). File chưa tồn tại được coi như rỗng.
     * Dòng có số cột khác {@code columnCount} bị báo lỗi.
     */
    public static List<Row> read(Path file, int columnCount) {
        if (!Files.exists(file)) {
            return List.of();
        }
        String content;
        try {
            content = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Không đọc được file dữ liệu: " + file.toAbsolutePath(), e);
        }
        List<Row> rows = parse(content, file);
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Row> data = rows.subList(1, rows.size());
        for (Row row : data) {
            if (row.values().size() != columnCount) {
                throw new DataAccessException(file.getFileName() + " dòng " + row.lineNumber()
                        + ": cần " + columnCount + " cột, đang có " + row.values().size());
            }
        }
        return List.copyOf(data);
    }

    /**
     * Ghi toàn bộ file: dòng tiêu đề rồi tới các dòng dữ liệu.
     * Ghi ra file tạm trước rồi mới thay file cũ, để lỗi giữa chừng không làm hỏng dữ liệu đang có.
     */
    public static void write(Path file, List<String> header, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        appendLine(sb, header);
        for (List<String> row : rows) {
            appendLine(sb, row);
        }
        try {
            Path dir = file.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, file.getFileName().toString(), ".tmp");
            try {
                Files.writeString(temp, sb.toString(), StandardCharsets.UTF_8);
                moveReplacing(temp, file);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new DataAccessException("Không ghi được file dữ liệu: " + file.toAbsolutePath(), e);
        }
    }

    private static void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Chuyển một dòng giá trị thành một dòng CSV (không kèm ký tự xuống dòng). */
    static String formatLine(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(escape(values.get(i)));
        }
        return sb.toString();
    }

    private static void appendLine(StringBuilder sb, List<String> values) {
        sb.append(formatLine(values)).append('\n');
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuote = value.indexOf(SEPARATOR) >= 0
                || value.indexOf(QUOTE) >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0
                || (!value.isEmpty() && (Character.isWhitespace(value.charAt(0))
                        || Character.isWhitespace(value.charAt(value.length() - 1))));
        if (!needsQuote) {
            return value;
        }
        return QUOTE + value.replace("\"", "\"\"") + QUOTE;
    }

    /** Tách toàn bộ nội dung CSV thành các dòng, kể cả dòng tiêu đề. Dòng trống bị bỏ qua. */
    static List<Row> parse(String content, Path source) {
        if (!content.isEmpty() && content.charAt(0) == '﻿') {
            content = content.substring(1);
        }
        List<Row> rows = new ArrayList<>();
        List<String> current = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStarted = false;
        int line = 1;
        int rowStartLine = 1;

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == QUOTE) {
                    if (i + 1 < content.length() && content.charAt(i + 1) == QUOTE) {
                        field.append(QUOTE);
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    field.append(c);
                }
            } else if (c == QUOTE) {
                if (field.length() > 0) {
                    throw new DataAccessException(name(source) + " dòng " + line
                            + ": dấu ngoặc kép đặt giữa giá trị chưa được bọc ngoặc kép");
                }
                inQuotes = true;
                fieldStarted = true;
            } else if (c == SEPARATOR) {
                current.add(field.toString());
                field.setLength(0);
                fieldStarted = true;
            } else if (c == '\r' || c == '\n') {
                if (c == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') {
                    i++;
                }
                addRow(rows, current, field, fieldStarted, rowStartLine);
                current = new ArrayList<>();
                field.setLength(0);
                fieldStarted = false;
                line++;
                rowStartLine = line;
            } else {
                field.append(c);
                fieldStarted = true;
            }
        }
        if (inQuotes) {
            throw new DataAccessException(name(source) + " dòng " + rowStartLine + ": thiếu dấu ngoặc kép đóng");
        }
        addRow(rows, current, field, fieldStarted, rowStartLine);
        return rows;
    }

    private static void addRow(List<Row> rows, List<String> current, StringBuilder field,
            boolean fieldStarted, int lineNumber) {
        if (current.isEmpty() && !fieldStarted && field.length() == 0) {
            return;
        }
        current.add(field.toString());
        rows.add(new Row(lineNumber, List.copyOf(current)));
    }

    private static String name(Path source) {
        return source == null ? "CSV" : source.getFileName().toString();
    }
}
