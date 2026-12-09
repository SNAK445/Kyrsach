package org.example;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * REST API приложения (веб-сервер Javalin). Принимает запросы и отвечает в формате JSON.
 */
public class RestServer {

    private static final Logger log = LogManager.getLogger(RestServer.class);

    private final NoteService notes;
    private final CalendarService calendar;
    private Javalin app;

    /**
     * Создаёт сервер (запускается методом start).
     *
     * @param notes    сервис заметок
     * @param calendar сервис календаря
     */
    public RestServer(NoteService notes, CalendarService calendar) {
        this.notes = notes;
        this.calendar = calendar;
    }

    /**
     * Запускает сервер и подключает адреса REST API.
     *
     * @param port порт сервера
     */
    public void start(int port) {
        app = Javalin.create();
        app.get("/api/notes", this::getDay);
        app.post("/api/notes", this::addNote);
        app.delete("/api/notes/{id}", this::deleteNote);
        app.delete("/api/notes", this::clearDay);
        app.exception(NoteException.class, this::showError);
        app.start(port);
        log.info("REST API запущен, порт {}", port);
    }

    /**
     * Останавливает сервер.
     */
    public void stop() {
        if (app != null) {
            app.stop();
            log.info("Сервер остановлен");
        }
    }

    /**
     * GET /api/notes?date=ГГГГ-ММ-ДД: статус дня и заметки с номерами.
     *
     * @param ctx запрос
     */
    private void getDay(Context ctx) {
        LocalDate date = parseDate(ctx.queryParam("date"));
        List<Note> list = notes.getNotes(date);
        List<Map<String, Object>> items = IntStream.range(0, list.size())
                .mapToObj(i -> Map.<String, Object>of(
                        "number", i + 1,
                        "id", list.get(i).id(),
                        "content", list.get(i).text()))
                .toList();
        ctx.json(Map.of("date", date.toString(), "dayInfo", calendar.getStatus(date), "notes", items));
    }

    /**
     * POST /api/notes: добавляет заметку.
     *
     * @param ctx запрос с JSON {"date": "...", "content": "..."}
     */
    private void addNote(Context ctx) {
        NoteRequest request = readBody(ctx);
        Note note = notes.addNote(parseDate(request.date), request.content);
        ctx.status(201).json(Map.of("id", note.id(), "date", note.date().toString(), "content", note.text()));
    }

    /**
     * DELETE /api/notes/{id}: удаляет одну заметку.
     *
     * @param ctx запрос
     */
    private void deleteNote(Context ctx) {
        notes.deleteNote(parseId(ctx.pathParam("id")));
        ctx.status(204);
    }

    /**
     * DELETE /api/notes?date=ГГГГ-ММ-ДД: очищает весь день.
     *
     * @param ctx запрос
     */
    private void clearDay(Context ctx) {
        notes.clearDay(parseDate(ctx.queryParam("date")));
        ctx.status(204);
    }

    /**
     * Отправляет клиенту сообщение об ошибке.
     *
     * @param e   ошибка приложения
     * @param ctx запрос
     */
    private void showError(NoteException e, Context ctx) {
        log.warn("Ошибка {}: {}", e.getCode(), e.getMessage());
        ctx.status(e.getCode()).json(Map.of("error", e.getMessage()));
    }

    /**
     * Читает JSON из тела запроса.
     *
     * @param ctx запрос
     * @return данные новой заметки
     */
    private NoteRequest readBody(Context ctx) {
        try {
            return ctx.bodyAsClass(NoteRequest.class);
        } catch (Exception e) {
            throw new NoteException(400, "Тело запроса должно быть JSON: {\"date\":\"ГГГГ-ММ-ДД\",\"content\":\"текст\"}");
        }
    }

    /**
     * Превращает текст в дату.
     *
     * @param text текст вида ГГГГ-ММ-ДД
     * @return дата
     */
    static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            throw new NoteException(400, "Не указана дата (формат ГГГГ-ММ-ДД)");
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new NoteException(400, "Неверная дата " + text + " (формат ГГГГ-ММ-ДД)");
        }
    }

    /**
     * Превращает текст в номер заметки.
     *
     * @param text текст с числом
     * @return номер заметки
     */
    static long parseId(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new NoteException(400, "Номер заметки должен быть числом");
        }
    }

    /**
     * Данные для добавления заметки (поля заполняет библиотека Jackson).
     */
    public static class NoteRequest {
        public String date;
        public String content;
    }
}
