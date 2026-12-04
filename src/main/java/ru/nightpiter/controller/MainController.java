
package ru.nightpiter.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.nightpiter.model.CafeTable;
import ru.nightpiter.model.Visit;
import ru.nightpiter.service.CafeService;
import ru.nightpiter.service.PaymentService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javafx.scene.control.TextField;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.DialogPane;
import javafx.event.ActionEvent;

import javafx.scene.layout.BorderPane;

/**
 * Управляет главным окном антикафе,
 * карточками столиков и текущей статистикой.
 */
public class MainController {

    private static final Logger logger =
            LogManager.getLogger(MainController.class);

    private static final int COLUMN_COUNT = 5;

    private final CafeService cafeService =
            new CafeService();

    private final PaymentService paymentService =
            new PaymentService();

    private final Map<Integer, TableCard> tableCards =
            new HashMap<>();

    private Timeline timeline;

    @FXML
    private GridPane tablesGrid;

    @FXML
    private Label freeTablesLabel;

    @FXML
    private Label totalPaymentLabel;

    @FXML
    private Label rateLabel;

    @FXML
    private BorderPane mainPane;

    @FXML
    private VBox tablesPage;

    @FXML
    private Button tablesButton;

    @FXML
    private Button historyButton;

    @FXML
    private Button statisticsButton;

    /**
     * Инициализирует главное окно приложения.
     */
    @FXML
    private void initialize() {
        displayTables();
        updateInterface();
        startTimer();
    }

    /**
     * Создаёт карточки всех столиков.
     */
    private void displayTables() {
        for (CafeTable table : cafeService.getTables()) {
            int number = table.getNumber();
            int column = (number - 1) % COLUMN_COUNT;
            int row = (number - 1) / COLUMN_COUNT;

            TableCard card = createTableCard(number);

            tableCards.put(number, card);
            tablesGrid.add(card.container(), column, row);
        }
    }

    /**
     * Создаёт карточку указанного столика.
     *
     * @param number номер столика
     * @return элементы карточки столика
     */
    private TableCard createTableCard(int number) {
        Label title = createLabel(
                "Столик " + number, "table-title");

        Label status = createLabel(
                "● Свободен", "status-free");

        Label timer = createLabel(
                "00:00:00", "table-timer");

        Label payment = createLabel(
                "0,00 ₽", "table-payment");

        Button button = new Button("Разместить гостей");

        button.getStyleClass().add("action-button");
        button.setMaxWidth(Double.MAX_VALUE);

        button.setOnAction(
                event -> handleTableAction(number));

        VBox container = new VBox(14);
        container.setAlignment(Pos.CENTER_LEFT);
        container.getStyleClass().add("table-card");

        container.getChildren().addAll(
                title, status, timer, payment, button);

        return new TableCard(
                container, status, timer, payment, button);
    }

    /**
     * Создаёт текстовый элемент с указанным стилем.
     *
     * @param text отображаемый текст
     * @param styleClass название CSS-класса
     * @return созданный элемент
     */
    private Label createLabel(String text,
                              String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);

