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

package com.calendarfx.app;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarEvent;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.page.PageBase;
import com.calendarfx.view.print.ViewType;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class StatisticsPage extends PageBase {

    private static final String DEFAULT_STYLE_CLASS = "statistics-page";

    private BarChart<String, Number> barChart;
    private ComboBox<StatisticsMode> modeComboBox;
    private Label totalLabel;
    private volatile boolean needsUpdate = true;

    public enum StatisticsMode {
        MONTHLY("按月统计"),
        YEARLY("按年统计");

        private final String displayName;

        StatisticsMode(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public StatisticsPage() {
        getStyleClass().add(DEFAULT_STYLE_CLASS);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("待办项数量");

        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setTitle("待办项统计");
        barChart.setAnimated(false);

        modeComboBox = new ComboBox<>();
        modeComboBox.getItems().addAll(StatisticsMode.values());
        modeComboBox.setValue(StatisticsMode.MONTHLY);
        modeComboBox.setOnAction(e -> scheduleUpdate());

        totalLabel = new Label("总计: 0");
        totalLabel.getStyleClass().add("total-label");

        HBox controls = new HBox(10);
        controls.getStyleClass().add("controls");
        controls.getChildren().addAll(new Label("统计方式:"), modeComboBox, totalLabel);

        VBox content = new VBox(10);
        content.getStyleClass().add("content");
        content.getChildren().addAll(controls, barChart);
        VBox.setVgrow(barChart, javafx.scene.layout.Priority.ALWAYS);

        BorderPane container = new BorderPane();
        container.setCenter(content);
        container.getStyleClass().add("container");

        getChildren().add(container);

        setupListeners();
    }

    private void setupListeners() {
        getCalendarSources().addListener((ListChangeListener<CalendarSource>) c -> {
            while (c.next()) {
                if (c.wasAdded()) {
                    for (CalendarSource source : c.getAddedSubList()) {
                        source.getCalendars().addListener((ListChangeListener<Calendar>) cc -> {
                            while (cc.next()) {
                                if (cc.wasAdded()) {
                                    for (Calendar<?> cal : cc.getAddedSubList()) {
                                        cal.addEventHandler(CalendarEvent.ANY, this::onCalendarEvent);
                                    }
                                }
                                scheduleUpdate();
                            }
                        });
                        for (Calendar<?> cal : source.getCalendars()) {
                            cal.addEventHandler(CalendarEvent.ANY, this::onCalendarEvent);
                        }
                    }
                }
                scheduleUpdate();
            }
        });

        modeComboBox.valueProperty().addListener((obs, oldVal, newVal) -> scheduleUpdate());

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null && needsUpdate) {
                scheduleUpdate();
            }
        });
    }

    private void onCalendarEvent(CalendarEvent event) {
        if (event.getEventType() == CalendarEvent.ENTRY_CHANGED ||
            event.getEventType() == CalendarEvent.ENTRY_CALENDAR_CHANGED ||
            event.getEventType() == CalendarEvent.ENTRY_INTERVAL_CHANGED) {
            scheduleUpdate();
        }
    }

    private void scheduleUpdate() {
        needsUpdate = true;
        if (getScene() != null) {
            Platform.runLater(this::updateChart);
        }
    }

    private synchronized void updateChart() {
        if (!needsUpdate) {
            return;
        }
        needsUpdate = false;

        ObservableList<CalendarSource> sources = getCalendarSources();
        if (sources == null || sources.isEmpty()) {
            barChart.getData().clear();
            totalLabel.setText("总计: 0");
            return;
        }

        barChart.getData().clear();

        Map<String, Integer> statistics = calculateStatistics();

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("待办项数量");

        int total = 0;
        for (Map.Entry<String, Integer> entry : statistics.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
            total += entry.getValue();
        }

        barChart.getData().add(series);
        totalLabel.setText("总计: " + total);

        CategoryAxis xAxis = (CategoryAxis) barChart.getXAxis();
        xAxis.setLabel(modeComboBox.getValue() == StatisticsMode.MONTHLY ? "月份" : "年份");
    }

    private Map<String, Integer> calculateStatistics() {
        Map<String, Integer> statistics = new TreeMap<>();

        ObservableList<CalendarSource> sources = getCalendarSources();
        if (sources == null) {
            return statistics;
        }

        StatisticsMode mode = modeComboBox.getValue();

        for (CalendarSource source : sources) {
            for (Calendar<?> calendar : source.getCalendars()) {
                Map<LocalDate, List<Entry<?>>> entriesMap = calendar.findEntries(
                        LocalDate.of(2000, 1, 1),
                        LocalDate.of(2100, 12, 31),
                        java.time.ZoneId.systemDefault());

                List<Entry<?>> entries = entriesMap.values().stream()
                        .flatMap(List::stream)
                        .distinct()
                        .collect(Collectors.toList());

                for (Entry<?> entry : entries) {
                    if (entry.isRecurrence()) {
                        continue;
                    }

                    String key;
                    if (mode == StatisticsMode.MONTHLY) {
                        key = entry.getStartDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));
                    } else {
                        key = String.valueOf(entry.getStartDate().getYear());
                    }

                    statistics.merge(key, 1, Integer::sum);
                }
            }
        }

        return statistics;
    }

    public StatisticsMode getStatisticsMode() {
        return modeComboBox.getValue();
    }

    public void setStatisticsMode(StatisticsMode mode) {
        modeComboBox.setValue(mode);
    }

    @Override
    public ViewType getPrintViewType() {
        return ViewType.MONTH_VIEW;
    }
}
