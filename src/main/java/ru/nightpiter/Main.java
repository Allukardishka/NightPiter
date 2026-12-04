
package ru.nightpiter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Точка входа в приложение NightPiter.
 */
public class Main {

    private static final Logger logger =
            LogManager.getLogger(Main.class);

    /**
     * Запускает приложение.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        logger.info("Приложение NightPiter запущено");
    }
}
