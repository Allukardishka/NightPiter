package ru.nightpiter.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import ru.nightpiter.model.Visit;
import java.time.Duration;

/** Проверяет работу класса PaymentService. */
class PaymentServiceTest {
    private final PaymentService service = new PaymentService();
    private final Instant start = Instant.parse("2026-12-01T10:00:00Z");
    private final Visit visit = new Visit(1, start, new BigDecimal("3.50"));

    /** Проверяет продолжительность посещения. */
    @Test void calculatesDuration() {
        assertEquals(Duration.ofSeconds(125), service.calculateDuration(visit, start.plusSeconds(125)));
    }

    /** Проверяет оплату до первой полной минуты. */
    @Test void ignoresIncompleteMinute() {
        assertEquals(0, service.calculatePayment(visit, start.plusSeconds(59)).signum());
    }

    /** Проверяет границу первой минуты. */
    @Test void chargesFirstMinute() {
        assertEquals(new BigDecimal("3.50"), service.calculatePayment(visit, start.plusSeconds(60)));
    }

    /** Проверяет денежный расчёт за полные минуты. */
    @Test void chargesOnlyFullMinutes() {
        assertEquals(new BigDecimal("7.00"), service.calculatePayment(visit, start.plusSeconds(179)));
    }

    /** Проверяет неизменность оплаты завершённого посещения. */
    @Test void completedPaymentDoesNotGrow() {
        visit.complete(start.plusSeconds(120));
        assertEquals(new BigDecimal("7.00"), service.calculatePayment(visit, start.plusSeconds(600)));
    }

    /** Проверяет отклонение времени до начала посещения. */
    @Test void rejectsNegativeDuration() {
        assertThrows(IllegalArgumentException.class, () -> service.calculateDuration(visit, start.minusSeconds(1)));
    }

    /** Проверяет отклонение отсутствующего посещения. */
    @Test void rejectsNullVisit() {
        assertThrows(IllegalArgumentException.class, () -> service.calculatePayment(null, start));
    }
}
