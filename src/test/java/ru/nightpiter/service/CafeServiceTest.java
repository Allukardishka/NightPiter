package ru.nightpiter.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.io.TempDir;
import ru.nightpiter.repository.DatabaseManager;
import java.nio.file.Path;

/** Проверяет работу класса CafeService. */
class CafeServiceTest {
    @TempDir
    Path tempDirectory;

    /** Создаёт сервис с изолированной временной базой. */
    private CafeService openCafe() {
        return new CafeService(new DatabaseManager("jdbc:sqlite:" + tempDirectory.resolve("test.db")));
    }

    /** Проверяет исходное количество столиков. */
    @Test void startsWithTenFreeTables() {
        assertEquals(10, openCafe().getFreeTableCount());
    }

    /** Проверяет размещение и освобождение гостей. */
    @Test void startsAndFinishesVisit() {
        CafeService cafe = openCafe();
        cafe.startVisit(1);
        assertEquals(9, cafe.getFreeTableCount());
        assertTrue(cafe.finishVisit(1).isCompleted());
        assertEquals(10, cafe.getFreeTableCount());
        assertEquals(1, cafe.getCompletedVisits().size());
    }

    /** Проверяет запрет повторного занятия столика. */
    @Test void rejectsOccupiedTable() {
        CafeService cafe = openCafe();
        cafe.startVisit(1);
        assertThrows(IllegalStateException.class, () -> cafe.startVisit(1));
    }

    /** Проверяет запрет завершения отсутствующего посещения. */
    @Test void rejectsFreeTable() {
        CafeService cafe = openCafe();
        assertThrows(IllegalStateException.class, () -> cafe.finishVisit(1));
    }

    /** Проверяет сохранение старого тарифа. */
    @Test void preservesVisitRate() {
        CafeService cafe = openCafe();
        var first = cafe.startVisit(1);
        cafe.setRatePerMinute(new BigDecimal("5.00"));
        var second = cafe.startVisit(2);
        assertEquals(new BigDecimal("3.00"), first.getRatePerMinute());
        assertEquals(new BigDecimal("5.00"), second.getRatePerMinute());
    }

    /** Проверяет отклонение неверного тарифа. */
    @Test void rejectsInvalidRate() {
        CafeService cafe = openCafe();
        assertThrows(IllegalArgumentException.class, () -> cafe.setRatePerMinute(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> cafe.setRatePerMinute(new BigDecimal("3.555")));
    }

    /** Проверяет восстановление тарифа, активных посещений и архива. */
    @Test void restoresPersistedData() {
        CafeService cafe = openCafe();
        cafe.setRatePerMinute(new BigDecimal("5.50"));
        var active = cafe.startVisit(1);
        cafe.startVisit(2);
        cafe.finishVisit(2);
        CafeService restored = openCafe();
        assertEquals(new BigDecimal("5.50"), restored.getRatePerMinute());
        assertTrue(restored.getTable(1).isOccupied());
        assertEquals(active.getStartTime(), restored.getTable(1).getCurrentVisit().getStartTime());
        assertFalse(restored.getTable(2).isOccupied());
        assertEquals(1, restored.getCompletedVisits().size());
    }
}
