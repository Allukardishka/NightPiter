package ru.nightpiter.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Вспомогательные методы форматирования.
 */
public final class FormatUtils {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    /**
     * Запрещает создание экземпляров.
     */
    private FormatUtils() { }

    /**
     * Форматирует денежную сумму.
     * @param amount сумма
     * @return сумма в рублях и копейках
     */
    public static String formatMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
                .replace('.', ',') + " ₽";
    }

    /**
     * Форматирует продолжительность в секундах.
     * @param seconds продолжительность в секундах
     * @return время в формате ЧЧ:ММ:СС
     */
    public static String formatTime(long seconds) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d",
                seconds / 3600, seconds % 3600 / 60, seconds % 60);
    }

    /**
     * Форматирует объект продолжительности.
     * @param duration продолжительность
     * @return отформатированное время
     */
    public static String formatDuration(Duration duration) {
        return formatTime(duration.getSeconds());
    }

    /**
     * Форматирует дату и время.
     * @param time момент времени
     * @return локальная дата и время
     */
    public static String formatDate(Instant time) {
        return DATE_FORMAT.format(time);
    }
}
