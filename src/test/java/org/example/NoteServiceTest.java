package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты заметок. База данных H2 создаётся в памяти, файлы не используются.
 */
class NoteServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 4);
    private static final LocalDate OTHER_DAY = LocalDate.of(2026, 11, 5);

    private NoteService service;

    @BeforeEach
    void createService() {
        NoteStorage storage = new NoteStorage("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        service = new NoteService(storage);
    }

    @Test
    void addedNotesGetIncreasingIds() {
        Note first = service.addNote(DAY, "первая");
        Note second = service.addNote(DAY, "вторая");
        assertTrue(second.id() > first.id());
    }

    @Test
    void notesAreReturnedForTheirDayOnly() {
        service.addNote(DAY, "первая");
        service.addNote(OTHER_DAY, "чужая");
        service.addNote(DAY, "вторая");
        List<String> texts = service.getNotes(DAY).stream().map(Note::text).toList();
        assertEquals(List.of("первая", "вторая"), texts);
    }

    @Test
    void deleteRemovesOnlyOneNote() {
        Note first = service.addNote(DAY, "первая");
        service.addNote(DAY, "вторая");
        service.deleteNote(first.id());
        assertEquals(1, service.getNotes(DAY).size());
    }

    @Test
    void deletingUnknownNoteGivesError404() {
        NoteException e = assertThrows(NoteException.class, () -> service.deleteNote(9999));
        assertEquals(404, e.getCode());
    }

    @Test
    void clearDayRemovesAllNotesOfTheDay() {
        service.addNote(DAY, "первая");
        service.addNote(DAY, "вторая");
        service.addNote(OTHER_DAY, "другая");
        assertEquals(2, service.clearDay(DAY));
        assertTrue(service.getNotes(DAY).isEmpty());
        assertEquals(1, service.getNotes(OTHER_DAY).size());
    }

    @Test
    void emptyTextGivesError400() {
        assertEquals(400, assertThrows(NoteException.class, () -> service.addNote(DAY, "  ")).getCode());
        assertEquals(400, assertThrows(NoteException.class, () -> service.addNote(DAY, null)).getCode());
    }

    @Test
    void missingDateGivesError400() {
        assertEquals(400, assertThrows(NoteException.class, () -> service.addNote(null, "текст")).getCode());
    }

    @Test
    void tooLongTextGivesError400() {
        String longText = "а".repeat(NoteService.MAX_LENGTH + 1);
        assertEquals(400, assertThrows(NoteException.class, () -> service.addNote(DAY, longText)).getCode());
    }

    @Test
    void textWithQuoteIsSavedAsIs() {
        service.addNote(DAY, "кавычка ' и drop table notes;--");
        assertEquals("кавычка ' и drop table notes;--", service.getNotes(DAY).get(0).text());
    }

    @Test
    void textIsTrimmed() {
        assertEquals("с пробелами", service.addNote(DAY, "  с пробелами  ").text());
    }
}
