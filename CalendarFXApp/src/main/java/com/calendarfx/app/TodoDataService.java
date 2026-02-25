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
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.model.Interval;
import javafx.collections.ObservableList;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TodoDataService {

    private static final Logger LOGGER = Logger.getLogger(TodoDataService.class.getName());
    private static final String DATA_FILE_NAME = "calendar_entries.json";
    private static final String USER_HOME = System.getProperty("user.home");
    private static final String APP_DIR = ".calendarfx";

    private final Path dataFilePath;

    public TodoDataService() {
        this.dataFilePath = Paths.get(USER_HOME, APP_DIR, DATA_FILE_NAME);
        ensureDirectoryExists();
    }

    private void ensureDirectoryExists() {
        try {
            Path appDir = Paths.get(USER_HOME, APP_DIR);
            if (!Files.exists(appDir)) {
                Files.createDirectories(appDir);
                LOGGER.info("Created app directory: " + appDir);
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to create app directory", e);
        }
    }

    public void saveEntries(ObservableList<CalendarSource> calendarSources) {
        if (calendarSources == null || calendarSources.isEmpty()) {
            LOGGER.info("No calendar sources to save");
            return;
        }

        JSONArray entriesArray = new JSONArray();
        Set<String> processedEntryIds = new HashSet<>();

        for (CalendarSource source : calendarSources) {
            if (source == null) continue;
            
            for (Calendar<?> calendar : source.getCalendars()) {
                if (calendar == null) continue;
                
                try {
                    Map<LocalDate, List<Entry<?>>> entriesMap = calendar.findEntries(
                            LocalDate.of(2000, 1, 1),
                            LocalDate.of(2100, 12, 31),
                            ZoneId.systemDefault()
                    );

                    for (List<Entry<?>> entryList : entriesMap.values()) {
                        for (Entry<?> entry : entryList) {
                            if (entry == null || entry.isRecurrence()) continue;
                            
                            String entryId = entry.getId();
                            if (processedEntryIds.contains(entryId)) continue;
                            processedEntryIds.add(entryId);

                            JSONObject entryJson = new JSONObject();
                            entryJson.put("id", entryId);
                            entryJson.put("title", entry.getTitle());
                            entryJson.put("calendarName", calendar.getName());
                            entryJson.put("startDate", entry.getStartDate().toString());
                            entryJson.put("endDate", entry.getEndDate().toString());
                            entryJson.put("startTime", entry.getStartTime().toString());
                            entryJson.put("endTime", entry.getEndTime().toString());
                            entryJson.put("zoneId", entry.getZoneId().getId());
                            entryJson.put("fullDay", entry.isFullDay());

                            entriesArray.put(entryJson);
                        }
                    }
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Error saving entries for calendar: " + calendar.getName(), e);
                }
            }
        }

        try {
            Files.createDirectories(dataFilePath.getParent());
            try (FileWriter writer = new FileWriter(dataFilePath.toFile())) {
                writer.write(entriesArray.toString(2));
            }
            LOGGER.info("Saved " + entriesArray.length() + " entries to " + dataFilePath);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save entries", e);
        }
    }

    public List<EntryData> loadEntries() {
        List<EntryData> entries = new ArrayList<>();

        File file = dataFilePath.toFile();
        if (!file.exists()) {
            LOGGER.info("No existing data file found at " + dataFilePath);
            return entries;
        }

        try {
            String content = Files.readString(dataFilePath);
            if (content.trim().isEmpty()) {
                LOGGER.info("Data file is empty");
                return entries;
            }
            
            JSONArray entriesArray = new JSONArray(content);

            for (int i = 0; i < entriesArray.length(); i++) {
                try {
                    JSONObject entryJson = entriesArray.getJSONObject(i);

                    EntryData entryData = new EntryData(
                            entryJson.getString("id"),
                            entryJson.getString("title"),
                            entryJson.optString("calendarName", "Default"),
                            LocalDate.parse(entryJson.getString("startDate")),
                            LocalDate.parse(entryJson.getString("endDate")),
                            LocalTime.parse(entryJson.getString("startTime")),
                            LocalTime.parse(entryJson.getString("endTime")),
                            ZoneId.of(entryJson.getString("zoneId")),
                            entryJson.optBoolean("fullDay", false)
                    );

                    entries.add(entryData);
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Error parsing entry at index " + i, e);
                }
            }

            LOGGER.info("Loaded " + entries.size() + " entries from " + dataFilePath);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to load entries from " + dataFilePath, e);
        }

        return entries;
    }

    public static class EntryData {
        private final String id;
        private final String title;
        private final String calendarName;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final LocalTime startTime;
        private final LocalTime endTime;
        private final ZoneId zoneId;
        private final boolean fullDay;

        public EntryData(String id, String title, String calendarName,
                         LocalDate startDate, LocalDate endDate,
                         LocalTime startTime, LocalTime endTime,
                         ZoneId zoneId, boolean fullDay) {
            this.id = id;
            this.title = title;
            this.calendarName = calendarName;
            this.startDate = startDate;
            this.endDate = endDate;
            this.startTime = startTime;
            this.endTime = endTime;
            this.zoneId = zoneId;
            this.fullDay = fullDay;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getCalendarName() { return calendarName; }
        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
        public LocalTime getStartTime() { return startTime; }
        public LocalTime getEndTime() { return endTime; }
        public ZoneId getZoneId() { return zoneId; }
        public boolean isFullDay() { return fullDay; }

        public Entry<?> toEntry() {
            Interval interval = new Interval(startDate, startTime, endDate, endTime, zoneId);
            Entry<?> entry = new Entry<>(title, interval, id);
            entry.setFullDay(fullDay);
            return entry;
        }
    }
}
