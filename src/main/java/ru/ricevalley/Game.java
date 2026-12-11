package ru.ricevalley;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Карта, правила действий и последовательность расчёта игрового дня. */
final class Game {
    static final int SIZE = 5;
    static final int TARGET = (SIZE * SIZE + 1) / 2;
    static final int WATER_GAIN = 5;
    static final int IRRIGATION_COST = 3;
    static final int HOUSE_WATER = 4;
    static final int HOUSE_RICE = 8;
    static final int SETTLEMENT_RICE = 3;
    static final int MAX_DAYS = 1000;
    private static final int[][] NEED = {
        {1, 2, 3, 4, 3},
        {2, 3, 4, 2, 4},
        {3, 4, 5, 4, 3},
        {4, 2, 4, 3, 2},
        {3, 4, 3, 2, 1}
    };

    /** Все изменяемые показатели одной стороны на конец дня. */
    record Stats(int water, int rice, int farmers, int houses, int land,
                 int crop, int irrigation) {}

    /** Снимок обоих хозяйств на конец дня. Нулевой день описывает старт. */
    record Day(int number, Stats player, Stats computer) {}

    /** Итог принятого приказа человека, включая ответ компьютера. */
    record Turn(int day, Move computer, Side winner) {}

    private final Side[][] owners = new Side[SIZE][SIZE];
    private Stats player = new Stats(5, 8, 3, 1, 1, 3, 0);
    private Stats computer = player;
    private final List<Day> history = new ArrayList<>();
    private Side winner = Side.NEUTRAL;

    /** Создаёт начальную карту и сохраняет исходные показатели в историю. */
    Game() {
        for (Side[] row : owners) {
            Arrays.fill(row, Side.NEUTRAL);
        }
        owners[0][0] = Side.COMPUTER;
        owners[SIZE - 1][SIZE - 1] = Side.PLAYER;
        history.add(new Day(0, player, computer));
    }

    /** Возвращает количество завершённых дней. */
    int completedDays() { return history.size() - 1; }

    /** Возвращает победителя или нейтральное значение. */
    Side winner() { return winner; }

    /** Определяет завершение по победе или лимиту дней. */
    boolean isFinished() { return winner != Side.NEUTRAL || completedDays() >= MAX_DAYS; }

    /** Возвращает владельца клетки по координатам от нуля. */
    Side getOwner(int row, int column) { return owners[row][column]; }

    /** Возвращает минимальное число крестьян для освоения клетки. */
    int getSettlementRequirement(int row, int column) { return NEED[row][column]; }

    /** Возвращает текущие показатели игрока или компьютера. */
    Stats getStats(Side side) { return side == Side.PLAYER ? player : computer; }

    /** Возвращает неизменяемую копию снимков, включая нулевой день. */
    List<Day> history() { return List.copyOf(history); }

    /** Возвращает причину отказа или пустую строку для допустимого приказа. */
    String validationMessage(Side side, Move move) {
        if (isFinished()) {
            return "Партия завершена. Начните новую игру или загрузите сохранение.";
        }
        Stats stats = getStats(side);
        return switch (move.kind()) {
            case WATER -> "";
            case IRRIGATE -> stats.water() >= IRRIGATION_COST ? "" : "Для полива нужно 3 ед. воды.";
            case BUILD -> stats.rice() >= HOUSE_RICE && stats.water() >= HOUSE_WATER && stats.farmers() > 1
                ? "" : "Для дома нужны 8 риса, 4 воды и минимум 2 крестьянина (один расходуется).";
            case SETTLE -> settlementValidationMessage(side, move.row(), move.column());
        };
    }

    /** Проверяет координаты, границу территории и ресурсы для освоения. */
    private String settlementValidationMessage(Side side, int row, int column) {
        if (!inside(row, column)) {
            return "Выберите участок на карте.";
        }
        if (getOwner(row, column) != Side.NEUTRAL) {
            return "Этот участок уже занят.";
        }
        if (!hasAdjacentTerritory(side, row, column)) {
            return "Нужен свободный участок рядом с вашей территорией по стороне.";
        }
        Stats stats = getStats(side);
        if (stats.farmers() < getSettlementRequirement(row, column)) {
            return "Для этого участка нужно крестьян: " + getSettlementRequirement(row, column) + ".";
        }
        return stats.rice() >= SETTLEMENT_RICE ? "" : "Для освоения нужно 3 ед. риса.";
    }

    /** Проверяет принадлежность координат полю. */
    private boolean inside(int row, int column) {
        return row >= 0 && row < SIZE && column >= 0 && column < SIZE;
    }

    /** Ищет соседнюю землю стороны по вертикали или горизонтали. */
    private boolean hasAdjacentTerritory(Side side, int row, int column) {
        return (row > 0 && getOwner(row - 1, column) == side)
            || (row + 1 < SIZE && getOwner(row + 1, column) == side)
            || (column > 0 && getOwner(row, column - 1) == side)
            || (column + 1 < SIZE && getOwner(row, column + 1) == side);
    }

    /**
     * Выполняет приказы обеих сторон, расчёт хозяйства и запись итогов дня.
     * @param move приказ игрока
     * @return завершённый день, приказ компьютера и победитель
     * @throws IllegalArgumentException если приказ недопустим в текущей партии
     */
    Turn executeTurn(Move move) {
        String error = validationMessage(Side.PLAYER, move);
        if (!error.isEmpty()) {
            throw new IllegalArgumentException(error);
        }
        int day = completedDays() + 1;
        int playerBonus = player.irrigation();
        int computerBonus = computer.irrigation();
        player = applyMove(Side.PLAYER, move);
        Move reply = Computer.selectMove(this);
        computer = applyMove(Side.COMPUTER, reply);
        player = advanceEconomy(player, playerBonus);
        computer = advanceEconomy(computer, computerBonus);
        winner = determineWinner(player, computer);
        history.add(new Day(day, player, computer));
        return new Turn(day, reply, winner);
    }

