package vn.edu.hust.hotel.ui;

import java.awt.Component;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import javax.swing.JOptionPane;

import vn.edu.hust.hotel.exception.HotelException;
import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Các hàm dùng chung của tầng giao diện: định dạng và đọc tiền, ngày; hiện thông báo lỗi.
 */
public final class UiUtils {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    /** Cách hiện thông báo cho người dùng; test thay bằng bản ghi lại để không bật hộp thoại thật. */
    public interface Dialogs {
        void error(Component parent, String message);

        void info(Component parent, String message);

        boolean confirm(Component parent, String message);
    }

    private static final Dialogs SWING_DIALOGS = new Dialogs() {
        @Override
        public void error(Component parent, String message) {
            JOptionPane.showMessageDialog(parent, message, "Không thực hiện được", JOptionPane.ERROR_MESSAGE);
        }

        @Override
        public void info(Component parent, String message) {
            JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        }

        @Override
        public boolean confirm(Component parent, String message) {
            return JOptionPane.showConfirmDialog(parent, message, "Xác nhận", JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
        }
    };

    private static Dialogs dialogs = SWING_DIALOGS;

    private UiUtils() {
    }

    /** Đổi cách hiện thông báo; truyền null để dùng lại hộp thoại Swing. */
    static void setDialogs(Dialogs replacement) {
        dialogs = replacement == null ? SWING_DIALOGS : replacement;
    }

    /** Số tiền dạng "1.500.000 đ". */
    public static String formatMoney(long amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setMinusSign('-');
        return new DecimalFormat("#,##0", symbols).format(amount) + " đ";
    }

    /** Đọc số tiền không âm, chấp nhận dấu chấm, dấu phẩy, khoảng trắng phân cách và chữ "đ" ở cuối. */
    public static long parseMoney(String text, String field) {
        String cleaned = text == null ? "" : text.trim().replaceAll("(?i)\\s*(đ|vnd)$", "").replaceAll("[\\s.,]", "");
        if (cleaned.isEmpty()) {
            throw new ValidationException(field + " không được để trống");
        }
        if (!cleaned.matches("\\d{1,15}")) {
            throw new ValidationException(field + " phải là số tiền không âm, đang là '" + text.trim() + "'");
        }
        return Long.parseLong(cleaned);
    }

    /** Đọc số nguyên dương. */
    public static int parsePositiveInt(String text, String field) {
        String cleaned = text == null ? "" : text.trim();
        if (!cleaned.matches("\\d{1,9}") || Integer.parseInt(cleaned) < 1) {
            throw new ValidationException(field + " phải là số nguyên lớn hơn 0, đang là '" + cleaned + "'");
        }
        return Integer.parseInt(cleaned);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME.format(dateTime);
    }

    /** Đọc ngày dạng dd/MM/yyyy. */
    public static LocalDate parseDate(String text, String field) {
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.isEmpty()) {
            throw new ValidationException(field + " không được để trống");
        }
        try {
            return LocalDate.parse(cleaned, DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(field + " phải có dạng ngày/tháng/năm (ví dụ 24/12/2026), đang là '"
                    + cleaned + "'");
        }
    }

    /**
     * Chạy một thao tác của người dùng. Lỗi nghiệp vụ được báo bằng hộp thoại thay vì làm hỏng chương trình.
     *
     * @return true nếu thao tác chạy xong không lỗi
     */
    public static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (HotelException e) {
            showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            showError(parent, "Lỗi không mong muốn: " + e);
        }
        return false;
    }

    public static void showError(Component parent, String message) {
        dialogs.error(parent, message);
    }

    public static void showInfo(Component parent, String message) {
        dialogs.info(parent, message);
    }

    public static boolean confirm(Component parent, String message) {
        return dialogs.confirm(parent, message);
    }
}
