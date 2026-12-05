package ru.nightpiter.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ru.nightpiter.model.Visit;
import ru.nightpiter.service.CafeService;
import ru.nightpiter.service.PaymentService;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import static ru.nightpiter.util.FormatUtils.formatMoney;
import static ru.nightpiter.util.FormatUtils.formatDate;
import static ru.nightpiter.util.FormatUtils.formatTime;

/**
 * Формирует страницу истории завершённых посещений.
 */
public class HistoryController {
    private final CafeService cafeService;
    private final PaymentService paymentService = new PaymentService();

    /**
     * Создаёт контроллер истории.
     * @param cafeService сервис управления антикафе
     */
    public HistoryController(CafeService cafeService) {
        this.cafeService = cafeService;
    }

    /**
     * Формирует страницу истории.
     * @return контейнер страницы
     */
    public VBox createView() {
        List<Visit> visits = cafeService.getCompletedVisits().stream()
                .sorted(Comparator.comparing(Visit::getEndTime).reversed()).toList();
        Label title = new Label("История посещений");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Завершённые посещения антикафе");
        subtitle.getStyleClass().add("subtitle");
        TableView<Visit> table = createTable(visits);
        Label count = new Label("Всего записей: " + visits.size());
        count.getStyleClass().add("subtitle");
        VBox view = new VBox(24, title, subtitle, createSummary(visits), table, count);
        view.getStyleClass().add("workspace");
        VBox.setVgrow(table, Priority.ALWAYS);
        return view;
    }

    /**
     * Формирует сводные показатели истории.
     * @param visits завершённые посещения
     * @return контейнер сводных показателей
     */
    private HBox createSummary(List<Visit> visits) {
        BigDecimal revenue = visits.stream().map(this::calculatePayment)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new HBox(16, createSummaryCard("Всего посещений", String.valueOf(visits.size())),
                createSummaryCard("Общая выручка", formatMoney(revenue)));
    }

    /**
     * Создаёт карточку сводного показателя.
     * @param title название показателя
     * @param value значение
     * @return карточка показателя
     */
    private VBox createSummaryCard(String title, String value) {
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("summary-value");
        VBox card = new VBox(8, new Label(title), valueLabel);
        card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    /**
     * Создаёт таблицу завершённых посещений.
     * @param visits список посещений
     * @return таблица истории
     */
    private TableView<Visit> createTable(List<Visit> visits) {
        TableView<Visit> table = new TableView<>();
        table.getStyleClass().add("history-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Завершённых посещений пока нет"));
        table.getColumns().add(createColumn("Столик", visit -> "№ " + visit.getTableNumber(), 65));
        table.getColumns().add(createColumn("Приход", visit -> formatDate(visit.getStartTime()), 155));
        table.getColumns().add(createColumn("Уход", visit -> formatDate(visit.getEndTime()), 155));
        table.getColumns().add(createColumn("Время", this::formatDuration, 85));
        table.getColumns().add(createColumn("Тариф / мин", visit -> formatMoney(visit.getRatePerMinute()), 95));
        table.getColumns().add(createColumn("Оплата", visit -> formatMoney(calculatePayment(visit)), 95));
        table.getItems().setAll(visits);
        return table;
    }

    /**
     * Создаёт текстовый столбец таблицы.
     * @param title заголовок
     * @param extractor функция получения значения
     * @param width предпочтительная ширина
     * @return столбец таблицы
     */
    private TableColumn<Visit, String> createColumn(String title, Function<Visit, String> extractor, double width) {
        TableColumn<Visit, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setReorderable(false);
        column.setSortable(false);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(extractor.apply(data.getValue())));
        return column;
    }

    /**
     * Рассчитывает итоговую стоимость посещения.
     * @param visit завершённое посещение
     * @return итоговая стоимость
     */
    private BigDecimal calculatePayment(Visit visit) {
        return paymentService.calculatePayment(visit, visit.getEndTime());
    }

    /**
     * Форматирует продолжительность посещения.
     * @param visit завершённое посещение
     * @return продолжительность в формате ЧЧ:ММ:СС
     */
    private String formatDuration(Visit visit) {
        return formatTime(paymentService.calculateDuration(visit, visit.getEndTime()).getSeconds());
    }
}
