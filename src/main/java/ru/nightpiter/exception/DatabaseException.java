
package ru.nightpiter.exception;

/**
 * Представляет ошибку при работе с базой данных.
 */
public class DatabaseException extends RuntimeException {

    /**
     * Создаёт исключение с описанием и причиной ошибки.
     *
     * @param message описание ошибки
     * @param cause причина возникновения ошибки
     */
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
