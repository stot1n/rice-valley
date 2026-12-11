package ru.ricevalley;

/** Приказ на день. Координаты используются только при освоении участка. */
record Move(Kind kind, int row, int column) {
    /** Доступные виды ежедневного приказа. */
    enum Kind {
        WATER("Набрать воду"), IRRIGATE("Полить рис"),
        SETTLE("Освоить участок"), BUILD("Построить дом");

        final String label;

        /** Сохраняет подпись для интерфейса. */
        Kind(String label) {
            this.label = label;
        }
    }

    /** Создаёт приказ, для которого не требуется участок. */
    static Move of(Kind kind) {
        return new Move(kind, -1, -1);
    }
}
