package org.example;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Тесты разбора параметров запросов.
 */
class RestServerTest {

    @Test
    void correctDateIsParsed() {
        assertEquals(LocalDate.of(2026, 11, 4), RestServer.parseDate("2026-11-04"));
        assertEquals(LocalDate.of(2026, 11, 4), RestServer.parseDate(" 2026-11-04 "));
    }

    @Test
    void emptyDateGivesError400() {
        assertEquals(400, assertThrows(NoteException.class, () -> RestServer.parseDate(null)).getCode());
        assertEquals(400, assertThrows(NoteException.class, () -> RestServer.parseDate(" ")).getCode());
    }

    @Test
    void wrongDateGivesError400() {
        assertEquals(400, assertThrows(NoteException.class, () -> RestServer.parseDate("2026-13-45")).getCode());
        assertEquals(400, assertThrows(NoteException.class, () -> RestServer.parseDate("04.11.2026")).getCode());
    }

    @Test
    void idMustBeNumber() {
        assertEquals(7L, RestServer.parseId("7"));
        assertEquals(400, assertThrows(NoteException.class, () -> RestServer.parseId("abc")).getCode());
    }
}
