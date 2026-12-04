
package ru.nightpiter.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.model.CafeTable;
import ru.nightpiter.model.Visit;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Управляет столиками, посещениями
 * и текущим тарифом антикафе.
 */
public class CafeService {

    private static final Logger logger =
            LogManager.getLogger(CafeService.class);

    private static final int TABLE_COUNT = 10;

    private final List<CafeTable> tables;
    private final List<Visit> completedVisits;
    private final PaymentService paymentService;

    private BigDecimal ratePerMinute =
            new BigDecimal("3.00");

    /**
     * Создаёт сервис управления антикафе.
     */
    public CafeService() {
        tables = IntStream.rangeClosed(1, TABLE_COUNT)
                .mapToObj(CafeTable::new)
                .toList();

        completedVisits = new ArrayList<>();
        paymentService = new PaymentService();

        logger.info("Создано {} столиков", TABLE_COUNT);
    }

    /**
     * Возвращает список столиков.
     *
     * @return список столиков
     */
    public List<CafeTable> getTables() {
        return List.copyOf(tables);
    }

    /**
     * Находит столик по его номеру.
     *
     * @param number номер столика
     * @return найденный столик
     */
    public CafeTable getTable(int number) {
        return tables.stream()
                .filter(table -> table.getNumber() == number)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Столик не найден: " + number
                        ));
    }

    /**
     * Начинает новое посещение.
     *
     * @param tableNumber номер столика
     * @return созданное посещение
     */
    public Visit startVisit(int tableNumber) {
        CafeTable table = getTable(tableNumber);

        Visit visit = new Visit(
                tableNumber,
                Instant.now(),
                ratePerMinute
        );

        table.occupy(visit);

        logger.info(
                "Столик №{} занят. Тариф: {} руб./мин",
                tableNumber, ratePerMinute
        );

        return visit;
    }

    /**
     * Завершает посещение и освобождает столик.
     *
     * @param tableNumber номер столика
     * @return завершённое посещение
     */
    public Visit finishVisit(int tableNumber) {
        CafeTable table = getTable(tableNumber);

        if (!table.isOccupied()) {
            throw new IllegalStateException(
                    "Столик уже свободен"
            );
        }

        Visit visit = table.getCurrentVisit();
        Instant endTime = Instant.now();

        visit.complete(endTime);

        BigDecimal payment = paymentService
                .calculatePayment(visit, endTime);

        completedVisits.add(visit);
        table.release();

        logger.info(
                "Столик №{} освобождён. Оплата: {} руб.",
                tableNumber, payment
        );

        return visit;
    }

    /**
     * Возвращает текущий тариф.
     *
     * @return стоимость одной минуты
     */
    public BigDecimal getRatePerMinute() {
        return ratePerMinute;
    }

    /**
     * Устанавливает тариф для новых посещений.
     *
     * @param ratePerMinute новый тариф
     */
    public void setRatePerMinute(
            BigDecimal ratePerMinute) {

        if (ratePerMinute == null
                || ratePerMinute.signum() <= 0
                || ratePerMinute.stripTrailingZeros()
                .scale() > 2) {
            throw new IllegalArgumentException(
                    "Введите положительный тариф "
                            + "с точностью до копеек"
            );
        }

        logger.info(
                "Тариф изменён: {} -> {} руб./мин",
                this.ratePerMinute, ratePerMinute
        );

        this.ratePerMinute = ratePerMinute;
    }

    /**
     * Подсчитывает количество свободных столиков.
     *
     * @return количество свободных столиков
     */
    public long getFreeTableCount() {
        return tables.stream()
                .filter(table -> !table.isOccupied())
                .count();
    }

    /**
     * Подсчитывает количество занятых столиков.
     *
     * @return количество занятых столиков
     */
    public long getOccupiedTableCount() {
        return tables.size() - getFreeTableCount();
    }

    /**
     * Рассчитывает суммарную стоимость
     * всех активных посещений.
     *
     * @return текущая сумма к оплате
     */
    public BigDecimal getCurrentTotalPayment() {
        Instant currentTime = Instant.now();

        return tables.stream()
                .filter(CafeTable::isOccupied)
                .map(CafeTable::getCurrentVisit)
                .map(visit -> paymentService.calculatePayment(
                        visit, currentTime))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Возвращает историю завершённых посещений.
     *
     * @return список завершённых посещений
     */
    public List<Visit> getCompletedVisits() {
        return List.copyOf(completedVisits);
    }
}
