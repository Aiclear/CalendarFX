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

import com.calendarfx.view.CalendarView;
import com.calendarfx.view.page.PageBase;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Skin;

import java.util.Objects;

public class AppCalendarView extends CalendarView {

    private static final String DEFAULT_STYLE_CLASS = "app-calendar-view";

    public enum AppPage {
        DAY,
        WEEK,
        MONTH,
        YEAR,
        STATISTICS
    }

    private StatisticsPage statisticsPage;
    private final BooleanProperty statisticsMode = new SimpleBooleanProperty(this, "statisticsMode", false);

    public AppCalendarView() {
        this(AppPage.values());
    }

    public AppCalendarView(AppPage... availablePages) {
        super(convertToStandardPages(availablePages));
        Objects.requireNonNull(availablePages, "available pages can not be null");

        getStyleClass().add(DEFAULT_STYLE_CLASS);

        if (hasStatisticsPage(availablePages)) {
            this.statisticsPage = new StatisticsPage();
            statisticsPage.getStyleClass().add("statistics-page-container");
        }

        selectedPageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                setStatisticsMode(false);
            }
        });
    }

    private static Page[] convertToStandardPages(AppPage... appPages) {
        if (appPages == null || appPages.length == 0) {
            return new Page[0];
        }

        return java.util.Arrays.stream(appPages)
                .filter(p -> p != AppPage.STATISTICS)
                .map(AppCalendarView::convertPage)
                .filter(Objects::nonNull)
                .toArray(Page[]::new);
    }

    private static Page convertPage(AppPage appPage) {
        return switch (appPage) {
            case DAY -> Page.DAY;
            case WEEK -> Page.WEEK;
            case MONTH -> Page.MONTH;
            case YEAR -> Page.YEAR;
            case STATISTICS -> null;
        };
    }

    private static boolean hasStatisticsPage(AppPage... appPages) {
        return java.util.Arrays.asList(appPages).contains(AppPage.STATISTICS);
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new AppCalendarViewSkin(this);
    }

    public StatisticsPage getStatisticsPage() {
        return statisticsPage;
    }

    public final BooleanProperty statisticsModeProperty() {
        return statisticsMode;
    }

    public final boolean isStatisticsMode() {
        return statisticsMode.get();
    }

    public final void setStatisticsMode(boolean mode) {
        statisticsMode.set(mode);
    }

    public void showStatisticsPage() {
        setStatisticsMode(true);
    }

    public PageBase getCurrentPageView() {
        if (isStatisticsMode() && statisticsPage != null) {
            return statisticsPage;
        }
        return getSelectedPageView();
    }
}
