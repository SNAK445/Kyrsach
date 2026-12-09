package org.example;

import com.groupstp.isdayoff.IsDayOff;
import com.groupstp.isdayoff.enums.DayType;
import com.groupstp.isdayoff.enums.LocalesType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Определяет, какой день: праздничный, выходной или рабочий.
 * Выходной или нет, узнаёт у сервиса isdayoff.ru через библиотеку IsDayOff,
 * а названия праздников берёт из файла holidays.txt.
 */
public class CalendarService {

    private static final Logger log = LogManager.getLogger(CalendarService.class);

    private final Map<LocalDate, String> holidays = loadHolidays("/holidays.txt");
    private final IsDayOff library = IsDayOff.Builder()
            .setLocale(LocalesType.RUSSIA)
            .setCache(false)
            .build();
    // ConcurrentHashMap, потому что к сервису обращаются из разных потоков
    private final Map<LocalDate, Boolean> cache = new ConcurrentHashMap<>();

    /**
     * Возвращает статус дня для вывода пользователю.
     *
     * @param date нужный день
     * @return например "Праздничный день: День России"
     */
    public String getStatus(LocalDate date) {
        return makeStatus(date, holidays.get(date), isDayOff(date));
    }

    /**
     * Составляет текст статуса дня.
     *
     * @param date        день
     * @param holidayName название праздника из файла (или null)
     * @param dayOff      нерабочий ли день по данным isdayoff.ru
     * @return текст статуса
     */
    static String makeStatus(LocalDate date, String holidayName, boolean dayOff) {
        if (holidayName != null) {
            return "Праздничный день: " + holidayName;
        }
        if (dayOff && !isWeekend(date)) {
            return "Праздничный (нерабочий) день";
        }
        if (dayOff) {
            return "Выходной день (не праздничный)";
        }
        return "Обычный рабочий день";
    }

    /**
     * Проверяет, нерабочий ли день. Ответ сервиса запоминается; если сервис
     * не ответил, выходными считаются суббота и воскресенье.
     *
     * @param date день
     * @return true, если день нерабочий
     */
    boolean isDayOff(LocalDate date) {
        Boolean saved = cache.get(date);
        if (saved != null) {
            return saved;
        }
        Boolean fromService = askService(date);
        if (fromService == null) {
            return isWeekend(date);
        }
        cache.put(date, fromService);
        return fromService;
    }

    /**
     * Спрашивает тип дня у библиотеки IsDayOff.
     *
     * @param date день
     * @return true или false по ответу сервиса, null если ответа нет
     */
    private Boolean askService(LocalDate date) {
        try {
            Date oldDate = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
            DayType type = library.dayType(oldDate);
            log.info("IsDayOff: {} -> {}", date, type);
            if (type == null || type.isWorkingDay() == null) {
                return null;
            }
            return !type.isWorkingDay();
        } catch (RuntimeException e) {
            log.warn("Сервис isdayoff.ru недоступен для даты {}: {}", date, e.getMessage());
            return null;
        }
    }

    /**
     * Проверяет, суббота или воскресенье.
     *
     * @param date день
     * @return true для субботы и воскресенья
     */
    static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    /**
     * Читает файл с праздниками из ресурсов. Если файла нет, возвращает пустой список.
     *
     * @param path путь к файлу, например /holidays.txt
     * @return праздники: дата и название
     */
    static Map<LocalDate, String> loadHolidays(String path) {
        try (InputStream in = CalendarService.class.getResourceAsStream(path)) {
            if (in == null) {
                log.warn("Файл {} не найден, названия праздников выводиться не будут", path);
                return new HashMap<>();
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            Map<LocalDate, String> result = parseHolidays(reader.lines().toList());
            log.info("Загружено праздников из файла: {}", result.size());
            return result;
        } catch (IOException e) {
            log.error("Ошибка чтения файла праздников", e);
            return new HashMap<>();
        }
    }

    /**
     * Разбирает строки вида "2026-11-04;День народного единства".
     * Пустые строки и строки с # в начале пропускаются.
     *
     * @param lines строки файла
     * @return праздники: дата и название
     */
    static Map<LocalDate, String> parseHolidays(List<String> lines) {
        Map<LocalDate, String> result = new HashMap<>();
        lines.stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .forEach(line -> addHoliday(result, line));
        return result;
    }

    /**
     * Добавляет в словарь один праздник из строки файла.
     *
     * @param map  словарь праздников
     * @param line строка вида "дата;название"
     */
    private static void addHoliday(Map<LocalDate, String> map, String line) {
        String[] parts = line.split(";", 2);
        if (parts.length < 2 || parts[1].isBlank()) {
            log.warn("Пропущена строка справочника: {}", line);
            return;
        }
        try {
            map.put(LocalDate.parse(parts[0].trim()), parts[1].trim());
        } catch (DateTimeParseException e) {
            log.warn("Пропущена строка с неверной датой: {}", line);
        }
    }
}
