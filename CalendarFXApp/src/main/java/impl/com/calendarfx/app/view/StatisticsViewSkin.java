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

import com.calendarfx.app.view.StatisticsView;
import com.calendarfx.app.view.StatisticsView.StatisticsMode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SkinBase;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.fontawesome.FontAwesome;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class StatisticsViewSkin extends SkinBase<StatisticsView> {

    private final BarChart<String, Number> barChart;
    private final CategoryAxis xAxis;
    private final NumberAxis yAxis;
    private final Label titleLabel;
    private final BorderPane contentPane;
    private final ToggleButton modeButton;
    private final Button prevButton;
    private final Button nextButton;
    private final Button todayButton;

    public StatisticsViewSkin(StatisticsView view) {
        super(view);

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

        prevButton = new Button();
        prevButton.setGraphic(new FontIcon(FontAwesome.CHEVRON_LEFT));
        prevButton.setTooltip(new Tooltip("Previous"));
        prevButton.setOnAction(e -> navigateBackward());

        nextButton = new Button();
        nextButton.setGraphic(new FontIcon(FontAwesome.CHEVRON_RIGHT));
        nextButton.setTooltip(new Tooltip("Next"));
        nextButton.setOnAction(e -> navigateForward());

        todayButton = new Button("Today");
        todayButton.setOnAction(e -> view.setDate(java.time.LocalDate.now()));

        modeButton = new ToggleButton();
        modeButton.setTooltip(new Tooltip("Switch between Monthly and Yearly view"));
        updateModeButtonIcon();
        modeButton.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                view.setStatisticsMode(StatisticsMode.YEARLY);
            } else {
                view.setStatisticsMode(StatisticsMode.MONTHLY);
            }
            updateModeButtonIcon();
        });

        view.statisticsModeProperty().addListener((obs, oldVal, newVal) -> {
            modeButton.setSelected(newVal == StatisticsMode.YEARLY);
            updateModeButtonIcon();
        });

        HBox navigationBox = new HBox(5, prevButton, todayButton, nextButton);
        navigationBox.setAlignment(Pos.CENTER_LEFT);

        HBox modeBox = new HBox(5, modeButton);
        modeBox.setAlignment(Pos.CENTER_RIGHT);

        BorderPane headerPane = new BorderPane();
        headerPane.setLeft(navigationBox);
        headerPane.setCenter(titleLabel);
        headerPane.setRight(modeBox);
        headerPane.setPadding(new Insets(10));
        BorderPane.setAlignment(titleLabel, Pos.CENTER);

        contentPane = new BorderPane();
        contentPane.setTop(headerPane);
        contentPane.setCenter(barChart);
        contentPane.setPadding(new Insets(10));

        view.statisticsModeProperty().addListener(obs -> updateChart());
        view.dateProperty().addListener(obs -> updateChart());

        getChildren().add(contentPane);
        updateChart();
    }

    private void updateModeButtonIcon() {
        StatisticsView view = getSkinnable();
        FontAwesome icon = view.getStatisticsMode() == StatisticsMode.YEARLY ? FontAwesome.CALENDAR : FontAwesome.TABLE;
        FontIcon graphic = new FontIcon(icon);
        graphic.getStyleClass().addAll("button-icon");
        modeButton.setGraphic(graphic);
    }

    private void navigateBackward() {
        StatisticsView view = getSkinnable();
        if (view.getStatisticsMode() == StatisticsMode.MONTHLY) {
            view.setDate(view.getDate().minusMonths(1));
        } else {
            view.setDate(view.getDate().minusYears(1));
        }
    }

    private void navigateForward() {
        StatisticsView view = getSkinnable();
        if (view.getStatisticsMode() == StatisticsMode.MONTHLY) {
            view.setDate(view.getDate().plusMonths(1));
        } else {
            view.setDate(view.getDate().plusYears(1));
        }
    }

    private void updateChart() {
        StatisticsView view = getSkinnable();
        StatisticsMode mode = view.getStatisticsMode();

        barChart.getData().clear();

        if (mode == StatisticsMode.MONTHLY) {
            updateMonthlyChart();
        } else {
            updateYearlyChart();
        }
    }

    private void updateMonthlyChart() {
        StatisticsView view = getSkinnable();
        YearMonth yearMonth = YearMonth.from(view.getDate());
        titleLabel.setText("Monthly Statistics - " + yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")));

        xAxis.setLabel("Day of Month");
        yAxis.setLabel("Number of Entries");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Entries");

        int daysInMonth = yearMonth.lengthOfMonth();
        Map<Integer, Integer> entryCounts = view.getMonthlyEntryCounts(yearMonth);

        for (int day = 1; day <= daysInMonth; day++) {
            String dayLabel = String.valueOf(day);
            int count = entryCounts.getOrDefault(day, 0);
            XYChart.Data<String, Number> data = new XYChart.Data<>(dayLabel, count);
            series.getData().add(data);
        }

        barChart.getData().add(series);
    }

    private void updateYearlyChart() {
        StatisticsView view = getSkinnable();
        int year = view.getDate().getYear();
        titleLabel.setText("Yearly Statistics - " + year);

        xAxis.setLabel("Month");
        yAxis.setLabel("Number of Entries");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Entries");

        String[] monthNames = {
                "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        };

        Map<Integer, Integer> monthlyCounts = view.getYearlyEntryCounts(year);

        for (int month = 1; month <= 12; month++) {
            String monthLabel = monthNames[month - 1];
            int count = monthlyCounts.getOrDefault(month, 0);
            XYChart.Data<String, Number> data = new XYChart.Data<>(monthLabel, count);
            series.getData().add(data);
        }

        barChart.getData().add(series);
    }
}
