package ru.nightpiter.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.model.CafeTable;
import ru.nightpiter.model.Visit;
import ru.nightpiter.service.CafeService;
import ru.nightpiter.service.PaymentService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static ru.nightpiter.util.FormatUtils.formatMoney;
import static ru.nightpiter.util.FormatUtils.formatTime;

/**
 * Управляет главным окном, столиками и настройками антикафе.
 */
public class MainController {
    private static final Logger logger = LogManager.getLogger(MainController.class);
    private static final int MAX_COLUMNS = 5;
    private static final double CARD_MIN_WIDTH = 170;
    private static final double CARD_GAP = 12;

    private final CafeService cafeService = new CafeService();
    private final PaymentService paymentService = new PaymentService();
    private final Map<Integer, TableCard> tableCards = new HashMap<>();
    private Timeline timeline;
    private int currentColumns;
    private boolean clockWarning;

    @FXML private GridPane tablesGrid;
    @FXML private ScrollPane tablesScrollPane;
    @FXML private Label freeTablesLabel;
    @FXML private Label totalPaymentLabel;
    @FXML private Label rateLabel;
    @FXML private BorderPane mainPane;
    @FXML private VBox tablesPage;
    @FXML private Button tablesButton;
    @FXML private Button historyButton;
    @FXML private Button statisticsButton;

    /**
     * Инициализирует главное окно.
     */
    @FXML
    private void initialize() {
        displayTables();
        updateInterface();
        startTimer();
    }

    /**
     * Создаёт карточки и подключает адаптивную раскладку.
     */
    private void displayTables() {
        for (CafeTable table : cafeService.getTables()) {
            int number = table.getNumber();
            tableCards.put(number, createTableCard(number));
        }
        arrangeTables(MAX_COLUMNS);
        tablesScrollPane.viewportBoundsProperty().addListener(
                (observable, oldBounds, newBounds) -> updateColumns(newBounds.getWidth()));
    }

    /**
     * Определяет количество столбцов по доступной ширине.
     * @param width доступная ширина рабочей области
     */
    private void updateColumns(double width) {
        if (width <= 0) {
            return;
        }
        int columns = (int) ((width + CARD_GAP) / (CARD_MIN_WIDTH + CARD_GAP));
        arrangeTables(Math.max(1, Math.min(MAX_COLUMNS, columns)));
    }

    /**
     * Перестраивает карточки без сброса посещений.
     * @param columns количество столбцов
     */
    private void arrangeTables(int columns) {
        if (columns == currentColumns) {
            return;
        }
        currentColumns = columns;
        tablesGrid.getChildren().clear();
        tablesGrid.getColumnConstraints().clear();
        for (int i = 0; i < columns; i++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(100.0 / columns);
            constraint.setHgrow(Priority.ALWAYS);
            tablesGrid.getColumnConstraints().add(constraint);
        }
        for (CafeTable table : cafeService.getTables()) {
            int number = table.getNumber();
            VBox container = tableCards.get(number).container();
            container.setMaxWidth(Double.MAX_VALUE);
            tablesGrid.add(container, (number - 1) % columns, (number - 1) / columns);
        }
    }

    /**
     * Создаёт карточку указанного столика.
     * @param number номер столика
     * @return карточка столика
     */
    private TableCard createTableCard(int number) {
        Label title = createLabel("Столик " + number, "table-title");
        Label status = createLabel("● Свободен", "status-free");
        Label timer = createLabel("00:00:00", "table-timer");
        Label payment = createLabel("0,00 ₽", "table-payment");
        Button button = new Button("Разместить гостей");
        button.getStyleClass().add("action-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> handleTableAction(number));
        VBox container = new VBox(14, title, status, timer, payment, button);
        container.setAlignment(Pos.CENTER_LEFT);
        container.getStyleClass().add("table-card");
        return new TableCard(container, status, timer, payment, button);
    }

    /**
     * Создаёт текстовый элемент с заданным стилем.
     * @param text отображаемый текст
     * @param styleClass CSS-класс
     * @return текстовый элемент
     */
    private Label createLabel(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    /**
     * Обрабатывает действие со столиком.
     * @param tableNumber номер столика
     */
    private void handleTableAction(int tableNumber) {
        try {
            if (cafeService.getTable(tableNumber).isOccupied()) {
                confirmFinishVisit(tableNumber);
            } else {
                cafeService.startVisit(tableNumber);
            }
            updateInterface();
        } catch (RuntimeException e) {
            logger.error("Ошибка при работе со столиком №{}", tableNumber, e);
            showError(e.getMessage());
        }
    }

    /**
     * Запрашивает подтверждение завершения посещения.
     * @param tableNumber номер столика
     */
    private void confirmFinishVisit(int tableNumber) {
        Visit visit = cafeService.getTable(tableNumber).getCurrentVisit();
        Instant now = Instant.now();
        if (now.isBefore(visit.getStartTime())) {
            throw new IllegalStateException("Проверьте системное время перед завершением посещения");
        }
        BigDecimal payment = paymentService.calculatePayment(visit, now);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        styleDialog(alert);
        alert.setTitle("Завершение посещения");
        alert.setHeaderText("Освободить столик №" + tableNumber + "?");
        alert.setContentText("Текущая стоимость: " + formatMoney(payment)
                + "\nИтоговая сумма будет рассчитана при подтверждении.");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Visit completed = cafeService.finishVisit(tableNumber);
            BigDecimal finalPayment = paymentService.calculatePayment(completed, completed.getEndTime());
            updateInterface();
            showFinalPayment(tableNumber, finalPayment);
        }
    }

    /**
     * Показывает итоговую стоимость завершённого посещения.
     * @param tableNumber номер столика
     * @param payment итоговая стоимость
     */
    private void showFinalPayment(int tableNumber, BigDecimal payment) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        styleDialog(alert);
        alert.setTitle("Посещение завершено");
        alert.setHeaderText("Столик №" + tableNumber + " освобождён");
        alert.setContentText("Итого к оплате: " + formatMoney(payment));
        alert.showAndWait();
    }

