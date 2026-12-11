package ru.ricevalley;

import javafx.application.Application;

/** Точка входа для java -jar. */
public final class Launcher {
    /** Закрывает создание экземпляров точки входа. */
    private Launcher() {}

    /**
     * Запускает графическое приложение.
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        Application.launch(ValleyApp.class, args);
    }
}
