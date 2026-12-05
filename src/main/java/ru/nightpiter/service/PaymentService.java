
package ru.nightpiter.service;

import ru.nightpiter.model.Visit;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/**
 * Выполняет расчёт продолжительности
 * и стоимости посещения антикафе.
 */
public class PaymentService {

    /**
     * Рассчитывает продолжительность посещения.
     *
     * @param visit посещение
     * @param currentTime текущий момент времени
     * @return продолжительность посещения
     */
    public Duration calculateDuration(
            Visit visit, Instant currentTime) {

        if (visit == null || currentTime == null) {
            throw new IllegalArgumentException(
                    "Не указано посещение или время"
            );
        }

        Instant endTime = visit.isCompleted()
                ? visit.getEndTime()
                : currentTime;

        if (endTime.isBefore(visit.getStartTime())) {
            throw new IllegalArgumentException(
                    "Некорректное время посещения"
            );
        }

        return Duration.between(
                visit.getStartTime(), endTime
        );
    }

    /**
     * Рассчитывает количество полных минут посещения.
     *
     * @param visit посещение
     * @param currentTime текущий момент времени
     * @return количество полных минут
     */
    public long calculateMinutes(
            Visit visit, Instant currentTime) {

        return calculateDuration(
                visit, currentTime
        ).toMinutes();
    }

    /**
     * Рассчитывает стоимость посещения.
     *
     * @param visit посещение
     * @param currentTime текущий момент времени
     * @return стоимость посещения
     */
    public BigDecimal calculatePayment(
            Visit visit, Instant currentTime) {

        long minutes = calculateMinutes(
                visit, currentTime
        );

        return visit.getRatePerMinute()
                .multiply(BigDecimal.valueOf(minutes));
    }
}
