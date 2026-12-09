package org.example;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Хранение заметок в базе данных H2 (работа через JDBC).
 */
public class NoteStorage {

    private static final Logger log = LogManager.getLogger(NoteStorage.class);

    private final String url;

    /**
     * Открывает базу данных и создаёт таблицу заметок, если её ещё нет.
     *
     * @param url адрес базы данных, например jdbc:h2:file:./data/notes
     */
    public NoteStorage(String url) {
        this.url = url;
        createTable();
    }

    /**
     * Создаёт таблицу notes.
     */
    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS notes ("
                + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                + "note_date DATE NOT NULL, "
                + "content VARCHAR(2000) NOT NULL)";
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.execute(sql);
            log.info("База данных готова: {}", url);
        } catch (SQLException e) {
            throw dbError("Не удалось открыть базу данных", e);
        }
    }

    /**
     * Открывает соединение с базой данных.
     *
     * @return соединение (его нужно закрыть после работы)
     * @throws SQLException если подключиться не удалось
     */
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    /**
     * Добавляет заметку в базу.
     *
     * @param date день заметки
     * @param text текст заметки
     * @return сохранённая заметка с новым номером
     */
    public Note add(LocalDate date, String text) {
        String sql = "INSERT INTO notes (note_date, content) VALUES (?, ?)";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            ps.setString(2, text);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Note(keys.getLong(1), date, text);
            }
        } catch (SQLException e) {
            throw dbError("Не удалось сохранить заметку", e);
        }
    }

    /**
     * Возвращает все заметки дня в порядке создания.
     *
     * @param date нужный день
     * @return список заметок (пустой, если заметок нет)
     */
    public List<Note> findByDate(LocalDate date) {
        String sql = "SELECT id, content FROM notes WHERE note_date = ? ORDER BY id";
        List<Note> notes = new ArrayList<>();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    notes.add(new Note(rs.getLong("id"), date, rs.getString("content")));
                }
            }
        } catch (SQLException e) {
            throw dbError("Не удалось прочитать заметки", e);
        }
        return notes;
    }

    /**
     * Удаляет одну заметку.
     *
     * @param id номер заметки
     * @return true, если заметка была и удалилась
     */
    public boolean delete(long id) {
        return update("DELETE FROM notes WHERE id = ?", id) > 0;
    }

    /**
     * Удаляет все заметки дня.
     *
     * @param date день, который нужно очистить
     * @return сколько заметок удалено
     */
    public int clearDay(LocalDate date) {
        return update("DELETE FROM notes WHERE note_date = ?", java.sql.Date.valueOf(date));
    }

    /**
     * Выполняет запрос на изменение данных с одним параметром.
     *
     * @param sql   текст запроса с одним знаком ?
     * @param value значение параметра
     * @return количество изменённых строк
     */
    private int update(String sql, Object value) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, value);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("Не удалось удалить заметки", e);
        }
    }

    /**
     * Записывает ошибку в журнал и создаёт исключение приложения.
     *
     * @param message описание ошибки
     * @param e       исходная ошибка базы данных
     * @return исключение с кодом 500
     */
    private NoteException dbError(String message, SQLException e) {
        log.error(message, e);
        return new NoteException(500, message, e);
    }
}
