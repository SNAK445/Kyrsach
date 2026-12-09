package org.example;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;

/**
 * Запуск приложения: REST-сервер и окно JavaFX.
 * С параметром --no-gui запускается только REST-сервер.
 * Главный класс не наследует Application, иначе jar-файл с JavaFX не запустится.
 */
public class Main {

    private static final Logger log = LogManager.getLogger(Main.class);

    private static final int PORT = 8080;
    private static final String DB_URL = "jdbc:h2:file:./data/notes";

    /**
     * Точка входа.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        NoteService notes;
        CalendarService calendar;
        RestServer server;
        try {
            calendar = new CalendarService();
            notes = new NoteService(new NoteStorage(DB_URL));
            server = new RestServer(notes, calendar);
            server.start(PORT);
        } catch (RuntimeException e) {
            log.error("Не удалось запустить приложение: {}", e.getMessage(), e);
            System.exit(1);
            return;
        }
        if (Arrays.asList(args).contains("--no-gui")) {
            log.info("Запуск без окна, остановка: Ctrl+C");
            return;
        }
        openWindow(notes, calendar, server, args);
    }

    /**
     * Открывает окно. Если окно открыть нельзя, сервер продолжает работать.
     *
     * @param notes    сервис заметок
     * @param calendar сервис календаря
     * @param server   REST-сервер (останавливается при закрытии окна)
     * @param args     аргументы командной строки
     */
    private static void openWindow(NoteService notes, CalendarService calendar, RestServer server, String[] args) {
        try {
            NotesWindow.open(notes, calendar, server::stop, args);
            System.exit(0);
        } catch (RuntimeException | LinkageError e) {
            log.error("Окно открыть не удалось, работает только REST-сервер", e);
        }
    }
}
