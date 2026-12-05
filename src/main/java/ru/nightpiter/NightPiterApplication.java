package ru.nightpiter;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.controller.MainController;

/**
 * Управляет жизненным циклом графического приложения.
 */
public class NightPiterApplication extends Application {
    private static final Logger logger = LogManager.getLogger(NightPiterApplication.class);
    private MainController controller;

    /**
     * Загружает главное окно.
     * @param stage основное окно
     */
    @Override
    public void start(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main-view.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 800);
            controller = loader.getController();
            stage.setTitle("NightPiter");
            stage.setMinWidth(1000);
            stage.setMinHeight(650);
            stage.setScene(scene);
            stage.show();
            logger.info("Главное окно приложения открыто");
        } catch (Exception e) {
            logger.error("Ошибка загрузки главного окна", e);
            showStartupError();
            Platform.exit();
        }
    }

    /**
     * Сообщает пользователю об ошибке запуска без вывода технических деталей.
     */
    private void showStartupError() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка запуска NightPiter");
        alert.setHeaderText("Не удалось открыть приложение");
        alert.setContentText("Проверьте доступность базы данных и права записи. "
                + "Подробности находятся в logs/nightpiter.log.");
        alert.showAndWait();
    }

    /**
     * Останавливает обновление интерфейса при закрытии.
     */
    @Override
    public void stop() {
        if (controller != null) {
            controller.stopTimer();
        }
        logger.info("Приложение NightPiter закрыто");
    }
}
