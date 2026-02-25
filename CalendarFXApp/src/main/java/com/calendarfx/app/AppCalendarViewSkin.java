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

import com.calendarfx.view.page.PageBase;
import impl.com.calendarfx.view.CalendarViewSkin;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import org.controlsfx.control.SegmentedButton;
import org.kordamp.ikonli.fontawesome.FontAwesome;
import org.kordamp.ikonli.javafx.FontIcon;

import java.lang.reflect.Field;

public class AppCalendarViewSkin extends CalendarViewSkin {

    private final ToggleButton showStatistics;
    private final AppCalendarView appView;
    private StackPane stackPane;
    private SegmentedButton switcher;

    public AppCalendarViewSkin(AppCalendarView view) {
        super(view);
        this.appView = view;

        try {
            Field stackPaneField = CalendarViewSkin.class.getDeclaredField("stackPane");
            stackPaneField.setAccessible(true);
            this.stackPane = (StackPane) stackPaneField.get(this);

            Field switcherField = CalendarViewSkin.class.getDeclaredField("switcher");
            switcherField.setAccessible(true);
            this.switcher = (SegmentedButton) switcherField.get(this);
        } catch (Exception e) {
            e.printStackTrace();
        }

        showStatistics = new ToggleButton("统计");
        showStatistics.setGraphic(createStatisticsIcon());
        showStatistics.setOnAction(evt -> {
            appView.showStatisticsPage();
            updateToggleButtons();
            changePage();
        });

        if (switcher != null && view.getStatisticsPage() != null) {
            switcher.getButtons().add(showStatistics);
        }

        view.statisticsModeProperty().addListener((obs, oldVal, newVal) -> {
            updateToggleButtons();
            changePage();
        });

        view.getCalendarSources().addListener((javafx.collections.ListChangeListener<com.calendarfx.model.CalendarSource>) c -> {
            if (view.getStatisticsPage() != null) {
                view.getStatisticsPage().getCalendarSources().setAll(view.getCalendarSources());
            }
        });

        if (view.getStatisticsPage() != null) {
            view.getStatisticsPage().getCalendarSources().setAll(view.getCalendarSources());
        }
    }

    private FontIcon createStatisticsIcon() {
        FontIcon icon = new FontIcon(FontAwesome.BAR_CHART);
        icon.getStyleClass().addAll("button-icon", "statistics-button-icon");
        return icon;
    }

    private void updateToggleButtons() {
        try {
            Field showDayField = CalendarViewSkin.class.getDeclaredField("showDay");
            showDayField.setAccessible(true);
            ToggleButton showDay = (ToggleButton) showDayField.get(this);

            Field showWeekField = CalendarViewSkin.class.getDeclaredField("showWeek");
            showWeekField.setAccessible(true);
            ToggleButton showWeek = (ToggleButton) showWeekField.get(this);

            Field showMonthField = CalendarViewSkin.class.getDeclaredField("showMonth");
            showMonthField.setAccessible(true);
            ToggleButton showMonth = (ToggleButton) showMonthField.get(this);

            Field showYearField = CalendarViewSkin.class.getDeclaredField("showYear");
            showYearField.setAccessible(true);
            ToggleButton showYear = (ToggleButton) showYearField.get(this);

            if (appView.isStatisticsMode()) {
                showDay.setSelected(false);
                showWeek.setSelected(false);
                showMonth.setSelected(false);
                showYear.setSelected(false);
                showStatistics.setSelected(true);
            } else {
                showStatistics.setSelected(false);
                com.calendarfx.view.CalendarView.Page page = appView.getSelectedPage();
                if (page != null) {
                    switch (page) {
                        case DAY -> showDay.setSelected(true);
                        case WEEK -> showWeek.setSelected(true);
                        case MONTH -> showMonth.setSelected(true);
                        case YEAR -> showYear.setSelected(true);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void changePage() {
        if (stackPane == null) return;

        PageBase pageView = appView.getCurrentPageView();
        if (pageView != null) {
            stackPane.getChildren().setAll(pageView);
        }
    }
}
