
package ru.nightpiter.service;

import ru.nightpiter.model.Visit;
import static ru.nightpiter.model.CafeTable.TABLE_COUNT;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Рассчитывает архивную статистику антикафе
 * на основании завершённых посещений.
 */
public class StatisticsService {

    private final PaymentService paymentService =
            new PaymentService();

    /**
     * Рассчитывает общую выручку антикафе.
     *
     * @param visits список посещений
     * @return суммарная стоимость завершённых посещений
     */
    public BigDecimal calculateTotalRevenue(
            List<Visit> visits) {

        return visits.stream()
                .filter(Visit::isCompleted)
                .map(this::calculateVisitRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Рассчитывает среднюю продолжительность посещения.
     *
     * @param visits список посещений
     * @return средняя продолжительность
     */
    public Duration calculateAverageDuration(
            List<Visit> visits) {

        double averageSeconds = visits.stream()
                .filter(Visit::isCompleted)
                .mapToLong(visit ->
                        paymentService.calculateDuration(
                                        visit, visit.getEndTime())
                                .getSeconds())
                .average()
                .orElse(0.0);

        return Duration.ofSeconds(
                Math.round(averageSeconds));
    }

    /**
     * Подсчитывает завершённые посещения.
     *
     * @param visits список посещений
     * @return количество завершённых посещений
     */
    public long countCompletedVisits(
            List<Visit> visits) {

        return visits.stream()
                .filter(Visit::isCompleted)
                .count();
    }

    /**
     * Формирует статистику по каждому столику.
     *
     * @param visits список посещений
     * @return показатели всех десяти столиков
     */
    public List<TableStatistics> calculateTableStatistics(
            List<Visit> visits) {

        return IntStream.rangeClosed(1, TABLE_COUNT)
                .mapToObj(number ->
                        calculateForTable(number, visits))
                .toList();
    }

    /**
     * Рассчитывает показатели отдельного столика.
     *
     * @param tableNumber номер столика
     * @param visits список посещений
     * @return статистика столика
     */
    private TableStatistics calculateForTable(
            int tableNumber, List<Visit> visits) {

        List<Visit> tableVisits = visits.stream()
                .filter(Visit::isCompleted)
                .filter(visit ->
                        visit.getTableNumber() == tableNumber)
                .toList();

        return new TableStatistics(
                tableNumber,
                tableVisits.size(),
                calculateTotalRevenue(tableVisits));
    }

    /**
     * Определяет наиболее часто выбираемый столик.
     *
     * @param statistics статистика столиков
     * @return наиболее популярный столик
     */
    public Optional<TableStatistics> findMostPopularTable(
            List<TableStatistics> statistics) {

        return statistics.stream()
                .filter(item -> item.visitCount() > 0)
                .max(Comparator
                        .comparingLong(
                                TableStatistics::visitCount)
                        .thenComparingInt(
                                item -> -item.tableNumber()));
    }

    /**
     * Определяет столик с наибольшей выручкой.
     *
     * @param statistics статистика столиков
     * @return наиболее прибыльный столик
     */
    public Optional<TableStatistics> findMostProfitableTable(
            List<TableStatistics> statistics) {

        return statistics.stream()
                .filter(item -> item.visitCount() > 0)
                .max(Comparator
                        .comparing(TableStatistics::revenue)
                        .thenComparingInt(
                                item -> -item.tableNumber()));
    }

    /**
     * Рассчитывает выручку от одного посещения.
     *
     * @param visit завершённое посещение
     * @return стоимость посещения
     */
    private BigDecimal calculateVisitRevenue(Visit visit) {
        return paymentService.calculatePayment(
                visit, visit.getEndTime());
    }

    /**
     * Содержит архивные показатели одного столика.
     *
     * @param tableNumber номер столика
     * @param visitCount количество посещений
     * @param revenue суммарная выручка
     */
    public record TableStatistics(
            int tableNumber,
            long visitCount,
            BigDecimal revenue) {
    }
}
