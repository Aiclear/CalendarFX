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
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.model.Interval;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TodoPersistenceManager {

    private static final Logger LOGGER = Logger.getLogger(TodoPersistenceManager.class.getName());
    private static final String DATA_FOLDER = ".calendarfx";
    private static final String TODO_FILE = "todos.json";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ISO_LOCAL_TIME;

    private final Gson gson;
    private final Path dataPath;

    public TodoPersistenceManager() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();
        this.dataPath = Paths.get(System.getProperty("user.home"), DATA_FOLDER);
        ensureDataFolder();
    }

    private void ensureDataFolder() {
        File folder = dataPath.toFile();
        if (!folder.exists()) {
            if (folder.mkdirs()) {
                LOGGER.log(Level.INFO, "Created data folder: {0}", dataPath);
            } else {
                LOGGER.log(Level.WARNING, "Failed to create data folder: {0}", dataPath);
            }
        }
    }

    public void saveTodoEntries(List<? extends Entry<?>> entries) {
        List<TodoEntry> todoEntries = new ArrayList<>();

        for (Entry<?> entry : entries) {
            if (entry.isRecurrence()) {
                continue;
            }
            TodoEntry todoEntry = convertToTodoEntry(entry);
            todoEntries.add(todoEntry);
        }

        saveToFile(todoEntries);
    }

    public List<Entry<?>> loadTodoEntries(CalendarSource calendarSource) {
        List<TodoEntry> todoEntries = loadFromFile();
        List<Entry<?>> entries = new ArrayList<>();

        Map<String, Calendar<?>> calendarMap = new HashMap<>();
        for (Calendar<?> calendar : calendarSource.getCalendars()) {
            calendarMap.put(calendar.getName(), calendar);
        }

        for (TodoEntry todoEntry : todoEntries) {
            Entry<?> entry = convertToEntry(todoEntry, calendarMap);
            if (entry != null) {
                entries.add(entry);
            }
        }

        return entries;
    }

    private TodoEntry convertToTodoEntry(Entry<?> entry) {
        TodoEntry todoEntry = new TodoEntry();

        todoEntry.setId(entry.getId());
        todoEntry.setTitle(entry.getTitle());
        todoEntry.setLocation(entry.getLocation());

        if (entry.getStartDate() != null) {
            todoEntry.setStartDate(DATE_FORMAT.format(entry.getStartDate()));
        }
        if (entry.getStartTime() != null) {
            todoEntry.setStartTime(TIME_FORMAT.format(entry.getStartTime()));
        }
        if (entry.getEndDate() != null) {
            todoEntry.setEndDate(DATE_FORMAT.format(entry.getEndDate()));
        }
        if (entry.getEndTime() != null) {
            todoEntry.setEndTime(TIME_FORMAT.format(entry.getEndTime()));
        }
        if (entry.getZoneId() != null) {
            todoEntry.setZoneId(entry.getZoneId().getId());
        }

        todoEntry.setFullDay(entry.isFullDay());
        todoEntry.setMinimumDurationMinutes(String.valueOf(entry.getMinimumDuration().toMinutes()));

        if (entry.getCalendar() != null) {
            todoEntry.setCalendarName(entry.getCalendar().getName());
        }

        return todoEntry;
    }

    private Entry<?> convertToEntry(TodoEntry todoEntry, Map<String, Calendar<?>> calendarMap) {
        try {
            Entry<Object> entry = new Entry<>(todoEntry.getTitle(), todoEntry.getId());

            LocalDate startDate = todoEntry.getStartDateAsLocalDate();
            LocalDate endDate = todoEntry.getEndDateAsLocalDate();
            LocalTime startTime = todoEntry.getStartTimeAsLocalTime();
            LocalTime endTime = todoEntry.getEndTimeAsLocalTime();
            ZoneId zoneId = todoEntry.getZoneIdAsZoneId();

            Interval interval = new Interval(startDate, startTime, endDate, endTime, zoneId);
            entry.setInterval(interval);

            entry.setLocation(todoEntry.getLocation());
            entry.setFullDay(todoEntry.isFullDay());
            entry.setMinimumDuration(todoEntry.getMinimumDurationAsDuration());

            if (todoEntry.getCalendarName() != null && calendarMap.containsKey(todoEntry.getCalendarName())) {
                entry.setCalendar(calendarMap.get(todoEntry.getCalendarName()));
            }

            return entry;
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to convert TodoEntry to Entry: {0}", e.getMessage());
            return null;
        }
    }

    private void saveToFile(List<TodoEntry> todoEntries) {
        File file = dataPath.resolve(TODO_FILE).toFile();

        try (FileWriter writer = new FileWriter(file)) {
            gson.toJson(todoEntries, writer);
            LOGGER.log(Level.INFO, "Saved {0} todo entries to {1}", new Object[]{todoEntries.size(), file.getAbsolutePath()});
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save todo entries", e);
        }
    }

    private List<TodoEntry> loadFromFile() {
        File file = dataPath.resolve(TODO_FILE).toFile();

        if (!file.exists()) {
            LOGGER.log(Level.INFO, "Todo file not found: {0}", file.getAbsolutePath());
            return new ArrayList<>();
        }

        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<List<TodoEntry>>() {}.getType();
            List<TodoEntry> entries = gson.fromJson(reader, listType);
            if (entries == null) {
                entries = new ArrayList<>();
            }
            LOGGER.log(Level.INFO, "Loaded {0} todo entries from {1}", new Object[]{entries.size(), file.getAbsolutePath()});
            return entries;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to load todo entries", e);
            return new ArrayList<>();
        }
    }

    public Path getDataPath() {
        return dataPath;
    }

    public String getTodoFilePath() {
        return dataPath.resolve(TODO_FILE).toString();
    }
}
