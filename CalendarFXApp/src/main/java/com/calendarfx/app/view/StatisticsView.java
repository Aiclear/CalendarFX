package com.calendarfx.app.view;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatisticsView extends BorderPane {

    public enum TimeUnit {
        MONTH,
        YEAR
    }

    private final List<CalendarSource> calendarSources;
    private TimeUnit currentUnit;
    private final BarChart<String, Number> barChart;
    private final XYChart.Series<String, Number> series;

    public StatisticsView(List<CalendarSource> calendarSources) {
        this.calendarSources = calendarSources;
        this.currentUnit = TimeUnit.MONTH;

        getStyleClass().add("statistics-view");

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("待办项数量");

        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setAnimated(false);

        series = new XYChart.Series<>();
        series.setName("待办项统计");
        barChart.getData().add(series);

        ComboBox<TimeUnit> unitComboBox = new ComboBox<>(FXCollections.observableArrayList(TimeUnit.values()));
        unitComboBox.setValue(currentUnit);
        unitComboBox.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(TimeUnit unit) {
                return unit == TimeUnit.MONTH ? "按月统计" : "按年统计";
            }

            @Override
            public TimeUnit fromString(String string) {
                return string.equals("按月统计") ? TimeUnit.MONTH : TimeUnit.YEAR;
            }
        });
        unitComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            currentUnit = newVal;
            updateChart();
        });

        HBox topBox = new HBox(10, unitComboBox);
        topBox.setStyle("-fx-padding: 10px;");

        setTop(topBox);
        setCenter(barChart);

        updateChart();
    }

    public void updateChart() {
        List<Entry<?>> allEntries = new ArrayList<>();
        for (CalendarSource source : calendarSources) {
            for (Calendar calendar : source.getCalendars()) {
                Map<LocalDate, List<Entry<?>>> entriesMap = calendar.findEntries(
                        LocalDate.now().minusYears(5),
                        LocalDate.now().plusYears(5),
                        java.time.ZoneId.systemDefault()
                );
                for (List<Entry<?>> entries : entriesMap.values()) {
                    allEntries.addAll(entries);
                }
            }
        }

        Map<String, Integer> counts;
        if (currentUnit == TimeUnit.MONTH) {
            counts = aggregateByMonth(allEntries);
        } else {
            counts = aggregateByYear(allEntries);
        }

        ObservableList<XYChart.Data<String, Number>> chartData = FXCollections.observableArrayList();
        counts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> chartData.add(new XYChart.Data<>(entry.getKey(), entry.getValue())));

        series.getData().setAll(chartData);

        if (currentUnit == TimeUnit.MONTH) {
            barChart.getXAxis().setLabel("月份");
            barChart.setTitle("待办项按月统计");
        } else {
            barChart.getXAxis().setLabel("年份");
            barChart.setTitle("待办项按年统计");
        }
    }

    private Map<String, Integer> aggregateByMonth(List<Entry<?>> entries) {
        Map<String, Integer> counts = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
        for (Entry<?> entry : entries) {
            LocalDate date = entry.getStartDate();
            String key = date.format(formatter);
            counts.merge(key, 1, Integer::sum);
        }
        return counts;
    }

    private Map<String, Integer> aggregateByYear(List<Entry<?>> entries) {
        Map<String, Integer> counts = new HashMap<>();
        for (Entry<?> entry : entries) {
            LocalDate date = entry.getStartDate();
            String key = String.valueOf(date.getYear());
            counts.merge(key, 1, Integer::sum);
        }
        return counts;
    }
}