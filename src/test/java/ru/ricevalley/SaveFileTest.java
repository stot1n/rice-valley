package ru.ricevalley;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверки формата сохранения и продолжения игры после загрузки. */
class SaveFileTest {
    @TempDir
    Path directory;

    /** Сравнивает карту, ход, историю и отложенный полив после чтения. */
    @Test
    void roundTripPreservesStateAndNextTurn() throws IOException {
        Path path = directory.resolve("game.rice");
        Game original = new Game();
        original.executeTurn(new Move(Move.Kind.SETTLE, 4, 3));
        original.executeTurn(Move.of(Move.Kind.IRRIGATE));
        SaveFile.save(path, original);

        Game restored = SaveFile.load(path);
        assertEquals(original.history(), restored.history());
        for (int row = 0; row < Game.SIZE; row++) {
            for (int column = 0; column < Game.SIZE; column++) {
                assertEquals(original.getOwner(row, column), restored.getOwner(row, column));
            }
        }
        Move next = Move.of(Move.Kind.WATER);
        assertEquals(original.executeTurn(next), restored.executeTurn(next));
        assertEquals(original.history(), restored.history());
    }

    /** Проверяет обновление уже существующего сохранения. */
    @Test
    void savingAgainReplacesThePreviousSnapshot() throws IOException {
        Path path = directory.resolve("replace.rice");
        Game game = new Game();
        SaveFile.save(path, game);
        game.executeTurn(Move.of(Move.Kind.WATER));
        SaveFile.save(path, game);
        assertEquals(game.history(), SaveFile.load(path).history());
    }

    /** Проверяет диагностику файла, оборванного внутри истории. */
    @Test
    void rejectsTruncatedHistory() throws IOException {
        Path path = directory.resolve("short.rice");
        SaveFile.save(path, new Game());
        byte[] data = Files.readAllBytes(path);
        Files.write(path, Arrays.copyOf(data, data.length - 1));
        IOException error = assertThrows(IOException.class, () -> SaveFile.load(path));
        assertTrue(error.getMessage().contains("обрывается"));
    }

    /** Проверяет диагностику несовместимой версии формата. */
    @Test
    void rejectsUnknownVersion() throws IOException {
        Path path = directory.resolve("version.rice");
        SaveFile.save(path, new Game());
        byte[] data = Files.readAllBytes(path);
        data[7] = 2;
        Files.write(path, data);
        IOException error = assertThrows(IOException.class, () -> SaveFile.load(path));
        assertTrue(error.getMessage().contains("Версия"));
    }

    /** Проверяет, что код владельца и карта проходят независимые проверки. */
    @Test
    void rejectsInvalidOwnership() throws IOException {
        Path path = directory.resolve("owner.rice");
        SaveFile.save(path, new Game());
        byte[] data = Files.readAllBytes(path);
        data[8] = 127;
        Files.write(path, data);
        assertThrows(IOException.class, () -> SaveFile.load(path));
        data[8] = (byte) Side.NEUTRAL.ordinal();
        Files.write(path, data);
        assertThrows(IOException.class, () -> SaveFile.load(path));
    }

    /** Проверяет отказ при наличии данных после последнего снимка. */
    @Test
    void rejectsTrailingContent() throws IOException {
        Path path = directory.resolve("extra.rice");
        SaveFile.save(path, new Game());
        byte[] data = Files.readAllBytes(path);
        Files.write(path, Arrays.copyOf(data, data.length + 1));
        IOException error = assertThrows(IOException.class, () -> SaveFile.load(path));
        assertTrue(error.getMessage().contains("лишние данные"));
    }
}
