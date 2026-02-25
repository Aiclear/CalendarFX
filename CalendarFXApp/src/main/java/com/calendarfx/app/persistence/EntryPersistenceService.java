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

package com.calendarfx.app.persistence;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarEvent;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.event.EventHandler;

public class EntryPersistenceService {

    private static final Logger LOG = Logger.getLogger(EntryPersistenceService.class.getName());
    private static final String DATA_FILE_NAME = "calendar_entries.json";

    private final Gson gson;
    private final Path dataFilePath;
    private final List<CalendarSource> calendarSources;
    private final Map<String, Calendar> calendarMap;

    private final EventHandler<CalendarEvent> calendarEventHandler = this::handleCalendarEvent;

    public EntryPersistenceService() {
        this(Paths.get(System.getProperty("user.home"), ".calendarfx", DATA_FILE_NAME));
    }

    public EntryPersistenceService(Path dataFilePath) {
        this.dataFilePath = dataFilePath;
        this.calendarSources = new ArrayList<>();
        this.calendarMap = new HashMap<>();
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .registerTypeAdapter(LocalTime.class, new LocalTimeAdapter())
                .create();
    }

    public void registerCalendarSource(CalendarSource source) {
        calendarSources.add(source);
        for (Calendar calendar : source.getCalendars()) {
            calendarMap.put(calendar.getName(), calendar);
            calendar.addEventHandler(calendarEventHandler);
        }
    }

    private void handleCalendarEvent(CalendarEvent event) {
        if (event.isEntryAdded() || event.isEntryRemoved()) {
            saveEntries();
        } else if (event.getEventType().equals(CalendarEvent.ENTRY_TITLE_CHANGED) ||
                event.getEventType().equals(CalendarEvent.ENTRY_INTERVAL_CHANGED) ||
                event.getEventType().equals(CalendarEvent.ENTRY_LOCATION_CHANGED)) {
            saveEntries();
        }
    }

    public void saveEntries() {
        try {
            List<EntryData> entriesToSave = new ArrayList<>();
            LocalDate now = LocalDate.now();
            LocalDate startDate = now.minusYears(10);
            LocalDate endDate = now.plusYears(10);
            ZoneId zoneId = ZoneId.systemDefault();

            for (CalendarSource source : calendarSources) {
                for (Calendar calendar : source.getCalendars()) {
                    Map<LocalDate, List<Entry<?>>> entries = calendar.findEntries(startDate, endDate, zoneId);
                    for (List<Entry<?>> entryList : entries.values()) {
                        for (Entry<?> entry : entryList) {
                            if (!entry.isRecurrence()) {
                                entriesToSave.add(new EntryData(entry));
                            }
                        }
                    }
                }
            }

            Path parentDir = dataFilePath.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }

            try (BufferedWriter writer = Files.newBufferedWriter(dataFilePath)) {
                gson.toJson(entriesToSave, writer);
            }
            LOG.log(Level.INFO, "Saved {0} entries to {1}", new Object[]{entriesToSave.size(), dataFilePath});
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Failed to save entries", e);
        }
    }

    public void loadEntries() {
        if (!Files.exists(dataFilePath)) {
            LOG.log(Level.INFO, "No existing data file found at {0}", dataFilePath);
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(dataFilePath)) {
            Type listType = new TypeToken<ArrayList<EntryData>>() {}.getType();
            List<EntryData> loadedEntries = gson.fromJson(reader, listType);

            if (loadedEntries != null) {
                for (EntryData entryData : loadedEntries) {
                    Entry<?> entry = entryData.toEntry();
                    String calendarName = entryData.getCalendarName();
                    Calendar calendar = calendarMap.get(calendarName);
                    if (calendar != null) {
                        calendar.addEntry(entry);
                    } else {
                        if (!calendarMap.isEmpty()) {
                            Calendar defaultCalendar = calendarMap.values().iterator().next();
                            defaultCalendar.addEntry(entry);
                        }
                    }
                }
                LOG.log(Level.INFO, "Loaded {0} entries from {1}", new Object[]{loadedEntries.size(), dataFilePath});
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Failed to load entries", e);
        }
    }

    public List<EntryData> getAllEntriesAsData() {
        List<EntryData> entriesToSave = new ArrayList<>();
        LocalDate now = LocalDate.now();
        LocalDate startDate = now.minusYears(10);
        LocalDate endDate = now.plusYears(10);
        ZoneId zoneId = ZoneId.systemDefault();

        for (CalendarSource source : calendarSources) {
            for (Calendar calendar : source.getCalendars()) {
                Map<LocalDate, List<Entry<?>>> entries = calendar.findEntries(startDate, endDate, zoneId);
                for (List<Entry<?>> entryList : entries.values()) {
                    for (Entry<?> entry : entryList) {
                        if (!entry.isRecurrence()) {
                            entriesToSave.add(new EntryData(entry));
                        }
                    }
                }
            }
        }
        return entriesToSave;
    }
}
