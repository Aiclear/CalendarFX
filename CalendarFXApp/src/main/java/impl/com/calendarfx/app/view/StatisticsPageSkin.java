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

package impl.com.calendarfx.app.view;

import com.calendarfx.app.view.StatisticsPage;
import com.calendarfx.app.view.StatisticsPage.StatisticsMode;
import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.Messages;
import impl.com.calendarfx.view.page.PageBaseSkin;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatisticsPageSkin extends PageBaseSkin<StatisticsPage> {

    private final BarChart<String, Number> barChart;
    private final CategoryAxis xAxis;
    private final NumberAxis yAxis;
    private final Label titleLabel;
    private final BorderPane contentPane;
    private ObservableList<CalendarSource> calendarSources;

    public StatisticsPageSkin(StatisticsPage page) {
        super(page);

        titleLabel = new Label();
        titleLabel.getStyleClass().add("statistics-title");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        xAxis = new CategoryAxis();
        yAxis = new NumberAxis();
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);
        yAxis.setForceZeroInRange(true);

        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);
        barChart.setCategoryGap(10);
        barChart.setBarGap(5);

        VBox topBox = new VBox(10, titleLabel);
        topBox.setAlignment(Pos.CENTER);
        topBox.setPadding(new Insets(10));

        contentPane = new BorderPane();
        contentPane.setTop(topBox);
        contentPane.setCenter(barChart);
        contentPane.setPadding(new Insets(20));

        page.statisticsModeProperty().addListener(obs -> updateChart());
        page.dateProperty().addListener(obs -> updateChart());

        updateChart();
    }

    @Override
    protected Node createContent() {
        return contentPane;
    }

    public void setCalendarSources(ObservableList<CalendarSource> sources) {
        this.calendarSources = sources;
        if (sources != null) {
            sources.addListener((javafx.collections.ListChangeListener<CalendarSource>) change -> updateChart());
        }
        updateChart();
    }

    private void updateChart() {
        StatisticsPage page = getSkinnable();
        StatisticsMode mode = page.getStatisticsMode();
        LocalDate currentDate = page.getDate();

        barChart.getData().clear();

        if (mode == StatisticsMode.MONTHLY) {
            updateMonthlyChart(currentDate);
        } else {
            updateYearlyChart(currentDate);
        }
    }

    private void updateMonthlyChart(LocalDate currentDate) {
        YearMonth yearMonth = YearMonth.from(currentDate);
        titleLabel.setText("Monthly Statistics - " + yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")));

        xAxis.setLabel("Day of Month");
        yAxis.setLabel("Number of Entries");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Entries");

        int daysInMonth = yearMonth.lengthOfMonth();
        Map<Integer, Integer> entryCounts = new HashMap<>();

        for (int day = 1; day <= daysInMonth; day++) {
            entryCounts.put(day, 0);
        }

        if (calendarSources != null) {
            for (CalendarSource source : calendarSources) {
                for (Calendar calendar : source.getCalendars()) {
                    Map<LocalDate, List<Entry<?>>> entries = calendar.findEntries(
                            yearMonth.atDay(1),
                            yearMonth.atEndOfMonth(),
                            ZoneId.systemDefault()
                    );

                    for (Map.Entry<LocalDate, List<Entry<?>>> entry : entries.entrySet()) {
                        int day = entry.getKey().getDayOfMonth();
                        for (Entry<?> e : entry.getValue()) {
                            if (!e.isRecurrence()) {
                                entryCounts.merge(day, 1, Integer::sum);
                            }
                        }
                    }
                }
            }
        }

        for (int day = 1; day <= daysInMonth; day++) {
            String dayLabel = String.valueOf(day);
            int count = entryCounts.getOrDefault(day, 0);
            XYChart.Data<String, Number> data = new XYChart.Data<>(dayLabel, count);
            series.getData().add(data);
        }

        barChart.getData().add(series);
    }

    private void updateYearlyChart(LocalDate currentDate) {
        int year = currentDate.getYear();
        titleLabel.setText("Yearly Statistics - " + year);

        xAxis.setLabel("Month");
        yAxis.setLabel("Number of Entries");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Entries");

        String[] monthNames = {
                "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        };

        Map<Integer, Integer> monthlyCounts = new HashMap<>();
        for (int month = 1; month <= 12; month++) {
            monthlyCounts.put(month, 0);
        }

        if (calendarSources != null) {
            for (CalendarSource source : calendarSources) {
                for (Calendar calendar : source.getCalendars()) {
                    for (int month = 1; month <= 12; month++) {
                        YearMonth yearMonth = YearMonth.of(year, month);
                        Map<LocalDate, List<Entry<?>>> entries = calendar.findEntries(
                                yearMonth.atDay(1),
                                yearMonth.atEndOfMonth(),
                                ZoneId.systemDefault()
                        );

                        int count = 0;
                        for (List<Entry<?>> entryList : entries.values()) {
                            for (Entry<?> e : entryList) {
                                if (!e.isRecurrence()) {
                                    count++;
                                }
                            }
                        }
                        monthlyCounts.merge(month, count, Integer::sum);
                    }
                }
            }
        }

        for (int month = 1; month <= 12; month++) {
            String monthLabel = monthNames[month - 1];
            int count = monthlyCounts.getOrDefault(month, 0);
            XYChart.Data<String, Number> data = new XYChart.Data<>(monthLabel, count);
            series.getData().add(data);
        }

        barChart.getData().add(series);
    }
}
