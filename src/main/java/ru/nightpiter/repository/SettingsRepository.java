
package ru.nightpiter.repository;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.exception.DatabaseException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Обеспечивает хранение настроек приложения.
 */
public class SettingsRepository {

    private static final Logger logger =
            LogManager.getLogger(SettingsRepository.class);

    private final DatabaseManager databaseManager;

    /**
     * Создаёт репозиторий настроек.
     *
     * @param databaseManager менеджер базы данных
     */
    public SettingsRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Загружает действующий тариф.
     *
     * @return стоимость одной минуты
     */
    public BigDecimal loadRate() {
        String sql = """
                SELECT value FROM settings
                WHERE key = 'rate_per_minute'
                """;

        try (Connection connection =
                     databaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                BigDecimal rate = new BigDecimal(
                        resultSet.getString("value"));

                if (rate.signum() <= 0
                        || rate.stripTrailingZeros().scale() > 2) {
                    throw new IllegalArgumentException(
                            "Некорректный сохранённый тариф");
                }

                return rate;
            }

            throw new SQLException("Тариф не найден");

        } catch (SQLException | RuntimeException e) {
            logger.error("Ошибка загрузки тарифа", e);

            throw new DatabaseException(
                    "Не удалось загрузить тариф", e);
        }
    }

    /**
     * Сохраняет новый тариф.
     *
     * @param rate стоимость одной минуты
     */
    public void saveRate(BigDecimal rate) {
        String sql = """
                INSERT INTO settings(key, value)
                VALUES ('rate_per_minute', ?)
                ON CONFLICT(key)
                DO UPDATE SET value = excluded.value
                """;

        try (Connection connection =
                     databaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, rate.toPlainString());
            statement.executeUpdate();

        } catch (SQLException e) {
            logger.error("Ошибка сохранения тарифа", e);

            throw new DatabaseException(
                    "Не удалось сохранить тариф", e);
        }
    }
}
