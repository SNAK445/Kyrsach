package org.example;

import java.time.LocalDate;

/**
 * Заметка: номер в базе данных, дата и текст.
 *
 * @param id   уникальный номер заметки
 * @param date день, к которому относится заметка
 * @param text текст заметки
 */
public record Note(long id, LocalDate date, String text) {
}
