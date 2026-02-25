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
import com.calendarfx.model.Calendar.Style;
import com.calendarfx.model.CalendarEvent;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import fr.brouillard.oss.cssfx.CSSFX;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.event.EventType;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CalendarApp extends Application {

    private static final Logger LOGGER = Logger.getLogger(CalendarApp.class.getName());
    
    private TodoDataService dataService;
    private AppCalendarView calendarView;
    private CalendarSource familyCalendarSource;
    private Map<String, Calendar> calendarMap = new HashMap<>();

    @Override
    public void start(Stage primaryStage) {
        dataService = new TodoDataService();

        calendarView = new AppCalendarView(
                AppCalendarView.AppPage.DAY,
                AppCalendarView.AppPage.WEEK,
                AppCalendarView.AppPage.MONTH,
                AppCalendarView.AppPage.YEAR,
                AppCalendarView.AppPage.STATISTICS
        );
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

        calendarMap.put("Katja", katja);
        calendarMap.put("Dirk", dirk);
        calendarMap.put("Philip", philip);
        calendarMap.put("Jule", jule);
        calendarMap.put("Armin", armin);
        calendarMap.put("Birthdays", birthdays);
        calendarMap.put("Holidays", holidays);

        loadSavedEntries();

        calendarView.getCalendarSources().setAll(familyCalendarSource);
        calendarView.setRequestedTime(LocalTime.now());

        setupAutoSave();

        StackPane stackPane = new StackPane();
        stackPane.getChildren().addAll(calendarView);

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
            scene.getStylesheets().add(Objects.requireNonNull(com.calendarfx.view.CalendarView.class.getResource("atlantafx.css")).toExternalForm());
        }

        scene.focusOwnerProperty().addListener(it -> System.out.println("focus owner: " + scene.getFocusOwner()));
        CSSFX.start(scene);

        primaryStage.setTitle("Calendar");
        primaryStage.setScene(scene);
        primaryStage.setWidth(1300);
        primaryStage.setHeight(1000);
        primaryStage.centerOnScreen();

        primaryStage.setOnCloseRequest(event -> {
            LOGGER.info("Application closing, saving entries...");
            saveEntries();
        });

        primaryStage.show();
        
        LOGGER.info("Application started successfully");
    }

    private void loadSavedEntries() {
        List<TodoDataService.EntryData> savedEntries = dataService.loadEntries();
        LOGGER.info("Loading " + savedEntries.size() + " saved entries");

        for (TodoDataService.EntryData entryData : savedEntries) {
            try {
                Entry<?> entry = entryData.toEntry();
                String calendarName = entryData.getCalendarName();

                Calendar calendar = calendarMap.get(calendarName);
                if (calendar != null) {
                    calendar.addEntry(entry);
                    LOGGER.fine("Loaded entry: " + entry.getTitle() + " to calendar: " + calendarName);
                } else {
                    Calendar defaultCalendar = calendarMap.get("Katja");
                    if (defaultCalendar != null) {
                        defaultCalendar.addEntry(entry);
                        LOGGER.fine("Loaded entry: " + entry.getTitle() + " to default calendar (Katja)");
                    }
                }
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Error loading entry: " + entryData.getTitle(), e);
            }
        }
    }

    private void setupAutoSave() {
        for (Calendar<?> calendar : familyCalendarSource.getCalendars()) {
            calendar.addEventHandler(CalendarEvent.ANY, this::onCalendarEvent);
        }
        
        familyCalendarSource.getCalendars().addListener((ListChangeListener<Calendar>) c -> {
            while (c.next()) {
                if (c.wasAdded()) {
                    for (Calendar<?> cal : c.getAddedSubList()) {
                        cal.addEventHandler(CalendarEvent.ANY, this::onCalendarEvent);
                    }
                }
            }
        });
        
        LOGGER.info("Auto-save setup completed");
    }
    
    private void onCalendarEvent(CalendarEvent event) {
        EventType<?> eventType = event.getEventType();
        if (eventType == CalendarEvent.ENTRY_CHANGED ||
            eventType == CalendarEvent.ENTRY_CALENDAR_CHANGED ||
            eventType == CalendarEvent.ENTRY_INTERVAL_CHANGED ||
            eventType == CalendarEvent.ENTRY_FULL_DAY_CHANGED ||
            eventType == CalendarEvent.ENTRY_TITLE_CHANGED ||
            eventType == CalendarEvent.ENTRY_RECURRENCE_RULE_CHANGED) {
            
            LOGGER.fine("Calendar event triggered save: " + eventType);
            Platform.runLater(this::saveEntries);
        }
    }

    private void saveEntries() {
        if (dataService != null && calendarView != null) {
            try {
                dataService.saveEntries(calendarView.getCalendarSources());
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error saving entries", e);
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
