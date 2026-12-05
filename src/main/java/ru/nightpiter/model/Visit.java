package ru.nightpiter.model;

import java.time.Instant;
import java.math.BigDecimal;

/**
 * Хранит информацию о посещении антикафе.
 */
public class Visit {

    private final int tableNumber;
    private final Instant startTime;
    private final BigDecimal ratePerMinute;

    private Instant endTime;

    /**
     * Создаёт новое посещение.
     *
     * @param tableNumber номер столика
     * @param startTime время начала посещения
     * @param ratePerMinute стоимость одной минуты
     */
    public Visit(int tableNumber,
                 Instant startTime,
                 BigDecimal ratePerMinute) {

        if (tableNumber < 1 || tableNumber > CafeTable.TABLE_COUNT) {
            throw new IllegalArgumentException(
                    "Некорректный номер столика"
            );
        }

        if (startTime == null) {
            throw new IllegalArgumentException(
                    "Не указано время начала посещения"
            );
        }

        if (ratePerMinute == null
                || ratePerMinute.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Тариф должен быть больше нуля"
            );
        }

        this.tableNumber = tableNumber;
        this.startTime = startTime;
        this.ratePerMinute = ratePerMinute;
    }

    /**
     * Возвращает номер столика.
     *
     * @return номер столика
     */
    public int getTableNumber() {
        return tableNumber;
    }

    /**
     * Возвращает время начала посещения.
     *
     * @return время начала
     */
    public Instant getStartTime() {
        return startTime;
    }

    /**
     * Возвращает время завершения посещения.
     *
     * @return время завершения или null
     */
    public Instant getEndTime() {
        return endTime;
    }

    /**
     * Возвращает тариф посещения.
     *
     * @return стоимость одной минуты
     */
    public BigDecimal getRatePerMinute() {
        return ratePerMinute;
    }

    /**
     * Проверяет завершённость посещения.
     *
     * @return true, если посещение завершено
     */
    public boolean isCompleted() {
        return endTime != null;
    }

    /**
     * Завершает посещение.
     *
     * @param endTime время завершения
     */
    public void complete(Instant endTime) {
        if (isCompleted()) {
            throw new IllegalStateException(
                    "Посещение уже завершено"
            );
        }

        if (endTime == null || endTime.isBefore(startTime)) {
            throw new IllegalArgumentException(
                    "Некорректное время завершения"
            );
        }

        this.endTime = endTime;
    }
}
