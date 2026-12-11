package ru.ricevalley;

import java.util.List;
import java.util.function.Function;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Сравнительные графики игрока и компьютера в отдельном окне. */
final class Charts {
    /** Закрывает создание экземпляров построителя графиков. */
    private Charts() {}

    /** Открывает окно графиков и связывает его с главным окном. */
    static void show(Window owner, List<Game.Day> days) {
        Stage window = new Stage();
        window.initOwner(owner);
        window.initModality(Modality.WINDOW_MODAL);
        window.setTitle("Графики партии");
        window.setScene(scene(days));
        window.setMinWidth(630);
        window.setMinHeight(400);
        window.show();
    }

    /** Создаёт сцену с выбором метрики и начальными рядами контроля земли. */
    static Scene scene(List<Game.Day> days) {
        NumberAxis time = new NumberAxis(0, Math.max(1, days.size() - 1), Math.max(1, days.size() / 12));
        time.setLabel("Игровой день");
        NumberAxis values = new NumberAxis();
        values.setForceZeroInRange(true);
        LineChart<Number, Number> chart = new LineChart<>(time, values);
        chart.setId("history-chart");
        chart.setAnimated(false);
        chart.setCreateSymbols(days.size() <= 35);
        ComboBox<Metric> selector = new ComboBox<>();
        selector.setId("metric");
        selector.getItems().setAll(Metric.values());
        selector.valueProperty().addListener((change, old, metric) -> update(chart, days, metric));
        selector.setValue(Metric.LAND);
        Label caption = new Label("Показатель");
        caption.getStyleClass().add("heading");
        HBox toolbar = new HBox(12, caption, selector);
        toolbar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox root = new VBox(12, toolbar, chart);
        root.setPadding(new Insets(20));
        root.getStyleClass().add("chart-shell");
        VBox.setVgrow(chart, Priority.ALWAYS);
        Scene scene = new Scene(root, 840, 510);
        scene.getStylesheets().add(Charts.class.getResource("valley.css").toExternalForm());
        return scene;
    }

    /** Меняет подпись оси и оба ряда при выборе другого показателя. */
    private static void update(LineChart<Number, Number> chart, List<Game.Day> days, Metric metric) {
        chart.getYAxis().setLabel(metric.label);
        chart.getData().setAll(List.of(
            createSeries(Side.PLAYER, days, metric, Game.Day::player),
            createSeries(Side.COMPUTER, days, metric, Game.Day::computer)));
    }

    /** Преобразует дневные снимки одного хозяйства в точки выбранного графика. */
    private static XYChart.Series<Number, Number> createSeries(
            Side side, List<Game.Day> days, Metric metric, Function<Game.Day, Game.Stats> stats) {
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName(side.label);
        series.getData().setAll(days.stream()
            .map(day -> new XYChart.Data<Number, Number>(
                day.number(), metric.read.applyAsInt(stats.apply(day))))
            .toList());
        return series;
    }
}
