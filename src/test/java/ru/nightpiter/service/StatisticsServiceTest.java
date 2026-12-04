package ru.nightpiter.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import ru.nightpiter.model.Visit;
import java.time.Duration;
import java.util.List;

/** Проверяет работу класса StatisticsService. */
class StatisticsServiceTest {
    private final StatisticsService service = new StatisticsService();

    /** Создаёт завершённое посещение для тестовых данных. */
    private Visit completed(int number, long seconds, String rate) {
        Visit visit = new Visit(number, Instant.EPOCH, new BigDecimal(rate));
        visit.complete(Instant.EPOCH.plusSeconds(seconds));
        return visit;
    }

    /** Проверяет сумму выручки и исключение активных посещений. */
    @Test void calculatesRevenue() {
        List<Visit> visits = List.of(completed(1, 120, "3.00"),
                completed(2, 180, "5.00"), new Visit(3, Instant.EPOCH, BigDecimal.ONE));
        assertEquals(new BigDecimal("21.00"), service.calculateTotalRevenue(visits));
        assertEquals(2, service.countCompletedVisits(visits));
    }

    /** Проверяет среднее фактическое время с секундами. */
    @Test void calculatesAverage() {
        assertEquals(Duration.ofSeconds(100), service.calculateAverageDuration(
                List.of(completed(1, 80, "3.00"), completed(2, 120, "3.00"))));
    }

    /** Проверяет количество столиков и определение лидеров. */
    @Test void findsLeaders() {
        var stats = service.calculateTableStatistics(List.of(completed(1, 60, "3.00"),
                completed(1, 60, "3.00"), completed(2, 600, "3.00")));
        assertEquals(10, stats.size());
        assertEquals(1, service.findMostPopularTable(stats).orElseThrow().tableNumber());
        assertEquals(2, service.findMostProfitableTable(stats).orElseThrow().tableNumber());
    }

    /** Проверяет выбор меньшего номера при равенстве. */
    @Test void resolvesTie() {
        var stats = service.calculateTableStatistics(List.of(completed(2, 60, "3.00"), completed(1, 60, "3.00")));
        assertEquals(1, service.findMostPopularTable(stats).orElseThrow().tableNumber());
        assertEquals(1, service.findMostProfitableTable(stats).orElseThrow().tableNumber());
    }

    /** Проверяет статистику пустого архива. */
    @Test void handlesEmptyHistory() {
        var stats = service.calculateTableStatistics(List.of());
        assertEquals(0, service.calculateTotalRevenue(List.of()).signum());
        assertEquals(Duration.ZERO, service.calculateAverageDuration(List.of()));
        assertTrue(service.findMostPopularTable(stats).isEmpty());
        assertTrue(service.findMostProfitableTable(stats).isEmpty());
    }
}
