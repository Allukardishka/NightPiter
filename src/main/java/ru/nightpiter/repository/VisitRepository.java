
package ru.nightpiter.repository;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.nightpiter.exception.DatabaseException;
import ru.nightpiter.model.Visit;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Обеспечивает хранение посещений в базе данных.
 */
public class VisitRepository {

    private static final Logger logger =
            LogManager.getLogger(VisitRepository.class);

    private final DatabaseManager databaseManager;

    /**
     * Создаёт репозиторий посещений.
     *
     * @param databaseManager менеджер базы данных
     */
    public VisitRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Сохраняет новое посещение.
     *
     * @param visit новое посещение
     */
    public void save(Visit visit) {
        String sql = """
                INSERT INTO visits(
                    table_number, start_time, rate_per_minute
                )
                VALUES (?, ?, ?)
                """;

        try (Connection connection =
                     databaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, visit.getTableNumber());
            statement.setString(2,
                    visit.getStartTime().toString());
            statement.setString(3,
                    visit.getRatePerMinute().toPlainString());

            statement.executeUpdate();

        } catch (SQLException e) {
            logger.error("Ошибка сохранения посещения", e);

            throw new DatabaseException(
                    "Не удалось сохранить посещение", e);
        }
    }

    /**
     * Сохраняет время завершения активного посещения.
     *
     * @param tableNumber номер столика
     * @param endTime время завершения
     */
    public void complete(int tableNumber, Instant endTime) {
        String sql = """
                UPDATE visits
                SET end_time = ?
                WHERE table_number = ?
                    AND end_time IS NULL
                """;

        try (Connection connection =
                     databaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, endTime.toString());
            statement.setInt(2, tableNumber);

            if (statement.executeUpdate() != 1) {
                throw new SQLException(
                        "Активное посещение не найдено");
            }

        } catch (SQLException e) {
            logger.error("Ошибка завершения посещения", e);

            throw new DatabaseException(
                    "Не удалось завершить посещение", e);
        }
    }

    /**
     * Загружает все сохранённые посещения.
     *
     * @return список посещений
     */
    public List<Visit> findAll() {
        String sql = """
                SELECT table_number, start_time,
                       end_time, rate_per_minute
                FROM visits
                ORDER BY id
                """;

        List<Visit> visits = new ArrayList<>();

        try (Connection connection =
                     databaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                visits.add(readVisit(resultSet));
            }

            return visits;

        } catch (SQLException | RuntimeException e) {
            logger.error("Ошибка загрузки посещений", e);

            throw new DatabaseException(
                    "Не удалось загрузить посещения", e);
        }
    }

    /**
     * Преобразует строку базы данных в объект посещения.
     *
     * @param resultSet результат SQL-запроса
     * @return восстановленное посещение
     * @throws SQLException при ошибке чтения данных
     */
    private Visit readVisit(ResultSet resultSet)
            throws SQLException {

        Visit visit = new Visit(
                resultSet.getInt("table_number"),
                Instant.parse(
                        resultSet.getString("start_time")),
                new BigDecimal(
                        resultSet.getString("rate_per_minute"))
        );

        String endTime = resultSet.getString("end_time");

        if (endTime != null) {
            visit.complete(Instant.parse(endTime));
        }

        return visit;
    }
}
