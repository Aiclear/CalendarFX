/*
 *  Copyright (C) 2017 Dirk Lemmermann Software & Consulting (dlsc.com)
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *          http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package com.calendarfx.app.view;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class TodoStatisticsView extends BorderPane {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final CalendarSource calendarSource;
    private final BarChart<String, Number> barChart;
    private final CategoryAxis xAxis;
    private final NumberAxis yAxis;
    private final ComboBox<StatisticsRange> rangeComboBox;
    private final Label totalCountLabel;

    public enum StatisticsRange {
        THIS_WEEK("本周"),
        THIS_MONTH("本月"),
        LAST_30_DAYS("最近30天"),
        ALL("全部");

        private final String displayName;

        StatisticsRange(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public TodoStatisticsView(CalendarSource calendarSource) {
        this.calendarSource = calendarSource;

        xAxis = new CategoryAxis();
        xAxis.setLabel("日期");
        xAxis.setSide(Side.BOTTOM);

        yAxis = new NumberAxis();
        yAxis.setLabel("待办数量");
        yAxis.setSide(Side.LEFT);
        yAxis.setAutoRanging(true);
        yAxis.setMinorTickVisible(false);
        yAxis.setTickUnit(1);

        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setTitle("待办事项统计");
        barChart.setLegendVisible(true);
        barChart.setAnimated(true);
        barChart.setCategoryGap(10);
        barChart.setBarGap(5);

        rangeComboBox = new ComboBox<>();
        rangeComboBox.setItems(FXCollections.observableArrayList(StatisticsRange.values()));
        rangeComboBox.setValue(StatisticsRange.THIS_WEEK);
        rangeComboBox.setOnAction(e -> refreshStatistics());
        rangeComboBox.setCellFactory(param -> new javafx.scene.control.ListCell<StatisticsRange>() {
            @Override
            protected void updateItem(StatisticsRange item, boolean empty) {
                super.updateItem(item, empty);
                setText(item != null ? item.getDisplayName() : null);
            }
        });
        rangeComboBox.setButtonCell(new javafx.scene.control.ListCell<StatisticsRange>() {
            @Override
            protected void updateItem(StatisticsRange item, boolean empty) {
                super.updateItem(item, empty);
                setText(item != null ? item.getDisplayName() : null);
            }
        });

        totalCountLabel = new Label("总待办数: 0");
        totalCountLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        HBox headerBox = new HBox(10);
        headerBox.setPadding(new Insets(10, 10, 10, 10));
        headerBox.getChildren().addAll(
                new Label("时间范围:"),
                rangeComboBox,
                totalCountLabel
        );
        HBox.setHgrow(rangeComboBox, Priority.ALWAYS);

        VBox topBox = new VBox();
        topBox.getChildren().add(headerBox);

        setTop(topBox);
        setCenter(barChart);
        setPadding(new Insets(10));

        refreshStatistics();
    }

    public void refreshStatistics() {
        StatisticsRange range = rangeComboBox.getValue();
        List<Entry<?>> allEntries = collectAllEntries();

        Map<String, Map<String, Integer>> statistics = calculateStatistics(allEntries, range);
        updateChart(statistics, range);

        int totalCount = allEntries.size();
        totalCountLabel.setText("总待办数: " + totalCount);
    }

    private List<Entry<?>> collectAllEntries() {
        List<Entry<?>> entries = new ArrayList<>();
        if (calendarSource == null) {
            return entries;
        }

        LocalDate today = LocalDate.now();
        StatisticsRange range = rangeComboBox.getValue();
        LocalDate startDate;
        LocalDate endDate = today;

        switch (range) {
            case THIS_WEEK:
                startDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                endDate = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
                break;
            case THIS_MONTH:
                startDate = today.with(TemporalAdjusters.firstDayOfMonth());
                endDate = today.with(TemporalAdjusters.lastDayOfMonth());
                break;
            case LAST_30_DAYS:
                startDate = today.minusDays(30);
                break;
            case ALL:
            default:
                startDate = LocalDate.MIN;
                endDate = LocalDate.MAX;
                break;
        }

        for (Calendar<?> calendar : calendarSource.getCalendars()) {
            Map<LocalDate, List<Entry<?>>> entriesMap = calendar.findEntries(
                    startDate,
                    endDate,
                    java.time.ZoneId.systemDefault()
            );

            for (List<Entry<?>> dayEntries : entriesMap.values()) {
                for (Entry<?> entry : dayEntries) {
                    if (!entry.isRecurrence() && !entries.contains(entry)) {
                        entries.add(entry);
                    }
                }
            }
        }

        return entries;
    }

    private Map<String, Map<String, Integer>> calculateStatistics(List<Entry<?>> entries, StatisticsRange range) {
        Map<String, Map<String, Integer>> calendarDateCounts = new TreeMap<>();
        Map<String, Calendar<?>> calendarMap = new HashMap<>();

        if (calendarSource != null) {
            for (Calendar<?> calendar : calendarSource.getCalendars()) {
                calendarMap.put(calendar.getName(), calendar);
                calendarDateCounts.put(calendar.getName(), new TreeMap<>());
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate startDate;
        LocalDate endDate = today;

        switch (range) {
            case THIS_WEEK:
                startDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                endDate = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
                break;
            case THIS_MONTH:
                startDate = today.with(TemporalAdjusters.firstDayOfMonth());
                endDate = today.with(TemporalAdjusters.lastDayOfMonth());
                break;
            case LAST_30_DAYS:
                startDate = today.minusDays(30);
                break;
            case ALL:
            default:
                if (!entries.isEmpty()) {
                    startDate = entries.stream()
                            .map(Entry::getStartDate)
                            .min(LocalDate::compareTo)
                            .orElse(today);
                    endDate = entries.stream()
                            .map(Entry::getStartDate)
                            .max(LocalDate::compareTo)
                            .orElse(today);
                } else {
                    startDate = today;
                    endDate = today;
                }
                break;
        }

        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            for (String calendarName : calendarDateCounts.keySet()) {
                calendarDateCounts.get(calendarName).put(formatDate(current, range), 0);
            }
            current = current.plusDays(1);
        }

        for (Entry<?> entry : entries) {
            if (entry.isRecurrence()) {
                continue;
            }

            LocalDate entryDate = entry.getStartDate();
            if (entryDate.isBefore(startDate) || entryDate.isAfter(endDate)) {
                continue;
            }

            String dateKey = formatDate(entryDate, range);
            String calendarName = entry.getCalendar() != null ? entry.getCalendar().getName() : "默认";

            if (!calendarDateCounts.containsKey(calendarName)) {
                calendarDateCounts.put(calendarName, new TreeMap<>());
            }

            Map<String, Integer> dateCounts = calendarDateCounts.get(calendarName);
            dateCounts.put(dateKey, dateCounts.getOrDefault(dateKey, 0) + 1);
        }

        return calendarDateCounts;
    }

    private String formatDate(LocalDate date, StatisticsRange range) {
        if (range == StatisticsRange.THIS_MONTH || range == StatisticsRange.ALL) {
            return MONTH_FORMATTER.format(date);
        }
        return DATE_FORMATTER.format(date);
    }

    private void updateChart(Map<String, Map<String, Integer>> statistics, StatisticsRange range) {
        barChart.getData().clear();

        if (statistics.isEmpty()) {
            return;
        }

        Map<String, Integer> allDates = new TreeMap<>();
        for (Map<String, Integer> dateCounts : statistics.values()) {
            for (Map.Entry<String, Integer> entry : dateCounts.entrySet()) {
                allDates.put(entry.getKey(), 0);
            }
        }

        List<String> sortedDates = new ArrayList<>(allDates.keySet());
        if (sortedDates.size() > 20) {
            int step = sortedDates.size() / 20;
            List<String> filteredDates = new ArrayList<>();
            for (int i = 0; i < sortedDates.size(); i += step) {
                filteredDates.add(sortedDates.get(i));
            }
            sortedDates = filteredDates;
        }

        xAxis.setCategories(FXCollections.observableArrayList(sortedDates));

        for (Map.Entry<String, Map<String, Integer>> calendarEntry : statistics.entrySet()) {
            String calendarName = calendarEntry.getKey();
            Map<String, Integer> dateCounts = calendarEntry.getValue();

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName(calendarName);

            for (String date : sortedDates) {
                int count = dateCounts.getOrDefault(date, 0);
                series.getData().add(new XYChart.Data<>(date, count));
            }

            barChart.getData().add(series);
        }
    }
}
