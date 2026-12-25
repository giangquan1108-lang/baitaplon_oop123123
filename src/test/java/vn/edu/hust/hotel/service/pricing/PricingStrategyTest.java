package vn.edu.hust.hotel.service.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.MonthDay;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomFactory;
import vn.edu.hust.hotel.model.RoomType;

class PricingStrategyTest {

    private static final Room ROOM = RoomFactory.createRoom(RoomType.STANDARD, "101", 500_000, true);
    // 17/12/2026 là thứ Năm.
    private static final LocalDate THU = LocalDate.of(2026, 12, 17);

    @Test
    void flatRateChargesBasePriceEveryNight() {
        assertEquals(1_500_000, new FlatRatePricing().calculate(ROOM, THU, THU.plusDays(3)));
    }

    @Test
    void weekendSurchargeAppliesToFridayAndSaturdayNightsOnly() {
        WeekendSurchargePricing weekend = new WeekendSurchargePricing(0.2);

        assertEquals(500_000, weekend.nightlyRate(ROOM, THU));
        assertEquals(600_000, weekend.nightlyRate(ROOM, THU.plusDays(1)));
        assertEquals(600_000, weekend.nightlyRate(ROOM, THU.plusDays(2)));
        assertEquals(500_000, weekend.nightlyRate(ROOM, THU.plusDays(3)));
        // Thứ Năm → thứ Hai: 500 + 600 + 600 + 500
        assertEquals(2_200_000, weekend.calculate(ROOM, THU, THU.plusDays(4)));
    }

    @Test
    void peakSeasonWithinOneYear() {
        PeakSeasonPricing summer = new PeakSeasonPricing(MonthDay.of(6, 1), MonthDay.of(8, 31), 0.5);

        assertTrue(summer.isPeak(LocalDate.of(2027, 6, 1)));
        assertTrue(summer.isPeak(LocalDate.of(2027, 8, 31)));
        assertFalse(summer.isPeak(LocalDate.of(2027, 5, 31)));
        assertFalse(summer.isPeak(LocalDate.of(2027, 9, 1)));
        // Đêm 31/5 giá thường, đêm 1/6 và 2/6 cao điểm.
        assertEquals(500_000 + 750_000 + 750_000,
                summer.calculate(ROOM, LocalDate.of(2027, 5, 31), LocalDate.of(2027, 6, 3)));
    }

    @Test
    void peakSeasonCanWrapAroundNewYear() {
        PeakSeasonPricing tet = new PeakSeasonPricing(MonthDay.of(12, 20), MonthDay.of(1, 5), 0.3);

        assertTrue(tet.isPeak(LocalDate.of(2026, 12, 20)));
        assertTrue(tet.isPeak(LocalDate.of(2026, 12, 31)));
        assertTrue(tet.isPeak(LocalDate.of(2027, 1, 1)));
        assertTrue(tet.isPeak(LocalDate.of(2027, 1, 5)));
        assertFalse(tet.isPeak(LocalDate.of(2027, 1, 6)));
        assertFalse(tet.isPeak(LocalDate.of(2026, 12, 19)));
        // Đêm 19/12 thường, 20/12 và 21/12 cao điểm.
        assertEquals(500_000 + 650_000 + 650_000,
                tet.calculate(ROOM, LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 22)));
    }

    @Test
    void holidaySurchargeAppliesOnlyToNightsStartingOnAHoliday() {
        HolidayPricing holiday = new HolidayPricing(HolidayPricing.SOLAR_HOLIDAYS, 0.5);

        // Đêm 29/4 giá thường, 30/4 và 1/5 có phụ thu, 2/5 giá thường.
        assertEquals(500_000 + 750_000 + 750_000 + 500_000,
                holiday.calculate(ROOM, LocalDate.of(2027, 4, 29), LocalDate.of(2027, 5, 3)));
    }

    @Test
    void holidaysRepeatEveryYear() {
        HolidayPricing holiday = new HolidayPricing(HolidayPricing.SOLAR_HOLIDAYS, 0.5);

        assertTrue(holiday.isHoliday(LocalDate.of(2026, 9, 2)));
        assertTrue(holiday.isHoliday(LocalDate.of(2027, 1, 1)));
        assertFalse(holiday.isHoliday(LocalDate.of(2026, 12, 31)));
        // Đêm 31/12 giá thường, đêm 1/1 có phụ thu.
        assertEquals(500_000 + 750_000,
                holiday.calculate(ROOM, LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 2)));
    }

    @Test
    void surchargeIsRoundedHalfUpPerNight() {
        Room cheap = RoomFactory.createRoom(RoomType.STANDARD, "1", 5, true);
        Room odd = RoomFactory.createRoom(RoomType.STANDARD, "2", 333_333, true);
        WeekendSurchargePricing weekend = new WeekendSurchargePricing(0.1);

        // 5 * 1.1 = 5.5 -> 6
        assertEquals(6, weekend.nightlyRate(cheap, THU.plusDays(1)));
        // 333_333 * 1.1 = 366_666.3 -> 366_666
        assertEquals(366_666, weekend.nightlyRate(odd, THU.plusDays(1)));
    }

    @Test
    void rejectsInvalidRangeAndRate() {
        FlatRatePricing flat = new FlatRatePricing();

        assertThrows(ValidationException.class, () -> flat.calculate(ROOM, THU, THU));
        assertThrows(ValidationException.class, () -> flat.calculate(ROOM, THU, THU.minusDays(1)));
        assertThrows(ValidationException.class, () -> new WeekendSurchargePricing(-0.1));
        assertThrows(ValidationException.class, () -> new WeekendSurchargePricing(Double.NaN));
        assertThrows(ValidationException.class,
                () -> new PeakSeasonPricing(MonthDay.of(6, 1), MonthDay.of(8, 31), 6));
    }

    @Test
    void contextSwitchesStrategyWithoutChangingCallers() {
        PricingContext context = new PricingContext();
        LocalDate fri = THU.plusDays(1);

        assertEquals(500_000, context.calculate(ROOM, fri, fri.plusDays(1)));
        context.setStrategy(new WeekendSurchargePricing(0.2));
        assertEquals(600_000, context.calculate(ROOM, fri, fri.plusDays(1)));
        assertThrows(NullPointerException.class, () -> context.setStrategy(null));
    }
}
