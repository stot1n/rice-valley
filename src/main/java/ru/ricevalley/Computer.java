package ru.ricevalley;

import java.util.Comparator;
import java.util.stream.IntStream;

/** Соперник выбирает разрешённый приказ по фиксированным приоритетам. */
final class Computer {
    /** Закрывает создание экземпляров алгоритма. */
    private Computer() {}

    /** Выбирает следующий приказ на основании карты и запасов компьютера. */
    static Move selectMove(Game game) {
        Game.Stats stats = game.getStats(Side.COMPUTER);
        if (stats.land() < 6 && stats.houses() < 2
                && isAllowed(game, Move.of(Move.Kind.BUILD))) {
            return Move.of(Move.Kind.BUILD);
        }
        Move settlement = findCheapestTerritory(game);
        if (settlement != null) {
            return settlement;
        }
        if (stats.houses() < 2 && isAllowed(game, Move.of(Move.Kind.BUILD))) {
            return Move.of(Move.Kind.BUILD);
        }
        if (stats.rice() < Game.SETTLEMENT_RICE && stats.irrigation() == 0
                && isAllowed(game, Move.of(Move.Kind.IRRIGATE))) {
            return Move.of(Move.Kind.IRRIGATE);
        }
        return Move.of(Move.Kind.WATER);
    }

    /** Ищет допустимую клетку с минимальным порогом и разрешает равенство по координатам. */
    private static Move findCheapestTerritory(Game game) {
        Comparator<Move> byCostAndPosition =
            Comparator.comparingInt((Move move) -> game.getSettlementRequirement(move.row(), move.column()))
                .thenComparingInt(Move::row)
                .thenComparingInt(Move::column);
        return IntStream.range(0, Game.SIZE * Game.SIZE)
            .mapToObj(i -> new Move(Move.Kind.SETTLE, i / Game.SIZE, i % Game.SIZE))
            .filter(move -> isAllowed(game, move))
            .min(byCostAndPosition)
            .orElse(null);
    }

    /** Проверяет приказ соперника по общим правилам игры. */
    private static boolean isAllowed(Game game, Move move) {
        return game.validationMessage(Side.COMPUTER, move).isEmpty();
    }
}
