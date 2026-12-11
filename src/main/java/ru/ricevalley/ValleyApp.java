package ru.ricevalley;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Главное окно игры и обработчики пользовательских команд. */
public final class ValleyApp extends Application {
    private static final Logger LOGGER = LogManager.getLogger(ValleyApp.class);
    private final Button[][] cells = new Button[Game.SIZE][Game.SIZE];
    private final GridPane map = new GridPane();
    private final Label dayLabel = new Label();
    private final Label selection = new Label();
    private final Label notice = new Label();
    private final Label[] playerValues = new Label[Metric.values().length];
    private final Label[] computerValues = new Label[Metric.values().length];
    private final ToggleGroup orders = new ToggleGroup();
    private final VBox orderPanel = new VBox(6);
    private final StackPane layers = new StackPane();
    private Game game = new Game();
    private Stage window;
    private VBox gameScreen;
    private int selectedRow = -1;
    private int selectedColumn = -1;

    /** Создаёт экземпляр для запуска через JavaFX. */
    public ValleyApp() {}

    /**
     * Создаёт главное окно и отображает начальную партию.
     * @param stage основное окно JavaFX
     */
    @Override
    public void start(Stage stage) {
        window = stage;
        gameScreen = new VBox(18, createHeader(), createGameBody(), notice);
        gameScreen.getStyleClass().add("shell");
        layers.getChildren().add(gameScreen);
        notice.setId("notice");
        notice.setMaxWidth(Double.MAX_VALUE);
        notice.setWrapText(true);
        VBox.setVgrow(gameScreen.getChildren().get(1), Priority.ALWAYS);
        Scene scene = new Scene(layers, 1050, 720);
        scene.getStylesheets().add(ValleyApp.class.getResource("valley.css").toExternalForm());
        stage.setTitle("Рисовая долина");
        stage.setMinWidth(925);
        stage.setMinHeight(690);
        stage.setScene(scene);
        showMessage("Выберите приказ и нажмите «Следующий день». Для освоения отметьте участок на карте.", false);
        refreshGameView();
        stage.show();
        LOGGER.info("Приложение запущено, начата новая партия");
    }

    /** Создаёт верхнюю строку с календарём и командами сеанса. */
    private HBox createHeader() {
        Label title = new Label("Рисовая долина");
        title.getStyleClass().add("title");
        dayLabel.getStyleClass().add("muted");
        dayLabel.setId("day");
        VBox identity = new VBox(3, title, dayLabel);
        HBox.setHgrow(identity, Priority.ALWAYS);
        Button rules = createButton("Правила", "rules", this::showRulesDialog);
        Button load = createButton("Загрузить", "load", this::openLoadDialog);
        Button save = createButton("Сохранить", "save", this::openSaveDialog);
        Button fresh = createButton("Новая партия", "new-game", this::startNewGame);
        HBox bar = new HBox(9, identity, rules, load, save, fresh);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    /** Располагает карту рядом с показателями и приказами. */
    private HBox createGameBody() {
        VBox field = createMapPanel();
        VBox sidebar = new VBox(13, createStatsPanel(), createOrderPanel());
        sidebar.setPrefWidth(344);
        sidebar.setMinWidth(320);
        HBox.setHgrow(field, Priority.ALWAYS);
        return new HBox(16, field, sidebar);
    }

    /** Создаёт клетки карты, условные обозначения и строку выбранного участка. */
    private VBox createMapPanel() {
        map.setHgap(7);
        map.setVgap(7);
        map.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        VBox.setVgrow(map, Priority.ALWAYS);
        for (int i = 0; i < Game.SIZE; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / Game.SIZE);
            map.getColumnConstraints().add(column);
            RowConstraints row = new RowConstraints();
            row.setPercentHeight(100.0 / Game.SIZE);
            map.getRowConstraints().add(row);
        }
        for (int row = 0; row < Game.SIZE; row++) {
            for (int column = 0; column < Game.SIZE; column++) {
                final int r = row;
                final int c = column;
                Button cell = createButton("", "cell-" + row + "-" + column, () -> selectCell(r, c));
                cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                cells[row][column] = cell;
                map.add(cell, column, row);
            }
        }
        Label title = createPanelHeading("Карта долины");
        Label goal = new Label("Цель — освоить 13 участков из 25");
        goal.getStyleClass().add("muted");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox section = new HBox(10, title, space, goal);
        section.setAlignment(Pos.CENTER_LEFT);
        HBox legend = new HBox(14, createLegend("Ваши земли", "legend-player"),
            createLegend("Земли компьютера", "legend-computer"), createLegend("Свободные", "legend-free"));
        selection.getStyleClass().add("muted");
        VBox area = new VBox(11, section, map, legend, selection);
        area.getStyleClass().add("panel");
        return area;
    }