    /** Применяет предварительно проверенный приказ к стороне и при освоении меняет карту. */
    private Stats applyMove(Side side, Move move) {
        Stats stats = getStats(side);
        return switch (move.kind()) {
            case WATER -> new Stats(stats.water() + WATER_GAIN, stats.rice(), stats.farmers(),
                stats.houses(), stats.land(), stats.crop(), 0);
            case IRRIGATE -> new Stats(stats.water() - IRRIGATION_COST, stats.rice(), stats.farmers(),
                stats.houses(), stats.land(), stats.crop(), 1);
            case SETTLE -> {
                owners[move.row()][move.column()] = side;
                yield new Stats(stats.water(), stats.rice() - SETTLEMENT_RICE, stats.farmers(),
                    stats.houses(), countOwnedCells(side), stats.crop(), 0);
            }
            case BUILD -> new Stats(stats.water() - HOUSE_WATER, stats.rice() - HOUSE_RICE,
                stats.farmers() - 1, stats.houses() + 1, stats.land(), stats.crop(), 0);
        };
    }

    /** Рассчитывает население, сбор и рост риса с учётом прошлого полива. */
    private Stats advanceEconomy(Stats stats, int previousIrrigation) {
        int farmers = Math.min(stats.farmers() + stats.houses(), 4 * stats.houses());
        int harvest = Math.min(farmers, stats.crop());
        int crop = Math.min(8 * stats.land(),
            stats.crop() - harvest + stats.land() * (2 + 2 * previousIrrigation));
        return new Stats(stats.water(), stats.rice() + harvest, farmers,
            stats.houses(), stats.land(), crop, stats.irrigation());
    }

    /** Считает клетки указанного владельца. */
    private int countOwnedCells(Side side) {
        return (int) Arrays.stream(owners)
            .flatMap(Arrays::stream)
            .filter(owner -> owner == side)
            .count();
    }

    /** Определяет победителя по числу освоенных участков. */
    private Side determineWinner(Stats playerStats, Stats computerStats) {
        if (playerStats.land() >= TARGET) {
            return Side.PLAYER;
        }
        return computerStats.land() >= TARGET ? Side.COMPUTER : Side.NEUTRAL;
    }

    /**
     * Воссоздаёт состояние из карты и дневных снимков.
     * @param owners карта владельцев из файла
     * @param log последовательность дней, начиная с нулевого
     * @return проверенная партия
     * @throws IllegalArgumentException если история или карта противоречат правилам
     */
    static Game restoreFromSnapshot(Side[][] owners, List<Day> log) {
        Game game = new Game();
        if (log.isEmpty() || !log.getFirst().equals(game.history.getFirst())
                || log.size() > MAX_DAYS + 1) {
            throw new IllegalArgumentException("Некорректное начало или длина истории.");
        }
        Day previous = log.getFirst();
        for (int i = 1; i < log.size(); i++) {
            Day day = log.get(i);
            if (day.number() != i || game.determineWinner(previous.player(), previous.computer()) != Side.NEUTRAL
                    || !validStats(day.player(), previous.player())
                    || !validStats(day.computer(), previous.computer())
                    || day.player().land() + day.computer().land() > SIZE * SIZE) {
                throw new IllegalArgumentException("Некорректная запись игрового дня.");
            }
            previous = day;
        }
        for (int row = 0; row < SIZE; row++) {
            System.arraycopy(owners[row], 0, game.owners[row], 0, SIZE);
        }
        game.player = previous.player();
        game.computer = previous.computer();
        if (!game.matchesOwnershipMap(Side.PLAYER, SIZE - 1, SIZE - 1)
                || !game.matchesOwnershipMap(Side.COMPUTER, 0, 0)) {
            throw new IllegalArgumentException("Карта не соответствует истории освоения.");
        }
        game.history.clear();
        game.history.addAll(log);
        game.winner = game.determineWinner(game.player, game.computer);
        return game;
    }

    /** Сверяет число участков и их связность вокруг стартовой клетки. */
    private boolean matchesOwnershipMap(Side side, int row, int column) {
        return countOwnedCells(side) == getStats(side).land()
            && countConnectedCells(side, row, column, new boolean[SIZE][SIZE]) == getStats(side).land();
    }

    /** Обходит связанные клетки и помечает уже посещённые координаты. */
    private int countConnectedCells(Side side, int row, int column, boolean[][] visited) {
        if (!inside(row, column) || visited[row][column] || getOwner(row, column) != side) {
            return 0;
        }
        visited[row][column] = true;
        return 1 + countConnectedCells(side, row - 1, column, visited)
            + countConnectedCells(side, row + 1, column, visited)
            + countConnectedCells(side, row, column - 1, visited)
            + countConnectedCells(side, row, column + 1, visited);
    }

    /** Проверяет допустимые диапазоны при переходе между двумя днями. */
    private static boolean validStats(Stats now, Stats before) {
        return now.water() >= 0 && now.water() <= before.water() + WATER_GAIN
            && now.houses() >= before.houses() && now.houses() <= before.houses() + 1
            && now.farmers() >= 1 && now.farmers() <= 4 * now.houses()
            && now.land() >= before.land() && now.land() <= before.land() + 1
            && now.land() <= TARGET && now.crop() >= 0 && now.crop() <= 8 * now.land()
            && now.rice() >= 0 && now.rice() <= before.rice() + before.crop()
            && now.irrigation() >= 0 && now.irrigation() <= 1;
    }
}
