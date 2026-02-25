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
import impl.com.calendarfx.app.view.StatisticsViewSkin;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ObservableList;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatisticsView extends Control {

    public enum StatisticsMode {
        MONTHLY,
        YEARLY
    }

    private ObservableList<CalendarSource> calendarSources;

    public StatisticsView() {
        getStyleClass().add("statistics-view");
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new StatisticsViewSkin(this);
    }

    public void setCalendarSources(ObservableList<CalendarSource> sources) {
        this.calendarSources = sources;
    }

    public ObservableList<CalendarSource> getCalendarSources() {
        return calendarSources;
    }

    private final ObjectProperty<StatisticsMode> statisticsMode = new SimpleObjectProperty<>(this, "statisticsMode", StatisticsMode.MONTHLY);

    public final ObjectProperty<StatisticsMode> statisticsModeProperty() {
        return statisticsMode;
    }

    public final StatisticsMode getStatisticsMode() {
        return statisticsMode.get();
    }

    public final void setStatisticsMode(StatisticsMode mode) {
        this.statisticsMode.set(mode);
    }

    private final ObjectProperty<LocalDate> date = new SimpleObjectProperty<>(this, "date", LocalDate.now());

    public final ObjectProperty<LocalDate> dateProperty() {
        return date;
    }

    public final LocalDate getDate() {
        return date.get();
    }

    public final void setDate(LocalDate date) {
        this.date.set(date);
    }

    public Map<Integer, Integer> getMonthlyEntryCounts(YearMonth yearMonth) {
        Map<Integer, Integer> entryCounts = new HashMap<>();
        int daysInMonth = yearMonth.lengthOfMonth();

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

        return entryCounts;
    }

    public Map<Integer, Integer> getYearlyEntryCounts(int year) {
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

        return monthlyCounts;
    }
}
