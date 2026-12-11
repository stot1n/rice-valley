package ru.ricevalley;

import java.util.function.ToIntFunction;

/** Показатели, доступные в статистике и на графиках. */
enum Metric {
    WATER("Вода", Game.Stats::water), RICE("Рис на складе", Game.Stats::rice),
    FARMERS("Крестьяне", Game.Stats::farmers), HOUSES("Дома", Game.Stats::houses),
    LAND("Участки", Game.Stats::land), CROP("Рис на полях", Game.Stats::crop),
    IRRIGATION("Полив на завтра", Game.Stats::irrigation);

    final String label;
    final ToIntFunction<Game.Stats> read;

    /** Связывает подпись показателя с функцией чтения из снимка. */
    Metric(String label, ToIntFunction<Game.Stats> read) {
        this.label = label;
        this.read = read;
    }

    /** Возвращает подпись показателя для выпадающего списка. */
    @Override
    public String toString() {
        return label;
    }
}
