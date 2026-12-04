package ru.nightpiter;

import javafx.application.Application;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Точка входа в приложение NightPiter.
 */
public class Main {

    private static final Logger logger =
            LogManager.getLogger(Main.class);

    /**
     * Запускает графическое приложение.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        logger.info("Запуск приложения NightPiter");

        Application.launch(
                NightPiterApplication.class, args
        );
    }
}
