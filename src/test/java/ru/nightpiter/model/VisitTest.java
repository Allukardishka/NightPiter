package ru.nightpiter.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;

/** Проверяет работу класса Visit. */
class VisitTest {
    private final Instant start = Instant.parse("2026-12-01T10:00:00Z");
    private final BigDecimal rate = new BigDecimal("3.00");

    /** Проверяет создание посещения. */
    @Test void createsActiveVisit() {
        Visit visit = new Visit(1, start, rate);
        assertAll(() -> assertEquals(1, visit.getTableNumber()),
                () -> assertEquals(start, visit.getStartTime()),
                () -> assertEquals(rate, visit.getRatePerMinute()),
                () -> assertNull(visit.getEndTime()),
                () -> assertFalse(visit.isCompleted()));
    }

    /** Проверяет завершение посещения. */
    @Test void completesVisit() {
        Visit visit = new Visit(1, start, rate);
        visit.complete(start.plusSeconds(60));
        assertTrue(visit.isCompleted());
        assertEquals(start.plusSeconds(60), visit.getEndTime());
    }

    /** Проверяет недопустимые номера столиков. */
    @Test void rejectsInvalidNumber() {
        assertThrows(IllegalArgumentException.class, () -> new Visit(0, start, rate));
        assertThrows(IllegalArgumentException.class, () -> new Visit(11, start, rate));
    }

    /** Проверяет недопустимый тариф. */
    @Test void rejectsInvalidRate() {
        assertThrows(IllegalArgumentException.class, () -> new Visit(1, start, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Visit(1, start, rate.negate()));
    }

    /** Проверяет отсутствие времени начала. */
    @Test void rejectsNullStart() {
        assertThrows(IllegalArgumentException.class, () -> new Visit(1, null, rate));
    }

    /** Проверяет ошибочное время завершения. */
    @Test void rejectsEarlyEnd() {
        Visit visit = new Visit(1, start, rate);
        assertThrows(IllegalArgumentException.class, () -> visit.complete(start.minusSeconds(1)));
        assertFalse(visit.isCompleted());
    }

    /** Проверяет запрет повторного завершения. */
    @Test void rejectsSecondCompletion() {
        Visit visit = new Visit(1, start, rate);
        visit.complete(start);
        assertThrows(IllegalStateException.class, () -> visit.complete(start));
    }
}
