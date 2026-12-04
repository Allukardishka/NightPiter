package ru.nightpiter;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Главный класс графического приложения NightPiter.
 * Отвечает за создание и отображение основного окна.
 */
public class NightPiterApplication extends Application {

    private static final Logger logger =
            LogManager.getLogger(NightPiterApplication.class);

    /**
     * Загружает интерфейс и отображает главное окно.
     *
     * @param stage основное окно приложения
     * @throws Exception при ошибке загрузки интерфейса
     */
    @Override
    public void start(Stage stage) throws Exception {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/main-view.fxml")
            );

            Scene scene = new Scene(loader.load(), 1200, 800);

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

    /**
     * Выполняется при завершении работы приложения.
     */
    @Override
    public void stop() {
        logger.info("Приложение NightPiter закрыто");
    }
}