        return label;
    }

    /**
     * Обрабатывает нажатие кнопки столика.
     *
     * @param tableNumber номер столика
     */
    private void handleTableAction(int tableNumber) {
        try {
            CafeTable table =
                    cafeService.getTable(tableNumber);

            if (table.isOccupied()) {
                confirmFinishVisit(tableNumber);
            } else {
                cafeService.startVisit(tableNumber);
            }

            updateInterface();

        } catch (Exception e) {
            logger.error(
                    "Ошибка при работе со столиком №{}",
                    tableNumber, e);

            showError(e.getMessage());
        }
    }

    /**
     * Запрашивает подтверждение завершения посещения.
     *
     * @param tableNumber номер столика
     */
    private void confirmFinishVisit(int tableNumber) {
        Visit visit = cafeService
                .getTable(tableNumber)
                .getCurrentVisit();

        BigDecimal payment =
                paymentService.calculatePayment(
                        visit, Instant.now());

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION);

        alert.setTitle("Завершение посещения");

        alert.setHeaderText(
                "Освободить столик №" + tableNumber + "?");

        alert.setContentText(
                "Текущая стоимость: "
                        + formatMoney(payment)
                        + "\nИтоговая сумма будет рассчитана "
                        + "при подтверждении.");

        if (alert.showAndWait()
                .orElse(ButtonType.CANCEL)
                == ButtonType.OK) {

            Visit completed =
                    cafeService.finishVisit(tableNumber);

            BigDecimal finalPayment =
                    paymentService.calculatePayment(
                            completed,
                            completed.getEndTime());

            updateInterface();
            showFinalPayment(tableNumber, finalPayment);
        }
    }

    /**
     * Отображает итоговую стоимость посещения.
     *
     * @param tableNumber номер столика
     * @param payment итоговая стоимость
     */
    private void showFinalPayment(int tableNumber,
                                  BigDecimal payment) {
        Alert alert = new Alert(
                Alert.AlertType.INFORMATION);

        alert.setTitle("Посещение завершено");

        alert.setHeaderText(
                "Столик №" + tableNumber + " освобождён");

        alert.setContentText(
                "Итого к оплате: " + formatMoney(payment));

        alert.showAndWait();
    }

    /**
     * Запускает обновление интерфейса каждую секунду.
     */
    private void startTimer() {
        timeline = new Timeline(
                new KeyFrame(
                        Duration.seconds(1),
                        event -> updateInterface()));

        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    /**
     * Обновляет карточки столиков и текущую статистику.
     */
    private void updateInterface() {
        Instant currentTime = Instant.now();

        BigDecimal totalPayment = BigDecimal.ZERO;

        for (CafeTable table : cafeService.getTables()) {
            totalPayment = totalPayment.add(
                    updateTableCard(table, currentTime));
        }

        freeTablesLabel.setText(
                cafeService.getFreeTableCount()
                        + " из "
                        + cafeService.getTables().size());

        totalPaymentLabel.setText(
                formatMoney(totalPayment));

        rateLabel.setText(
                formatMoney(cafeService.getRatePerMinute())
                        + " / мин");
    }

    /**
     * Обновляет состояние отдельной карточки.
     *
     * @param table столик антикафе
     * @param currentTime текущий момент времени
     * @return текущая стоимость посещения
     */
    private BigDecimal updateTableCard(
            CafeTable table, Instant currentTime) {

        TableCard card =
                tableCards.get(table.getNumber());

        if (!table.isOccupied()) {
            displayFreeTable(card);
            return BigDecimal.ZERO;
        }

        Visit visit = table.getCurrentVisit();

        long seconds = paymentService
                .calculateDuration(visit, currentTime)
                .getSeconds();

        BigDecimal payment =
                paymentService.calculatePayment(
                        visit, currentTime);

        displayOccupiedTable(card, seconds, payment);

        return payment;
    }

    /**
     * Отображает свободный столик.
     *
     * @param card карточка столика
     */
    private void displayFreeTable(TableCard card) {
        card.status().setText("● Свободен");

        card.status().getStyleClass()
                .setAll("label", "status-free");

        card.timer().setText("00:00:00");
        card.payment().setText("0,00 ₽");
        card.button().setText("Разместить гостей");

        card.button().getStyleClass()
                .setAll("button", "action-button");

        card.container().getStyleClass()
                .remove("table-occupied");
    }

    /**
     * Отображает занятый столик.
     *
     * @param card карточка столика
     * @param seconds продолжительность в секундах
     * @param payment текущая стоимость
     */
    private void displayOccupiedTable(
            TableCard card,
            long seconds,
            BigDecimal payment) {

        card.status().setText("● Занят");

        card.status().getStyleClass()
                .setAll("label", "status-occupied");

        card.timer().setText(formatTime(seconds));

        card.payment().setText(formatMoney(payment));

        card.button().setText("Освободить столик");

        card.button().getStyleClass()
                .setAll("button", "release-button");

        if (!card.container().getStyleClass()
                .contains("table-occupied")) {

            card.container().getStyleClass()
                    .add("table-occupied");
        }
    }

    /**
     * Преобразует секунды в формат ЧЧ:ММ:СС.
     *
     * @param seconds продолжительность в секундах
     * @return отформатированное время
     */
    private String formatTime(long seconds) {
        long hours = seconds / 3600;
        long minutes = seconds % 3600 / 60;
        long remainingSeconds = seconds % 60;

        return String.format(
                Locale.ROOT, "%02d:%02d:%02d",
                hours, minutes, remainingSeconds);
    }

    /**
     * Форматирует денежную сумму.
     *
     * @param amount денежная сумма
     * @return сумма в рублях и копейках
     */
    private String formatMoney(BigDecimal amount) {
        return amount
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString()
                .replace('.', ',') + " ₽";
    }

    /**
     * Отображает сообщение об ошибке.
     *
     * @param message описание ошибки
     */

    /**
     * Открывает окно настройки стоимости минуты.
     */


    /**
     * Открывает страницу управления столиками.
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


    /**
     * Открывает страницу архивной статистики.
     */
    @FXML
    private void openStatistics() {
        try {
            StatisticsController controller =
                    new StatisticsController(cafeService);

            mainPane.setCenter(controller.createView());

            updateNavigation(statisticsButton);

        } catch (RuntimeException e) {
            logger.error(
                    "Ошибка открытия статистики", e);

            showError("Не удалось открыть статистику");
        }
    }

    @FXML
    private void openHistory() {
        try {
            HistoryController historyController =
                    new HistoryController(cafeService);

            mainPane.setCenter(
                    historyController.createView());

            updateNavigation(historyButton);

        } catch (RuntimeException e) {
            logger.error(
                    "Ошибка открытия истории посещений", e);

            showError("Не удалось открыть историю посещений");
        }
    }

    /**
     * Обновляет выделение активного пункта меню.
     *
     * @param activeButton активная кнопка
     */

    /**
     * Обновляет выделение активного пункта меню.
     *
     * @param activeButton активная кнопка
     */
    private void updateNavigation(Button activeButton) {
        tablesButton.getStyleClass()
                .setAll("button", "nav-button");

        historyButton.getStyleClass()
                .setAll("button", "nav-button");

        statisticsButton.getStyleClass()
                .setAll("button", "nav-button");

        activeButton.getStyleClass()
                .setAll("button", "nav-active");
    }


    @FXML
    private void openSettings() {
        Dialog<BigDecimal> dialog = new Dialog<>();

        dialog.setTitle("Настройки");
        dialog.setHeaderText("Тарификация посещений");
        dialog.initOwner(mainPane.getScene().getWindow());

        ButtonType saveButton = new ButtonType(
                "Сохранить",
                ButtonBar.ButtonData.OK_DONE);

        ButtonType cancelButton = new ButtonType(
                "Отмена",
                ButtonBar.ButtonData.CANCEL_CLOSE);

        DialogPane pane = dialog.getDialogPane();

        pane.getButtonTypes().addAll(
                saveButton, cancelButton);

        pane.setPrefWidth(460);
        pane.getStylesheets().addAll(
                mainPane.getStylesheets());

        TextField rateField = new TextField(
                cafeService.getRatePerMinute()
                        .toPlainString()
                        .replace('.', ','));

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("validation-error");

        pane.setContent(
                createSettingsContent(rateField, errorLabel));

        pane.lookupButton(saveButton).addEventFilter(
                ActionEvent.ACTION,
                event -> {
                    try {
                        parseRate(rateField.getText());
                    } catch (IllegalArgumentException e) {
                        errorLabel.setText(e.getMessage());
                        event.consume();
                    }
                });

        dialog.setResultConverter(button ->
                button == saveButton
                        ? parseRate(rateField.getText())
                        : null);

        dialog.showAndWait().ifPresent(rate -> {
            try {
                cafeService.setRatePerMinute(rate);
                updateInterface();
            } catch (RuntimeException e) {
                logger.error("Ошибка сохранения тарифа", e);
                showError(e.getMessage());
            }
        });
    }

    /**
     * Создаёт содержимое окна настроек.
     *
     * @param rateField поле ввода тарифа
     * @param errorLabel сообщение об ошибке
     * @return контейнер элементов настроек
     */
    private VBox createSettingsContent(
            TextField rateField, Label errorLabel) {

        Label title = new Label(
                "Стоимость одной минуты, ₽");

        rateField.setPromptText("Например, 3,50");

        Label hint = new Label(
                "Новый тариф применяется только "
                        + "к новым посещениям. "
                        + "Для занятых столиков "
                        + "сохраняется прежний тариф.");

        hint.setWrapText(true);
        hint.getStyleClass().add("settings-hint");

        Label rule = new Label(
                "Оплата начисляется за полные минуты.");

        rule.setWrapText(true);
        rule.getStyleClass().add("subtitle");

        VBox content = new VBox(
                14, title, rateField,
                hint, rule, errorLabel);

        content.getStyleClass().add("settings-content");

        return content;
    }

    /**
     * Проверяет введённый тариф и преобразует
     * его в денежное значение.
     *
     * @param text введённое пользователем значение
     * @return проверенный тариф
     * @throws IllegalArgumentException при неверном вводе
     */
    private BigDecimal parseRate(String text) {
        String normalized = text.trim().replace(',', '.');

        if (!normalized.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException(
                    "Введите число с точностью до копеек");
        }

        BigDecimal rate = new BigDecimal(normalized);

        if (rate.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Тариф должен быть больше нуля");
        }

        return rate.setScale(2);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("Ошибка");
        alert.setHeaderText(
                "Не удалось выполнить операцию");

        alert.setContentText(
                message == null
                        ? "Произошла непредвиденная ошибка"
                        : message);

        alert.showAndWait();
    }

    /**
     * Объединяет графические элементы карточки столика.
     *
     * @param container контейнер карточки
     * @param status индикатор состояния
     * @param timer индикатор времени
     * @param payment стоимость посещения
     * @param button кнопка управления
     */
    private record TableCard(
            VBox container,
            Label status,
            Label timer,
            Label payment,
            Button button) {
    }
}
