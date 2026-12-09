package org.example;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.List;

/**
 * Правила работы с заметками: проверка данных и вызов базы данных.
 */
public class NoteService {

    /** Самый длинный разрешённый текст заметки. */
    static final int MAX_LENGTH = 2000;

    private static final Logger log = LogManager.getLogger(NoteService.class);

    private final NoteStorage storage;

    /**
     * Создаёт сервис.
     *
     * @param storage хранилище заметок
     */
    public NoteService(NoteStorage storage) {
        this.storage = storage;
    }

    /**
     * Добавляет заметку после проверки данных.
     *
     * @param date день заметки
     * @param text текст заметки
     * @return сохранённая заметка
     */
    public Note addNote(LocalDate date, String text) {
        check(date, text);
        Note note = storage.add(date, text.trim());
        log.info("Добавлена заметка id={} на {}", note.id(), date);
        return note;
    }

    /**
     * Проверяет дату и текст новой заметки.
     *
     * @param date день заметки
     * @param text текст заметки
     */
    private void check(LocalDate date, String text) {
        if (date == null) {
            throw new NoteException(400, "Не указана дата заметки");
        }
        if (text == null || text.isBlank()) {
            throw new NoteException(400, "Текст заметки не может быть пустым");
        }
        if (text.trim().length() > MAX_LENGTH) {
            throw new NoteException(400, "Текст заметки длиннее " + MAX_LENGTH + " символов");
        }
    }

    /**
     * Возвращает заметки дня.
     *
     * @param date нужный день
     * @return заметки в порядке создания
     */
    public List<Note> getNotes(LocalDate date) {
        return storage.findByDate(date);
    }

    /**
     * Удаляет заметку по номеру.
     *
     * @param id номер заметки
     */
    public void deleteNote(long id) {
        if (!storage.delete(id)) {
            throw new NoteException(404, "Заметка с id=" + id + " не найдена");
        }
        log.info("Удалена заметка id={}", id);
    }

    /**
     * Удаляет все заметки дня.
     *
     * @param date день, который нужно очистить
     * @return сколько заметок удалено
     */
    public int clearDay(LocalDate date) {
        int count = storage.clearDay(date);
        log.info("Очищен день {}: удалено заметок {}", date, count);
        return count;
    }
}
