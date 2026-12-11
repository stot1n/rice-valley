package ru.ricevalley;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверки правил игры без запуска JavaFX. */
class GameTest {
    /** Проверяет симметрию поля, стартовые позиции и нулевую запись. */
    @Test
    void initialStateIsSymmetric() {
        Game game = new Game();
        assertEquals(Side.COMPUTER, game.getOwner(0, 0));
        assertEquals(Side.PLAYER, game.getOwner(4, 4));
        assertEquals(game.getStats(Side.PLAYER), game.getStats(Side.COMPUTER));
        assertEquals(0, game.history().getFirst().number());
        assertEquals(1, game.history().size());
        for (int row = 0; row < Game.SIZE; row++) {
            for (int column = 0; column < Game.SIZE; column++) {
                assertEquals(game.getSettlementRequirement(row, column),
                    game.getSettlementRequirement(4 - row, 4 - column));
            }
        }
    }

    /** Проверяет отложенный эффект полива и пополнение воды. */
    @Test
    void irrigationAppliesOnTheFollowingDay() {
        Game game = new Game();
        game.executeTurn(Move.of(Move.Kind.IRRIGATE));
        assertEquals(new Game.Stats(2, 11, 4, 1, 1, 2, 1), game.getStats(Side.PLAYER));

        game.executeTurn(Move.of(Move.Kind.WATER));
        assertEquals(new Game.Stats(7, 13, 4, 1, 1, 4, 0), game.getStats(Side.PLAYER));
    }

    /** Проверяет цену дома и прирост населения в тот же день. */
    @Test
    void buildingConsumesResourcesAndAddsHousing() {
        Game game = new Game();
        game.executeTurn(Move.of(Move.Kind.BUILD));
        assertEquals(new Game.Stats(1, 3, 4, 2, 1, 2, 0), game.getStats(Side.PLAYER));
        game.executeTurn(Move.of(Move.Kind.WATER));
        assertEquals(6, game.getStats(Side.PLAYER).farmers());
    }

    /** Проверяет цену освоения, владельца и число клеток после приказа. */
    @Test
    void settlementChangesOwnershipAndRice() {
        Game game = new Game();
        game.executeTurn(new Move(Move.Kind.SETTLE, 4, 3));
        assertEquals(Side.PLAYER, game.getOwner(4, 3));
        assertEquals(new Game.Stats(5, 8, 4, 1, 2, 4, 0), game.getStats(Side.PLAYER));
    }

    /** Проверяет, что запрет дальнего освоения сохраняет день и карту. */
    @Test
    void distantSettlementLeavesStateUntouched() {
        Game game = new Game();
        var before = game.history();
        assertThrows(IllegalArgumentException.class,
            () -> game.executeTurn(new Move(Move.Kind.SETTLE, 0, 4)));
        assertEquals(before, game.history());
        assertEquals(Side.NEUTRAL, game.getOwner(0, 4));
        assertEquals(0, game.completedDays());
    }

    /** Проверяет отказ при повторном поливе без нужного запаса воды. */
    @Test
    void insufficientWaterDoesNotAdvanceDay() {
        Game game = new Game();
        game.executeTurn(Move.of(Move.Kind.IRRIGATE));
        var before = game.history();
        assertThrows(IllegalArgumentException.class,
            () -> game.executeTurn(Move.of(Move.Kind.IRRIGATE)));
        assertEquals(before, game.history());
    }

    /** Проверяет выбор первой по координатам клетки при равной стоимости. */
    @Test
    void computerBreaksSettlementTiesByCoordinates() {
        Game game = new Game();
        assertEquals(Move.Kind.BUILD, game.executeTurn(Move.of(Move.Kind.WATER)).computer().kind());
        assertEquals(new Move(Move.Kind.SETTLE, 0, 1), Computer.selectMove(game));
    }

    /** Проверяет победу компьютера и запрет дальнейших приказов. */
    @Test
    void computerWinsAtThirteenTiles() {
        Game game = new Game();
        for (int day = 0; day < 80 && !game.isFinished(); day++) {
            game.executeTurn(Move.of(Move.Kind.WATER));
        }
        assertTrue(game.isFinished());
        assertEquals(Side.COMPUTER, game.winner());
        assertEquals(13, game.getStats(Side.COMPUTER).land());
        assertThrows(IllegalArgumentException.class,
            () -> game.executeTurn(Move.of(Move.Kind.WATER)));
    }
}
