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
import com.calendarfx.view.CalendarView;
import com.calendarfx.app.util.EntryData;
import com.calendarfx.app.util.EntryJsonStorage;
import com.calendarfx.app.view.StatisticsView;
import fr.brouillard.oss.cssfx.CSSFX;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.scenicview.ScenicView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CalendarApp extends Application {

    private static final Logger LOGGER = Logger.getLogger(CalendarApp.class.getName());

    private CalendarSource familyCalendarSource;

    @Override
    public void start(Stage primaryStage) {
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

        calendarView.getCalendarSources().setAll(familyCalendarSource);
        calendarView.setRequestedTime(LocalTime.now());

        loadEntriesFromJson(katja, dirk, philip, jule, armin, birthdays, holidays);

        for (Calendar calendar : familyCalendarSource.getCalendars()) {
            calendar.addEventHandler((EventHandler<CalendarEvent>) this::handleCalendarEvent);
        }

        Button statsButton = new Button("统计视图");
        statsButton.setOnAction(e -> showStatisticsWindow(familyCalendarSource));

        HBox toolbarBox = new HBox(10, statsButton);
        toolbarBox.setStyle("-fx-padding: 10px; -fx-background-color: -fx-background;");

        BorderPane mainPane = new BorderPane();
        mainPane.setTop(toolbarBox);
        mainPane.setCenter(calendarView);

        StackPane stackPane = new StackPane();
        stackPane.getChildren().addAll(mainPane);

        Thread updateTimeThread = new Thread("Calendar: Update Time Thread") {
            @Override
            public void run() {
                while (true) {
                    Platform.runLater(() -> {
                        calendarView.setToday(LocalDate.now());
                        calendarView.setTime(LocalTime.now());
                    });

                    try {
                        // update every 10 seconds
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

ScenicView.show(scene);
    }

    private void loadEntriesFromJson(Calendar... calendars) {
        Map<String, Calendar> calendarMap = java.util.Arrays.stream(calendars)
                .collect(Collectors.toMap(Calendar::getName, c -> c));

        List<EntryData> loadedEntries = EntryJsonStorage.loadEntries();
        for (EntryData data : loadedEntries) {
            Entry<?> entry = data.toEntry();
            Calendar calendar = calendarMap.get(data.getCalendarName());
            if (calendar != null) {
                calendar.addEntry(entry);
            }
        }
    }

    private void handleCalendarEvent(CalendarEvent event) {
        LOGGER.log(Level.INFO, "CalendarEvent received: eventType={0}, entry={1}, calendar={2}",
                new Object[]{event.getEventType(), event.getEntry(), event.getCalendar()});
        
        if (CalendarEvent.ENTRY_CALENDAR_CHANGED.equals(event.getEventType())) {
            Entry<?> entry = event.getEntry();
            if (entry != null) {
                LOGGER.log(Level.INFO, "Entry details: id={0}, title={1}, interval={2}",
                        new Object[]{entry.getId(), entry.getTitle(), entry.getInterval()});
            }
            saveAllEntriesToJson(familyCalendarSource.getCalendars());
        }
    }

    private void saveAllEntriesToJson(List<Calendar> calendars) {
        new Thread(() -> {
            LOGGER.log(Level.INFO, "Starting saveAllEntriesToJson with {0} calendars", calendars.size());
            
            List<EntryData> allEntries = new ArrayList<>();
            LocalDate startDate = LocalDate.now().minusYears(10);
            LocalDate endDate = LocalDate.now().plusYears(10);
            ZoneId zoneId = ZoneId.systemDefault();
            
            LOGGER.log(Level.INFO, "Searching from {0} to {1} in zone {2}", 
                    new Object[]{startDate, endDate, zoneId});
            
            for (Calendar cal : calendars) {
                LOGGER.log(Level.INFO, "Processing calendar: {0}", cal.getName());
                
                Map<LocalDate, java.util.List<Entry<?>>> entriesMap = cal.findEntries(startDate, endDate, zoneId);
                LOGGER.log(Level.INFO, "Found entriesMap for {0}: {1} days", 
                        new Object[]{cal.getName(), entriesMap.size()});
                
                int count = 0;
                for (java.util.List<Entry<?>> entries : entriesMap.values()) {
                    for (Entry<?> entry : entries) {
                        LOGGER.log(Level.INFO, "Adding entry: id={0}, title={1}, interval={2}",
                                new Object[]{entry.getId(), entry.getTitle(), entry.getInterval()});
                        allEntries.add(new EntryData(entry));
                        count++;
                    }
                }
                LOGGER.log(Level.INFO, "Found {0} entries in calendar {1}", new Object[]{count, cal.getName()});
            }
            
            LOGGER.log(Level.INFO, "Total entries to save: {0}", allEntries.size());
            EntryJsonStorage.saveEntries(allEntries);
        }).start();
    }

    private void showStatisticsWindow(CalendarSource calendarSource) {
        Stage statsStage = new Stage();
        statsStage.setTitle("待办项统计");
        statsStage.initModality(Modality.NONE);

        StatisticsView statisticsView = new StatisticsView(List.of(calendarSource));

        calendarSource.getCalendars().forEach(cal ->
            cal.addEventHandler(evt -> {
                if (CalendarEvent.ENTRY_CALENDAR_CHANGED.equals(evt.getEventType()) ||
                    CalendarEvent.CALENDAR_CHANGED.equals(evt.getEventType())) {
                    Platform.runLater(statisticsView::updateChart);
                }
            })
        );

        Scene statsScene = new Scene(statisticsView, 800, 600);
        statsStage.setScene(statsScene);
        statsStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
