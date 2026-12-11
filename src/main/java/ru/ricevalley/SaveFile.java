package ru.ricevalley;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Читает и записывает файл партии формата RICE, версия 1. */
final class SaveFile {
    private static final int MAGIC = 0x52494345;
    private static final int VERSION = 1;
    private static final long MAX_BYTES = 37L + 60L * (Game.MAX_DAYS + 1);

    /** Закрывает создание экземпляров класса файловых операций. */
    private SaveFile() {}

    /**
     * Записывает состояние во временный файл и перемещает его на место сохранения.
     * @param target конечный путь к файлу
     * @param game партия с полной историей
     * @throws IOException если запись или перемещение не завершились
     */
    static void save(Path target, Game game) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path temporary = Files.createTempFile(absolute.getParent(), ".rice-", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temporary)))) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                for (int row = 0; row < Game.SIZE; row++) {
                    for (int column = 0; column < Game.SIZE; column++) {
                        out.writeByte(game.getOwner(row, column).ordinal());
                    }
                }
                List<Game.Day> history = game.history();
                out.writeInt(history.size());
                for (Game.Day day : history) {
                    out.writeInt(day.number());
                    writeStats(out, day.player());
                    writeStats(out, day.computer());
                }
            }
            try {
                Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Считывает и проверяет сохранение перед восстановлением партии.
     * @param source путь к файлу сохранения
     * @return восстановленная партия
     * @throws IOException если файл недоступен, повреждён или несовместим
     */
    static Game load(Path source) throws IOException {
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(source)))) {
            if (Files.size(source) > MAX_BYTES || in.readInt() != MAGIC) {
                throw new IOException("Это не файл сохранения «Рисовой долины».");
            }
            if (in.readInt() != VERSION) {
                throw new IOException("Версия файла сохранения не поддерживается.");
            }
            Side[][] owners = readOwners(in);
            int rows = in.readInt();
            if (rows < 1 || rows > Game.MAX_DAYS + 1) {
                throw new IOException("Недопустимое число записей в сохранении.");
            }
            List<Game.Day> history = new ArrayList<>(rows);
            for (int i = 0; i < rows; i++) {
                history.add(new Game.Day(in.readInt(), readStats(in), readStats(in)));
            }
            if (in.read() != -1) {
                throw new IOException("В файле сохранения обнаружены лишние данные.");
            }
            return Game.restoreFromSnapshot(owners, history);
        } catch (EOFException error) {
            throw new IOException("Файл сохранения обрывается.", error);
        } catch (IllegalArgumentException error) {
            throw new IOException(error.getMessage(), error);
        }
    }

    /** Считывает владельцев клеток с проверкой каждого кода. */
    private static Side[][] readOwners(DataInputStream in) throws IOException {
        Side[][] map = new Side[Game.SIZE][Game.SIZE];
        Side[] sides = Side.values();
        for (Side[] row : map) {
            for (int i = 0; i < row.length; i++) {
                int code = in.readUnsignedByte();
                if (code >= sides.length) {
                    throw new IOException("Файл содержит неизвестного владельца участка.");
                }
                row[i] = sides[code];
            }
        }
        return map;
    }

    /** Записывает семь показателей хозяйства в порядке полей формата. */
    private static void writeStats(DataOutputStream out, Game.Stats s) throws IOException {
        out.writeInt(s.water());
        out.writeInt(s.rice());
        out.writeInt(s.farmers());
        out.writeInt(s.houses());
        out.writeInt(s.land());
        out.writeInt(s.crop());
        out.writeInt(s.irrigation());
    }

    /** Читает семь показателей хозяйства в порядке полей формата. */
    private static Game.Stats readStats(DataInputStream in) throws IOException {
        return new Game.Stats(in.readInt(), in.readInt(), in.readInt(), in.readInt(),
            in.readInt(), in.readInt(), in.readInt());
    }
}
