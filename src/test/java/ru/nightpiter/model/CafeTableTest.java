package ru.nightpiter.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;

/** Проверяет работу класса CafeTable. */
class CafeTableTest {
    private final CafeTable table = new CafeTable(1);
    private final Visit visit = new Visit(1, Instant.EPOCH, new BigDecimal("3.00"));

    /** Проверяет исходное состояние столика. */
    @Test void initiallyFree() {
        assertFalse(table.isOccupied());
        assertNull(table.getCurrentVisit());
    }

    /** Проверяет размещение гостей. */
    @Test void occupiesTable() {
        table.occupy(visit);
        assertTrue(table.isOccupied());
        assertSame(visit, table.getCurrentVisit());
    }

    /** Проверяет освобождение после завершения. */
    @Test void releasesCompletedVisit() {
        table.occupy(visit);
        visit.complete(Instant.EPOCH.plusSeconds(60));
        table.release();
        assertFalse(table.isOccupied());
        assertNull(table.getCurrentVisit());
    }

    /** Проверяет запрет повторного занятия. */
    @Test void rejectsDoubleOccupation() {
        table.occupy(visit);
        assertThrows(IllegalStateException.class, () -> table.occupy(visit));
    }

    /** Проверяет запрет освобождения свободного столика. */
    @Test void rejectsFreeRelease() {
        assertThrows(IllegalStateException.class, table::release);
    }

    /** Проверяет запрет освобождения активного посещения. */
    @Test void rejectsActiveRelease() {
        table.occupy(visit);
        assertThrows(IllegalStateException.class, table::release);
        assertTrue(table.isOccupied());
    }

    /** Проверяет соответствие номера столика. */
    @Test void rejectsWrongTable() {
        Visit other = new Visit(2, Instant.EPOCH, BigDecimal.ONE);
        assertThrows(IllegalArgumentException.class, () -> table.occupy(other));
    }
}
