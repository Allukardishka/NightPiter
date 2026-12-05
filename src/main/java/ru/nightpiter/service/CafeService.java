
package ru.nightpiter.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.model.CafeTable;
import ru.nightpiter.model.Visit;
import static ru.nightpiter.model.CafeTable.TABLE_COUNT;
import ru.nightpiter.repository.DatabaseManager;
import ru.nightpiter.repository.SettingsRepository;
import ru.nightpiter.repository.VisitRepository;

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

    private final List<CafeTable> tables;
    private final List<Visit> completedVisits;
    private final PaymentService paymentService;

    private final VisitRepository visitRepository;
    private final SettingsRepository settingsRepository;

    private BigDecimal ratePerMinute;

    /**
     * Создаёт сервис с рабочей базой данных.
     */
    public CafeService() {
        this(new DatabaseManager());
    }

    /**
     * Создаёт сервис с указанной базой данных
     * и восстанавливает сохранённые данные.
     *
     * @param databaseManager менеджер базы данных
     */
    public CafeService(DatabaseManager databaseManager) {
        tables = IntStream.rangeClosed(1, TABLE_COUNT)
                .mapToObj(CafeTable::new)
                .toList();

        completedVisits = new ArrayList<>();
        paymentService = new PaymentService();

        databaseManager.initialize();

        visitRepository =
                new VisitRepository(databaseManager);

        settingsRepository =
                new SettingsRepository(databaseManager);

        ratePerMinute = settingsRepository.loadRate();

        restoreVisits();

        logger.info("Данные антикафе загружены");
    }

    /**
     * Восстанавливает активные и завершённые посещения.
     */
    private void restoreVisits() {
        for (Visit visit : visitRepository.findAll()) {
            if (visit.isCompleted()) {
                completedVisits.add(visit);
            } else {
                getTable(visit.getTableNumber())
                        .occupy(visit);
            }
        }

        logger.info(
                "Восстановлено активных посещений: {}, "
                        + "завершённых: {}",
                getOccupiedTableCount(),
                completedVisits.size()
        );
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
     * Начинает новое посещение и сохраняет его.
     *
     * @param tableNumber номер столика
     * @return созданное посещение
     */
    public Visit startVisit(int tableNumber) {
        CafeTable table = getTable(tableNumber);

        if (table.isOccupied()) {
            throw new IllegalStateException(
                    "Столик уже занят");
        }

        Visit visit = new Visit(
                tableNumber,
                Instant.now(),
                ratePerMinute
        );

        visitRepository.save(visit);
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
                    "Столик уже свободен");
        }

        Visit visit = table.getCurrentVisit();
        Instant endTime = Instant.now();

        BigDecimal payment = paymentService
                .calculatePayment(visit, endTime);

        visitRepository.complete(tableNumber, endTime);

        visit.complete(endTime);
        completedVisits.add(visit);
        table.release();

        logger.info(
                "Столик №{} освобождён. Оплата: {} руб.",
                tableNumber, payment
        );

        return visit;
    }

    /**
     * Возвращает действующий тариф.
     *
     * @return стоимость одной минуты
     */
    public BigDecimal getRatePerMinute() {
        return ratePerMinute;
    }

    /**
     * Проверяет и сохраняет новый тариф.
     *
     * @param ratePerMinute новый тариф
     */
    public void setRatePerMinute(BigDecimal ratePerMinute) {
        validateRate(ratePerMinute);

        settingsRepository.saveRate(ratePerMinute);

        logger.info(
                "Тариф изменён: {} -> {} руб./мин",
                this.ratePerMinute, ratePerMinute
        );

        this.ratePerMinute = ratePerMinute;
    }

    /**
     * Проверяет корректность тарифа.
     *
     * @param rate проверяемый тариф
     */
    private void validateRate(BigDecimal rate) {
        if (rate == null
                || rate.signum() <= 0
                || rate.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Введите положительный тариф "
                            + "с точностью до копеек");
        }
    }

    /**
     * Подсчитывает свободные столики.
     *
     * @return количество свободных столиков
     */
    public long getFreeTableCount() {
        return tables.stream()
                .filter(table -> !table.isOccupied())
                .count();
    }

    /**
     * Подсчитывает занятые столики.
     *
     * @return количество занятых столиков
     */
    public long getOccupiedTableCount() {
        return tables.size() - getFreeTableCount();
    }

    /**
     * Рассчитывает общую стоимость активных посещений.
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
     * Возвращает завершённые посещения.
     *
     * @return история посещений
     */
    public List<Visit> getCompletedVisits() {
        return List.copyOf(completedVisits);
    }
}
