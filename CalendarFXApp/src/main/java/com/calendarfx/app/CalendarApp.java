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

import com.calendarfx.app.persistence.TodoPersistenceManager;
import com.calendarfx.app.view.TodoStatisticsView;
import com.calendarfx.model.Calendar;
import com.calendarfx.model.Calendar.Style;
import com.calendarfx.model.CalendarEvent;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.CalendarView;
import fr.brouillard.oss.cssfx.CSSFX;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.EventType;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.scenicview.ScenicView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CalendarApp extends Application {

    private static final Logger LOGGER = Logger.getLogger(CalendarApp.class.getName());
    private static final long SAVE_DELAY_MS = 5000;

    private TodoPersistenceManager persistenceManager;
    private CalendarSource familyCalendarSource;
    private Timer saveTimer;
    private boolean savePending = false;

    @Override
    public void start(Stage primaryStage) {
        persistenceManager = new TodoPersistenceManager();
        LOGGER.log(Level.INFO, "Data storage path: {0}", persistenceManager.getDataPath());

        CalendarView calendarView = new CalendarView();
        calendarView.setEnableTimeZoneSupport(true);

        Calendar katja = new Calendar("Katja");
        Calendar dirk = new Calendar("Dirk");
        Calendar philip = new Calendar("Philip");
        Calendar jule = new Calendar("Jule");
        Calendar armin = new Calendar("Armin");
        Calendar birthdays = new Calendar("Birthdays");
        Calendar holidays = new Calendar("Holidays");

        katja.setShortName("K");
        dirk.setShortName("D");
        philip.setShortName("P");
        jule.setShortName("J");
        armin.setShortName("A");
        birthdays.setShortName("B");
        holidays.setShortName("H");

        katja.setStyle(Style.STYLE1);
        dirk.setStyle(Style.STYLE2);
        philip.setStyle(Style.STYLE3);
        jule.setStyle(Style.STYLE4);
        armin.setStyle(Style.STYLE5);
        birthdays.setStyle(Style.STYLE6);
        holidays.setStyle(Style.STYLE7);

        familyCalendarSource = new CalendarSource("Family");
        familyCalendarSource.getCalendars().addAll(birthdays, holidays, katja, dirk, philip, jule, armin);

        setupCalendarListeners();

        loadSavedEntries();

        calendarView.getCalendarSources().setAll(familyCalendarSource);
        calendarView.setRequestedTime(LocalTime.now());

        TodoStatisticsView statisticsView = new TodoStatisticsView(familyCalendarSource);

        Tab calendarTab = new Tab("日历视图");
        calendarTab.setContent(calendarView);
        calendarTab.setClosable(false);

        Tab statisticsTab = new Tab("统计视图");
        statisticsTab.setContent(statisticsView);
        statisticsTab.setClosable(false);

        statisticsTab.setOnSelectionChanged(event -> {
            if (statisticsTab.isSelected()) {
                statisticsView.refreshStatistics();
            }
        });

        TabPane tabPane = new TabPane();
        tabPane.getTabs().addAll(calendarTab, statisticsTab);

        StackPane stackPane = new StackPane();
        stackPane.getChildren().addAll(tabPane);

        Thread updateTimeThread = new Thread("Calendar: Update Time Thread") {
            @Override
            public void run() {
                while (true) {
                    Platform.runLater(() -> {
                        calendarView.setToday(LocalDate.now());
                        calendarView.setTime(LocalTime.now());
                    });

                    try {
                        sleep(10000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        };

        updateTimeThread.setPriority(Thread.MIN_PRIORITY);
        updateTimeThread.setDaemon(true);
        updateTimeThread.start();

        Scene scene = new Scene(stackPane);
        if (Boolean.getBoolean("atlantafx")) {
            scene.getStylesheets().add(Objects.requireNonNull(CalendarView.class.getResource("atlantafx.css")).toExternalForm());
        }

        scene.focusOwnerProperty().addListener(it -> System.out.println("focus owner: " + scene.getFocusOwner()));
        CSSFX.start(scene);

        primaryStage.setTitle("Calendar");
        primaryStage.setScene(scene);
        primaryStage.setWidth(1300);
        primaryStage.setHeight(1000);
        primaryStage.centerOnScreen();
        primaryStage.show();

        primaryStage.setOnCloseRequest(event -> {
            saveAllEntries();
            if (saveTimer != null) {
                saveTimer.cancel();
            }
        });

//        ScenicView.show(scene);
    }

    private void setupCalendarListeners() {
        for (Calendar<?> calendar : familyCalendarSource.getCalendars()) {
            calendar.addEventHandler(this::handleCalendarEvent);
        }
    }

    private void handleCalendarEvent(CalendarEvent event) {
        Entry<?> entry = event.getEntry();
        if (entry != null && entry.isRecurrence()) {
            return;
        }

        EventType<?> eventType = event.getEventType();
        if (event.isEntryAdded() ||
            event.isEntryRemoved() ||
            eventType == CalendarEvent.ENTRY_INTERVAL_CHANGED ||
            eventType == CalendarEvent.ENTRY_TITLE_CHANGED ||
            eventType == CalendarEvent.ENTRY_CALENDAR_CHANGED ||
            eventType == CalendarEvent.ENTRY_FULL_DAY_CHANGED ||
            eventType == CalendarEvent.ENTRY_LOCATION_CHANGED ||
            eventType == CalendarEvent.CALENDAR_CHANGED) {

            scheduleSave();
        }
    }

    private void scheduleSave() {
        savePending = true;

        if (saveTimer != null) {
            saveTimer.cancel();
        }

        saveTimer = new Timer("TodoSaveTimer", true);
        saveTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                if (savePending) {
                    Platform.runLater(() -> {
                        saveAllEntries();
                        savePending = false;
                    });
                }
            }
        }, SAVE_DELAY_MS);
    }

    private void saveAllEntries() {
        List<Entry<?>> allEntries = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusYears(10);
        LocalDate endDate = today.plusYears(10);

        for (Calendar<?> calendar : familyCalendarSource.getCalendars()) {
            Map<LocalDate, List<Entry<?>>> entriesMap = calendar.findEntries(
                    startDate, endDate, java.time.ZoneId.systemDefault());
            for (List<Entry<?>> dayEntries : entriesMap.values()) {
                for (Entry<?> entry : dayEntries) {
                    if (!entry.isRecurrence() && !allEntries.contains(entry)) {
                        allEntries.add(entry);
                    }
                }
            }
        }

        persistenceManager.saveTodoEntries(allEntries);
    }

    private void loadSavedEntries() {
        List<Entry<?>> loadedEntries = persistenceManager.loadTodoEntries(familyCalendarSource);
        LOGGER.log(Level.INFO, "Loaded {0} entries from persistence", loadedEntries.size());

        for (Entry<?> entry : loadedEntries) {
            if (entry.getCalendar() == null) {
                if (!familyCalendarSource.getCalendars().isEmpty()) {
                    Calendar<?> firstCalendar = familyCalendarSource.getCalendars().get(0);
                    @SuppressWarnings("unchecked")
                    Calendar<Object> calendar = (Calendar<Object>) firstCalendar;
                    calendar.addEntry(entry);
                }
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
