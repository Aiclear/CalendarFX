package com.calendarfx.app.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class EntryJsonStorage {

    private static final Logger LOGGER = Logger.getLogger(EntryJsonStorage.class.getName());

    private static final String STORAGE_FILE;
    private static final ObjectMapper objectMapper;

    static {
        String userHome = System.getProperty("user.home");
        STORAGE_FILE = userHome + File.separator + ".calendarfx" + File.separator + "calendar_entries.json";
        
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        
        File dir = new File(STORAGE_FILE).getParentFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        LOGGER.log(Level.INFO, "Storage file path: {0}", STORAGE_FILE);
    }

    private EntryJsonStorage() {
    }

    public static void saveEntries(List<EntryData> entries) {
        try {
            File file = new File(STORAGE_FILE);
            objectMapper.writeValue(file, entries);
            LOGGER.log(Level.INFO, "Saved {0} entries to {1}", new Object[]{entries.size(), STORAGE_FILE});
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save entries to JSON file", e);
        }
    }

    public static List<EntryData> loadEntries() {
        File file = new File(STORAGE_FILE);
        if (!file.exists()) {
            LOGGER.log(Level.INFO, "Storage file does not exist: {0}", STORAGE_FILE);
            return new ArrayList<>();
        }

        try {
            EntryData[] entries = objectMapper.readValue(file, EntryData[].class);
            List<EntryData> result = new ArrayList<>(java.util.Arrays.asList(entries));
            LOGGER.log(Level.INFO, "Loaded {0} entries from {1}", new Object[]{result.size(), STORAGE_FILE});
            return result;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to load entries from JSON file", e);
            return new ArrayList<>();
        }
    }
}