    /**
     * Запускает обновление интерфейса каждую секунду.
     */
    private void startTimer() {
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> updateInterface()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    /**
     * Останавливает обновление интерфейса.
     */
    public void stopTimer() {
        if (timeline != null) {
            timeline.stop();
        }
    }

    /**
     * Обновляет текущие показатели и карточки.
     */
    private void updateInterface() {
        Instant currentTime = Instant.now();
        BigDecimal totalPayment = BigDecimal.ZERO;
        boolean invalidTime = false;
        for (CafeTable table : cafeService.getTables()) {
            if (table.isOccupied() && currentTime.isBefore(table.getCurrentVisit().getStartTime())) {
                displayInvalidTime(tableCards.get(table.getNumber()));
                invalidTime = true;
            } else {
                totalPayment = totalPayment.add(updateTableCard(table, currentTime));
            }
        }
        if (invalidTime && !clockWarning) {
            logger.warn("Системное время раньше начала активного посещения");
        }
        clockWarning = invalidTime;
        freeTablesLabel.setText(cafeService.getFreeTableCount() + " из " + cafeService.getTables().size());
        totalPaymentLabel.setText(invalidTime ? "Ошибка времени" : formatMoney(totalPayment));
        rateLabel.setText(formatMoney(cafeService.getRatePerMinute()) + " / мин");
    }

    /**
     * Отображает ошибку времени, не изменяя данные посещения.
     * @param card карточка занятого столика
     */
    private void displayInvalidTime(TableCard card) {
        displayOccupiedTable(card, 0, BigDecimal.ZERO);
        card.timer().setText("—");
        card.payment().setText("Проверьте часы");
    }

    /**
     * Обновляет карточку и возвращает текущую стоимость посещения.
     * @param table столик
     * @param currentTime текущий момент
     * @return стоимость активного посещения
     */
    private BigDecimal updateTableCard(CafeTable table, Instant currentTime) {
        TableCard card = tableCards.get(table.getNumber());
        if (!table.isOccupied()) {
            displayFreeTable(card);
            return BigDecimal.ZERO;
        }
        Visit visit = table.getCurrentVisit();
        long seconds = paymentService.calculateDuration(visit, currentTime).getSeconds();
        BigDecimal payment = paymentService.calculatePayment(visit, currentTime);
        displayOccupiedTable(card, seconds, payment);
        return payment;
    }

    /**
     * Отображает состояние свободного столика.
     * @param card карточка свободного столика
     */
    private void displayFreeTable(TableCard card) {
        card.status().setText("● Свободен");
        card.status().getStyleClass().setAll("label", "status-free");
        card.timer().setText("00:00:00");
        card.payment().setText("0,00 ₽");
        card.button().setText("Разместить гостей");
        card.button().getStyleClass().setAll("button", "action-button");
        card.container().getStyleClass().remove("table-occupied");
    }

    /**
     * Отображает состояние занятого столика.
     * @param card карточка занятого столика
     * @param seconds продолжительность
     * @param payment текущая стоимость
     */
    private void displayOccupiedTable(TableCard card, long seconds, BigDecimal payment) {
        card.status().setText("● Занят");
        card.status().getStyleClass().setAll("label", "status-occupied");
        card.timer().setText(formatTime(seconds));
        card.payment().setText(formatMoney(payment));
        card.button().setText("Освободить столик");
        card.button().getStyleClass().setAll("button", "release-button");
        if (!card.container().getStyleClass().contains("table-occupied")) {
            card.container().getStyleClass().add("table-occupied");
        }
    }

    /**
     * Открывает страницу столиков.
     */
    @FXML
    private void openTables() {
        mainPane.setCenter(tablesPage);
        updateNavigation(tablesButton);
        updateInterface();
    }

    /**
     * Открывает историю завершённых посещений.
     */
    @FXML
    private void openHistory() {
        try {
            mainPane.setCenter(new HistoryController(cafeService).createView());
            updateNavigation(historyButton);
        } catch (RuntimeException e) {
            logger.error("Ошибка открытия истории посещений", e);
            showError("Не удалось открыть историю посещений");
        }
    }

    /**
     * Открывает архивную статистику.
     */
    @FXML
    private void openStatistics() {
        try {
            mainPane.setCenter(new StatisticsController(cafeService).createView());
            updateNavigation(statisticsButton);
        } catch (RuntimeException e) {
            logger.error("Ошибка открытия статистики", e);
            showError("Не удалось открыть статистику");
        }
    }

    /**
     * Выделяет активный пункт меню.
     * @param activeButton активная кнопка меню
     */
    private void updateNavigation(Button activeButton) {
        tablesButton.getStyleClass().setAll("button", "nav-button");
        historyButton.getStyleClass().setAll("button", "nav-button");
        statisticsButton.getStyleClass().setAll("button", "nav-button");
        activeButton.getStyleClass().setAll("button", "nav-active");
    }

    /**
     * Открывает окно настройки тарифа.
     */
    @FXML
    private void openSettings() {
        createSettingsDialog().showAndWait().ifPresent(this::saveRate);
    }

    /**
     * Создаёт диалог изменения тарифа.
     * @return настроенное диалоговое окно
     */
    private Dialog<BigDecimal> createSettingsDialog() {
        Dialog<BigDecimal> dialog = new Dialog<>();
        styleDialog(dialog);
        dialog.setTitle("Настройки");
        dialog.setHeaderText("Тарификация посещений");
        ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(saveButton, cancelButton);
        pane.setPrefWidth(460);
        TextField rateField = new TextField(cafeService.getRatePerMinute().toPlainString().replace('.', ','));
        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("validation-error");
        pane.setContent(createSettingsContent(rateField, errorLabel));
        configureRateValidation(dialog, saveButton, rateField, errorLabel);
        return dialog;
    }

    /**
     * Подключает проверку тарифа перед закрытием диалога.
     * @param dialog окно настроек
     * @param saveButton кнопка сохранения
     * @param rateField поле ввода
     * @param errorLabel сообщение об ошибке
     */
    private void configureRateValidation(Dialog<BigDecimal> dialog, ButtonType saveButton,
                                         TextField rateField, Label errorLabel) {
        dialog.getDialogPane().lookupButton(saveButton).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                parseRate(rateField.getText());
            } catch (IllegalArgumentException e) {
                errorLabel.setText(e.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == saveButton ? parseRate(rateField.getText()) : null);
    }

    /**
     * Сохраняет тариф и обновляет интерфейс.
     * @param rate новый тариф
     */
    private void saveRate(BigDecimal rate) {
        try {
            cafeService.setRatePerMinute(rate);
            updateInterface();
        } catch (RuntimeException e) {
            logger.error("Ошибка сохранения тарифа", e);
            showError(e.getMessage());
        }
    }

    /**
     * Создаёт содержимое окна настроек.
     * @param rateField поле ввода
     * @param errorLabel сообщение об ошибке
     * @return содержимое настроек
     */
    private VBox createSettingsContent(TextField rateField, Label errorLabel) {
        Label title = new Label("Стоимость одной минуты, ₽");
        rateField.setPromptText("Например, 3,50");
        Label hint = createLabel("Новый тариф применяется только к новым посещениям. "
                + "Для занятых столиков сохраняется прежний тариф.", "settings-hint");
        hint.setWrapText(true);
        Label rule = createLabel("Оплата начисляется за полные минуты.", "subtitle");
        rule.setWrapText(true);
        VBox content = new VBox(14, title, rateField, hint, rule, errorLabel);
        content.getStyleClass().add("settings-content");
        return content;
    }

    /**
     * Проверяет и преобразует введённый тариф.
     * @param text введённое значение
     * @return проверенный тариф
     */
    private BigDecimal parseRate(String text) {
        String normalized = text.trim().replace(',', '.');
        if (!normalized.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Введите число с точностью до копеек");
        }
        BigDecimal rate = new BigDecimal(normalized);
        if (rate.signum() <= 0) {
            throw new IllegalArgumentException("Тариф должен быть больше нуля");
        }
        return rate.setScale(2);
    }

    /**
     * Применяет общий стиль к диалоговому окну.
     * @param dialog диалоговое окно
     */
    private void styleDialog(Dialog<?> dialog) {
        dialog.initOwner(mainPane.getScene().getWindow());
        dialog.getDialogPane().getStylesheets().addAll(mainPane.getStylesheets());
    }

    /**
     * Показывает сообщение об ошибке.
     * @param message описание ошибки
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        styleDialog(alert);
        alert.setTitle("Ошибка");
        alert.setHeaderText("Не удалось выполнить операцию");
        alert.setContentText(message == null ? "Произошла непредвиденная ошибка" : message);
        alert.showAndWait();
    }

    /**
     * Графические элементы карточки.
     * @param container контейнер
     * @param status состояние
     * @param timer время
     * @param payment стоимость
     * @param button кнопка
     */
    private record TableCard(VBox container, Label status, Label timer, Label payment, Button button) { }
}
