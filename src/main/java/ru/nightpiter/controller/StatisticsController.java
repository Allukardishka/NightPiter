package ru.nightpiter.controller;

import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ru.nightpiter.model.Visit;
import ru.nightpiter.service.CafeService;
import ru.nightpiter.service.StatisticsService;
import ru.nightpiter.service.StatisticsService.TableStatistics;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import static ru.nightpiter.util.FormatUtils.formatMoney;
import static ru.nightpiter.util.FormatUtils.formatDuration;

/**
 * Формирует страницу архивной статистики антикафе.
 */
public class StatisticsController {
    private final CafeService cafeService;
    private final StatisticsService statisticsService = new StatisticsService();

    /**
     * Создаёт контроллер архивной статистики.
     * @param cafeService сервис управления антикафе
     */
    public StatisticsController(CafeService cafeService) {
        this.cafeService = cafeService;
    }

    /**
     * Формирует страницу архивной статистики.
     * @return прокручиваемая страница архивной статистики
     */
    public ScrollPane createView() {
        List<Visit> visits = cafeService.getCompletedVisits();
        List<TableStatistics> statistics = statisticsService.calculateTableStatistics(visits);
        Label title = new Label("Статистика антикафе");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Анализ завершённых посещений за всё время");
        subtitle.getStyleClass().add("subtitle");
        Label count = new Label("Всего завершённых посещений: " + statisticsService.countCompletedVisits(visits));
        count.getStyleClass().add("subtitle");
        VBox content = new VBox(24, title, subtitle, createSummary(visits, statistics),
                createVisitsChart(statistics), createRevenueChart(statistics), count);
        content.getStyleClass().add("workspace");
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scrollPane;
    }

    /**
     * Формирует основные архивные показатели.
     * @param visits завершённые посещения
     * @param statistics показатели столиков
     * @return контейнер сводных показателей
     */
    private VBox createSummary(List<Visit> visits, List<TableStatistics> statistics) {
        VBox revenue = createSummaryCard("Общая выручка", formatMoney(statisticsService.calculateTotalRevenue(visits)),
                "Сумма завершённых посещений");
        VBox average = createSummaryCard("Среднее время посещения", formatDuration(statisticsService.calculateAverageDuration(visits)),
                "Средняя продолжительность занятости");
        Optional<TableStatistics> popular = statisticsService.findMostPopularTable(statistics);
        Optional<TableStatistics> profitable = statisticsService.findMostProfitableTable(statistics);
        VBox popularCard = createSummaryCard("Самый популярный столик", formatTable(popular),
                popular.map(item -> "Количество посещений: " + item.visitCount()).orElse("Нет данных"));
        VBox profitableCard = createSummaryCard("Самый прибыльный столик", formatTable(profitable),
                profitable.map(item -> "Выручка: " + formatMoney(item.revenue())).orElse("Нет данных"));
        return new VBox(16, new HBox(16, revenue, average), new HBox(16, popularCard, profitableCard));
    }

    /**
     * Создаёт карточку статистического показателя.
     * @param title название показателя
     * @param value значение
     * @param description пояснение
     * @return карточка показателя
     */
    private VBox createSummaryCard(String title, String value, String description) {
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("summary-value");
        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("subtitle");
        descriptionLabel.setWrapText(true);
        VBox card = new VBox(8, new Label(title), valueLabel, descriptionLabel);
        card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(300);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    /**
     * Создаёт график количества посещений.
     * @param statistics показатели столиков
     * @return график посещаемости
     */
    private BarChart<String, Number> createVisitsChart(List<TableStatistics> statistics) {
        return createChart("Количество посещений по столикам", "Посещения", statistics,
                TableStatistics::visitCount, "visits-chart");
    }

    /**
     * Создаёт график выручки.
     * @param statistics показатели столиков
     * @return график выручки
     */
    private BarChart<String, Number> createRevenueChart(List<TableStatistics> statistics) {
        return createChart("Выручка по столикам", "Выручка, ₽", statistics,
                TableStatistics::revenue, "revenue-chart");
    }

    /**
     * Формирует столбчатый график по заданным показателям.
     * @param title заголовок
     * @param axisLabel название вертикальной оси
     * @param statistics показатели столиков
     * @param extractor функция получения значения
     * @param styleClass CSS-класс
     * @return столбчатый график
     */
    private BarChart<String, Number> createChart(String title, String axisLabel,
            List<TableStatistics> statistics, Function<TableStatistics, Number> extractor, String styleClass) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Номер столика");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(axisLabel);
        yAxis.setForceZeroInRange(true);
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(18);
        chart.setPrefHeight(300);
        chart.setMinHeight(300);
        chart.getStyleClass().addAll("statistics-chart", styleClass);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (TableStatistics item : statistics) {
            series.getData().add(new XYChart.Data<>(String.valueOf(item.tableNumber()), extractor.apply(item)));
        }
        chart.getData().add(series);
        return chart;
    }

    /**
     * Форматирует название выбранного столика.
     * @param statistics статистика выбранного столика
     * @return название столика или знак отсутствия данных
     */
    private String formatTable(Optional<TableStatistics> statistics) {
        return statistics.map(item -> "Столик №" + item.tableNumber()).orElse("—");
    }
}
