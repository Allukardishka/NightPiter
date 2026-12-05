package ru.nightpiter.model;

/**
 * Представляет столик антикафе и его текущее состояние.
 */
public class CafeTable {

    /**
     * Количество столиков по техническому заданию.
     */
    public static final int TABLE_COUNT = 10;

    private final int number;
    private Visit currentVisit;

    /**
     * Создаёт столик с указанным номером.
     *
     * @param number номер столика
     */
    public CafeTable(int number) {
        if (number < 1 || number > TABLE_COUNT) {
            throw new IllegalArgumentException(
                    "Номер столика должен быть от 1 до " + TABLE_COUNT
            );
        }

        this.number = number;
    }

    /**
     * Возвращает номер столика.
     *
     * @return номер столика
     */
    public int getNumber() {
        return number;
    }

    /**
     * Проверяет, занят ли столик.
     *
     * @return true, если столик занят
     */
    public boolean isOccupied() {
        return currentVisit != null;
    }

    /**
     * Возвращает текущее посещение.
     *
     * @return посещение или null, если столик свободен
     */
    public Visit getCurrentVisit() {
        return currentVisit;
    }

    /**
     * Закрепляет посещение за столиком.
     *
     * @param visit новое посещение
     */
    public void occupy(Visit visit) {
        if (isOccupied()) {
            throw new IllegalStateException("Столик уже занят");
        }

        if (visit == null || visit.isCompleted()
                || visit.getTableNumber() != number) {
            throw new IllegalArgumentException(
                    "Некорректное посещение"
            );
        }

        currentVisit = visit;
    }

    /**
     * Освобождает столик после завершения посещения.
     */
    public void release() {
        if (!isOccupied()) {
            throw new IllegalStateException("Столик уже свободен");
        }

        if (!currentVisit.isCompleted()) {
            throw new IllegalStateException(
                    "Посещение ещё не завершено"
            );
        }

        currentVisit = null;
    }
}
