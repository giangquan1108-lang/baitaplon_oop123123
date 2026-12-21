package vn.edu.hust.hotel.service;

import java.text.Normalizer;
import java.util.Locale;

import vn.edu.hust.hotel.exception.ValidationException;

/**
 * Các hàm xử lý chuỗi dùng chung cho tầng service.
 */
final class TextUtils {

    private TextUtils() {
    }

    /** Bỏ khoảng trắng đầu cuối và gộp nhiều khoảng trắng liền nhau; null thành chuỗi rỗng. */
    static String clean(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    /** Như {@link #clean(String)} nhưng báo lỗi nếu kết quả rỗng. */
    static String required(String value, String name) {
        String cleaned = clean(value);
        if (cleaned.isEmpty()) {
            throw new ValidationException(name + " không được để trống");
        }
        return cleaned;
    }

    /** Chữ thường, bỏ dấu tiếng Việt, để so khớp khi tìm kiếm ("Nguyễn" khớp "nguyen"). */
    static String searchKey(String value) {
        String noMarks = Normalizer.normalize(clean(value), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noMarks.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }
}