    /** Создаёт цветную подпись условного обозначения. */
    private Label createLegend(String name, String style) {
        Label label = new Label(name);
        label.getStyleClass().addAll("legend", style);
        return label;
    }

    /** Создаёт таблицу показателей обеих сторон и кнопку графиков. */
    private VBox createStatsPanel() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(4);
        ColumnConstraints name = new ColumnConstraints();
        name.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().add(name);
        grid.add(createLegend("Вы", "legend-player"), 1, 0);
        grid.add(createLegend("Компьютер", "legend-computer"), 2, 0);
        for (Metric m : Metric.values()) {
            int i = m.ordinal();
            grid.add(new Label(m.label), 0, i + 1);
            playerValues[i] = createNumberLabel();
            computerValues[i] = createNumberLabel();
            grid.add(playerValues[i], 1, i + 1);
            grid.add(computerValues[i], 2, i + 1);
        }
        Button chart = createButton("Графики по дням", "charts", () -> Charts.show(window, game.history()));
        chart.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(10, createPanelHeading("Хозяйства"), grid, chart);
        box.getStyleClass().add("panel");
        return box;
    }

    /** Создаёт переключатели приказов и кнопку подтверждения хода. */
    private VBox createOrderPanel() {
        orderPanel.getChildren().add(createPanelHeading("Приказ на день"));
        orderPanel.getStyleClass().add("panel");
        for (Move.Kind kind : Move.Kind.values()) {
            ToggleButton order = new ToggleButton(kind.label);
            order.setId(kind.name().toLowerCase(Locale.ROOT));
            order.getStyleClass().addAll("button", "order");
            order.setToggleGroup(orders);
            order.setUserData(kind);
            order.setMaxWidth(Double.MAX_VALUE);
            order.setAlignment(Pos.CENTER_LEFT);
            orderPanel.getChildren().add(order);
        }
        Button nextDay = createButton("Следующий день", "next-day", this::advanceToNextDay);
        nextDay.getStyleClass().add("primary");
        nextDay.setMaxWidth(Double.MAX_VALUE);
        nextDay.disableProperty().bind(orders.selectedToggleProperty().isNull());
        orderPanel.getChildren().add(nextDay);
        return orderPanel;
    }

    /** Создаёт метку для числового показателя хозяйства. */
    private Label createNumberLabel() {
        Label label = new Label();
        label.setMaxWidth(Double.MAX_VALUE);
        label.setAlignment(Pos.CENTER);
        label.getStyleClass().add("number");
        return label;
    }

    /** Создаёт подзаголовок панели. */
    private Label createPanelHeading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("heading");
        return label;
    }

    /** Создаёт кнопку с идентификатором сцены и обработчиком. */
    private Button createButton(String text, String id, Runnable run) {
        Button button = new Button(text);
        button.setId(id);
        button.setOnAction(event -> run.run());
        return button;
    }

    /** Обновляет выделение и описание клетки. */
    private void selectCell(int row, int column) {
        selectedRow = row;
        selectedColumn = column;
        refreshMapView();
    }

    /** Подтверждает выбранный приказ, выполняет день и показывает результат. */
    private void advanceToNextDay() {
        Toggle chosen = orders.getSelectedToggle();
        if (chosen == null || game.isFinished()) {
            return;
        }
        Move.Kind kind = (Move.Kind) chosen.getUserData();
        Move order = kind == Move.Kind.SETTLE ? new Move(kind, selectedRow, selectedColumn) : Move.of(kind);
        try {
            Game.Turn turn = game.executeTurn(order);
            orders.selectToggle(null);
            String note = "День " + turn.day() + " · Ваш приказ: " + kind.label
                + " · Компьютер: " + turn.computer().kind().label + ".";
            if (game.isFinished()) {
                note = resultTitle() + ". " + note;
            }
            showMessage(note, false);
            LOGGER.info(note);
            refreshGameView();
            if (game.isFinished()) {
                showResultOverlay();
            }
        } catch (IllegalArgumentException error) {
            showMessage(error.getMessage(), true);
            LOGGER.warn("Отклонён приказ «{}»: {}", kind.label, error.getMessage());
        }
    }

    /** Синхронизирует календарь, показатели, карту и доступность приказов. */
    private void refreshGameView() {
        dayLabel.setText(game.isFinished() ? resultTitle() + " · Дней: " + game.completedDays()
            : "День " + (game.completedDays() + 1) + " · Один приказ за день");
        for (Metric m : Metric.values()) {
            playerValues[m.ordinal()].setText(Integer.toString(m.read.applyAsInt(game.getStats(Side.PLAYER))));
            computerValues[m.ordinal()].setText(Integer.toString(m.read.applyAsInt(game.getStats(Side.COMPUTER))));
        }
        orderPanel.setDisable(game.isFinished());
        refreshMapView();
    }

    /** Обновляет владельцев, доступные подписи и выделение на карте. */
    private void refreshMapView() {
        for (int row = 0; row < Game.SIZE; row++) {
            for (int column = 0; column < Game.SIZE; column++) {
                Button cell = cells[row][column];
                Side owner = game.getOwner(row, column);
                cell.setText(Integer.toString(game.getSettlementRequirement(row, column)));
                cell.setAccessibleText("Ряд " + (row + 1) + ", столбец " + (column + 1)
                    + ", " + owner.label + ", нужно крестьян: "
                    + game.getSettlementRequirement(row, column));
                cell.getStyleClass().setAll("button", "tile", switch (owner) {
                    case PLAYER -> "owned-player";
                    case COMPUTER -> "owned-computer";
                    case NEUTRAL -> "unclaimed";
                });
                if (row == selectedRow && column == selectedColumn) {
                    cell.getStyleClass().add("selected-tile");
                }
            }
        }
        selection.setText(selectedRow < 0 ? "Число на клетке показывает, сколько нужно крестьян."
            : "Участок " + (selectedRow + 1) + ":" + (selectedColumn + 1) + " · "
                + game.getOwner(selectedRow, selectedColumn).label + " · Нужно крестьян: "
                + game.getSettlementRequirement(selectedRow, selectedColumn));
    }

    /** Сохраняет партию по указанному пути и сообщает результат. */
    void saveTo(File file) {
        try {
            SaveFile.save(file.toPath(), game);
            showMessage("Партия сохранена в " + file.getName() + ".", false);
            LOGGER.info("Партия сохранена. Завершено дней: {}", game.completedDays());
        } catch (IOException | SecurityException error) {
            showMessage("Сохранить партию не удалось. " + error.getMessage(), true);
            LOGGER.warn("Не удалось сохранить партию", error);
        }
    }

    /** Заменяет текущую партию после успешной проверки файла. */
    void loadFrom(File file) {
        try {
            Game restored = SaveFile.load(file.toPath());
            resetGameState(restored);
            showMessage("Загружено сохранение. Завершено дней: " + game.completedDays() + ".", false);
            LOGGER.info("Партия загружена. Завершено дней: {}", game.completedDays());
            if (game.isFinished()) {
                showResultOverlay();
            }
        } catch (IOException | SecurityException error) {
            showMessage("Загрузить партию не удалось. " + error.getMessage(), true);
            LOGGER.warn("Не удалось загрузить партию", error);
        }
    }

    /** Настраивает диалог выбора файла с фильтром сохранений игры. */
    private FileChooser createSaveFileChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Партия «Рисовой долины»", "*.rice"));
        return chooser;
    }

    /** Запрашивает путь для сохранения текущей партии. */
    private void openSaveDialog() {
        FileChooser chooser = createSaveFileChooser("Сохранение партии");
        chooser.setInitialFileName("valley.rice");
        File file = chooser.showSaveDialog(window);
        if (file != null) {
            saveTo(file);
        }
    }

    /** Запрашивает файл сохранения для загрузки. */
    private void openLoadDialog() {
        File file = createSaveFileChooser("Загрузка партии").showOpenDialog(window);
        if (file != null) {
            loadFrom(file);
        }
    }

    /** Устанавливает игровое состояние и очищает выделение. */
    private void resetGameState(Game replacement) {
        selectedRow = -1;
        selectedColumn = -1;
        orders.selectToggle(null);
        game = replacement;
        refreshGameView();
    }

    /** Начинает игру после подтверждения замены активной партии. */
    private void startNewGame() {
        if (game.completedDays() > 0 && !game.isFinished()) {
            Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Текущая партия будет заменена. Начать заново?", ButtonType.OK, ButtonType.CANCEL);
            dialog.initOwner(window);
            if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }
        resetGameState(new Game());
        showMessage("Начата новая партия.", false);
        LOGGER.info("Начата новая партия");
    }

    /** Формирует заголовок итога по победителю или достижению лимита дней. */
    private String resultTitle() {
        return switch (game.winner()) {
            case PLAYER -> "Вы победили";
            case COMPUTER -> "Победил компьютер";
            case NEUTRAL -> "Ничья";
        };
    }

    /** Показывает итог партии и предлагает начать заново или осмотреть поле. */
    private void showResultOverlay() {
        Label caption = new Label(game.winner() == Side.NEUTRAL
            ? "Достигнут лимит игровых дней" : "Партия завершена");
        caption.getStyleClass().add("muted");
        Label title = new Label(resultTitle());
        title.setId("result-title");
        title.getStyleClass().add("title");
        Label summary = new Label("Сыграно дней: " + game.completedDays()
            + "\nУчастки   Вы: " + game.getStats(Side.PLAYER).land()
            + "   Компьютер: " + game.getStats(Side.COMPUTER).land());
        summary.setId("result-summary");
        summary.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        StackPane overlay = new StackPane();
        overlay.setId("result-screen");
        overlay.getStyleClass().add("result-overlay");
        Runnable returnToField = () -> {
            layers.getChildren().remove(overlay);
            gameScreen.setDisable(false);
            gameScreen.lookup("#charts").requestFocus();
        };
        Button back = createButton("Вернуться к полю", "result-back", returnToField);
        Button restart = createButton("Начать новую игру", "result-restart", () -> {
            returnToField.run();
            startNewGame();
        });
        restart.getStyleClass().add("primary");
        HBox choices = new HBox(10, back, restart);
        choices.setAlignment(Pos.CENTER);
        VBox card = new VBox(12, caption, title, summary, choices);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().addAll("panel", "result-card");
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        VBox.setMargin(choices, new Insets(8, 0, 0, 0));
        overlay.getChildren().add(card);
        overlay.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                returnToField.run();
                event.consume();
            }
        });
        gameScreen.setDisable(true);
        layers.getChildren().add(overlay);
        back.requestFocus();
    }

    /** Выводит сообщение и выбирает нужное оформление строки состояния. */
    private void showMessage(String text, boolean error) {
        notice.setText(text);
        notice.getStyleClass().setAll("label", error ? "notice-error" : "notice");
    }

    /** Показывает условия победы и правила четырёх приказов. */
    private void showRulesDialog() {
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.initOwner(window);
        dialog.setTitle("Правила");
        dialog.setHeaderText("Как играть");
        dialog.setContentText("""
            Возьмите под контроль 13 участков, включая стартовый. Осваивайте свободные клетки по соседству.
            Выберите приказ и нажмите «Следующий день». За день вы и компьютер выполняете по одному приказу.
            • Вода: пополнить запас на 5 ед.
            • Полив: потратить 3 воды и ускорить рост на следующий день.
            • Освоение: потратить 3 риса и иметь указанное на клетке число крестьян.
            • Дом: потратить 8 риса, 4 воды и 1 крестьянина. Один крестьянин должен остаться.
            В конце дня дома пополняют население, крестьяне собирают созревший рис, затем посевы растут.
            """);
        dialog.getDialogPane().setPrefWidth(545);
        dialog.showAndWait();
    }
}
