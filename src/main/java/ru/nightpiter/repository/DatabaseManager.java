
package ru.nightpiter.repository;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.exception.DatabaseException;
import static ru.nightpiter.model.CafeTable.TABLE_COUNT;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Управляет подключением и структурой базы данных SQLite.
 */
public class DatabaseManager {

    private static final Logger logger =
            LogManager.getLogger(DatabaseManager.class);

    private final String databaseUrl;

    /**
     * Создаёт менеджер рабочей базы данных.
     */
    public DatabaseManager() {
        this("jdbc:sqlite:nightpiter.db");
    }

    /**
     * Создаёт менеджер базы данных с указанным адресом.
     *
     * @param databaseUrl адрес базы данных
     */
    public DatabaseManager(String databaseUrl) {
        this.databaseUrl = databaseUrl;
    }

    /**
     * Открывает подключение к базе данных.
     *
     * @return подключение к SQLite
     * @throws SQLException при ошибке подключения
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }

    /**
     * Создаёт необходимые таблицы и начальные настройки.
     */
    public void initialize() {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            createVisitsTable(statement);
            createSettingsTable(statement);
            createActiveVisitIndex(statement);
            insertDefaultSettings(statement);

            logger.info("База данных SQLite инициализирована");

        } catch (SQLException e) {
            logger.error("Ошибка инициализации базы данных", e);

            throw new DatabaseException(
                    "Не удалось открыть базу данных", e);
        }
    }

    /**
     * Создаёт таблицу посещений.
     *
     * @param statement объект выполнения SQL-запросов
     * @throws SQLException при ошибке выполнения запроса
     */
    private void createVisitsTable(Statement statement)
            throws SQLException {

        statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS visits (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    table_number INTEGER NOT NULL
                        CHECK (table_number BETWEEN 1 AND %d),
                    start_time TEXT NOT NULL,
                    end_time TEXT,
                    rate_per_minute TEXT NOT NULL
                )
                """.formatted(TABLE_COUNT));
    }

    /**
     * Создаёт таблицу настроек приложения.
     *
     * @param statement объект выполнения SQL-запросов
     * @throws SQLException при ошибке выполнения запроса
     */
    private void createSettingsTable(Statement statement)
            throws SQLException {

        statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS settings (
                    key TEXT PRIMARY KEY,
                    value TEXT NOT NULL
                )
                """);
    }

    /**
     * Запрещает несколько активных посещений
     * для одного столика.
     *
     * @param statement объект выполнения SQL-запросов
     * @throws SQLException при ошибке создания индекса
     */
    private void createActiveVisitIndex(Statement statement)
            throws SQLException {

        statement.executeUpdate("""
                CREATE UNIQUE INDEX IF NOT EXISTS
                unique_active_visit
                ON visits(table_number)
                WHERE end_time IS NULL
                """);
    }

    /**
     * Устанавливает первоначальный тариф,
     * если он ещё отсутствует в базе данных.
     *
     * @param statement объект выполнения SQL-запросов
     * @throws SQLException при ошибке выполнения запроса
     */
    private void insertDefaultSettings(Statement statement)
            throws SQLException {

        statement.executeUpdate("""
                INSERT OR IGNORE INTO settings(key, value)
                VALUES ('rate_per_minute', '3.00')
                """);
    }
}
