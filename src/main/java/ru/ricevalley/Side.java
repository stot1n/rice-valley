package ru.ricevalley;

/** Участники партии. Нейтральная клетка не имеет владельца. */
enum Side {
    PLAYER("Игрок"), COMPUTER("Компьютер"), NEUTRAL("Свободна");

    final String label;

    /** Сохраняет подпись владельца для карты и журнала. */
    Side(String label) {
        this.label = label;
    }
}
