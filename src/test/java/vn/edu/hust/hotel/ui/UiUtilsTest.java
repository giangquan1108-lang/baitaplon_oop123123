package vn.edu.hust.hotel.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import vn.edu.hust.hotel.exception.ValidationException;

class UiUtilsTest {

    @Test
    void formatsMoneyWithDotGrouping() {
        assertEquals("1.500.000 đ", UiUtils.formatMoney(1_500_000));
        assertEquals("0 đ", UiUtils.formatMoney(0));
        assertEquals("999 đ", UiUtils.formatMoney(999));
        assertEquals("-200.000 đ", UiUtils.formatMoney(-200_000));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.500.000", "1500000", " 1 500 000 ", "1,500,000", "1.500.000 đ", "1500000đ"})
    void parsesMoneyInCommonForms(String text) {
        assertEquals(1_500_000, UiUtils.parseMoney(text, "Giá"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "-5", "1.5e6", "12a"})
    void rejectsInvalidMoney(String text) {
        assertThrows(ValidationException.class, () -> UiUtils.parseMoney(text, "Giá"));
    }

    @Test
    void rejectsNullMoney() {
        assertThrows(ValidationException.class, () -> UiUtils.parseMoney(null, "Giá"));
    }

    @Test
    void parsesPositiveIntegers() {
        assertEquals(3, UiUtils.parsePositiveInt(" 3 ", "Số lượng"));
        assertThrows(ValidationException.class, () -> UiUtils.parsePositiveInt("0", "Số lượng"));
        assertThrows(ValidationException.class, () -> UiUtils.parsePositiveInt("-1", "Số lượng"));
        assertThrows(ValidationException.class, () -> UiUtils.parsePositiveInt("hai", "Số lượng"));
        assertThrows(ValidationException.class, () -> UiUtils.parsePositiveInt("", "Số lượng"));
    }

    @Test
    void formatsAndParsesDates() {
        LocalDate date = LocalDate.of(2026, 12, 24);

        assertEquals("24/12/2026", UiUtils.formatDate(date));
        assertEquals(date, UiUtils.parseDate(" 24/12/2026 ", "Ngày"));
        assertEquals("", UiUtils.formatDate(null));
        assertEquals("24/12/2026 14:05", UiUtils.formatDateTime(LocalDateTime.of(2026, 12, 24, 14, 5)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"31/02/2026", "2026-12-24", "24/13/2026", "", "hôm nay"})
    void rejectsInvalidDates(String text) {
        assertThrows(ValidationException.class, () -> UiUtils.parseDate(text, "Ngày"));
    }
}
