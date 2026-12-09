package org.example;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты календаря. Сервис isdayoff.ru в тестах не используется.
 */
class CalendarServiceTest {

    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 11, 4);
    private static final LocalDate THURSDAY = LocalDate.of(2026, 11, 5);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 11, 7);

    @Test
    void holidayNameGivesHolidayStatus() {
        String status = CalendarService.makeStatus(WEDNESDAY, "День народного единства", true);
        assertEquals("Праздничный день: День народного единства", status);
    }

    @Test
    void dayOffOnWeekdayWithoutNameIsHoliday() {
        assertEquals("Праздничный (нерабочий) день", CalendarService.makeStatus(THURSDAY, null, true));
    }

    @Test
    void dayOffOnWeekendIsOrdinaryDayOff() {
        assertEquals("Выходной день (не праздничный)", CalendarService.makeStatus(SATURDAY, null, true));
    }

    @Test
    void workingDayStatus() {
        assertEquals("Обычный рабочий день", CalendarService.makeStatus(THURSDAY, null, false));
    }

    @Test
    void weekendCheck() {
        assertTrue(CalendarService.isWeekend(SATURDAY));
        assertFalse(CalendarService.isWeekend(WEDNESDAY));
    }

    @Test
    void parseHolidaysSkipsCommentsEmptyAndBrokenLines() {
        List<String> lines = List.of(
                "# комментарий",
                "",
                "2026-11-04;День народного единства",
                " 2026-01-01 ; Новый год ",
                "строка без разделителя",
                "2026-13-45;Неверная дата",
                "2026-05-01;");
        Map<LocalDate, String> result = CalendarService.parseHolidays(lines);
        assertEquals(2, result.size());
        assertEquals("Новый год", result.get(LocalDate.of(2026, 1, 1)));
    }

    @Test
    void holidaysFileIsLoaded() {
        Map<LocalDate, String> result = CalendarService.loadHolidays("/holidays.txt");
        assertEquals("День народного единства", result.get(WEDNESDAY));
        assertTrue(result.containsKey(LocalDate.of(2027, 2, 22)));
    }

    @Test
    void missingHolidaysFileGivesEmptyMap() {
        assertTrue(CalendarService.loadHolidays("/нет-такого-файла.txt").isEmpty());
    }
}
