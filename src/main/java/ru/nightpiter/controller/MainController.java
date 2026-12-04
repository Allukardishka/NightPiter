package ru.nightpiter.controller;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/**
 * Контроллер главного окна приложения.
 * Отвечает за отображение столиков антикафе.
 */
public class MainController {

    private static final int TABLE_COUNT = 10;
    private static final int COLUMN_COUNT = 5;

    @FXML
    private GridPane tablesGrid;

    /**
     * Инициализирует интерфейс после загрузки FXML.
     */
    @FXML
    private void initialize() {
        displayTables();
    }

    /**
     * Размещает карточки столиков в рабочей области.
     */
    private void displayTables() {
        for (int number = 1; number <= TABLE_COUNT; number++) {
            int column = (number - 1) % COLUMN_COUNT;
            int row = (number - 1) / COLUMN_COUNT;

            tablesGrid.add(createTableCard(number), column, row);
        }
    }

    /**
     * Создаёт графическую карточку столика.
     *
     * @param number номер столика
     * @return карточка столика
     */
    private VBox createTableCard(int number) {
        Label title = new Label("Столик " + number);
        title.getStyleClass().add("table-title");

        Label status = new Label("● Свободен");
        status.getStyleClass().add("status-free");

        Label timer = new Label("00:00:00");
        timer.getStyleClass().add("table-timer");

        Label payment = new Label("0,00 ₽");
        payment.getStyleClass().add("table-payment");

        Button button = new Button("Разместить гостей");
        button.getStyleClass().add("action-button");
        button.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(14);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("table-card");

        card.getChildren().addAll(
                title, status, timer, payment, button
        );

        return card;
    }
}
