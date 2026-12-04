package ru.nightpiter;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.controller.MainController;

/** Управляет жизненным циклом графического приложения. */
public class NightPiterApplication extends Application {
    private static final Logger logger = LogManager.getLogger(NightPiterApplication.class);
    private MainController controller;

    /** Загружает главное окно.
     * @param stage основное окно
     * @throws Exception при ошибке загрузки */
    @Override
    public void start(Stage stage) throws Exception {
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
            throw e;
        }
    }

    /** Останавливает обновление интерфейса при закрытии. */
    @Override
    public void stop() {
        if (controller != null) {
            controller.stopTimer();
        }
        logger.info("Приложение NightPiter закрыто");
    }
}
