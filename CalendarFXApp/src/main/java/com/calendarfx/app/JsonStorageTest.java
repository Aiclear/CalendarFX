package com.calendarfx.app;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.Entry;
import com.calendarfx.app.util.EntryData;
import com.calendarfx.app.util.EntryJsonStorage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class JsonStorageTest {

    private static final Logger LOGGER = Logger.getLogger(JsonStorageTest.class.getName());

    public static void main(String[] args) {
        LOGGER.info("Starting JSON storage test...");

        Calendar testCalendar = new Calendar("TestCalendar");

        Entry<String> entry1 = new Entry<>("Test Entry 1");
        entry1.setInterval(LocalDate.now(), LocalTime.of(9, 0), LocalDate.now(), LocalTime.of(10, 0));
        testCalendar.addEntry(entry1);
        LOGGER.log(Level.INFO, "Added entry: id={0}, title={1}, interval={2}",
                new Object[]{entry1.getId(), entry1.getTitle(), entry1.getInterval()});

        Entry<String> entry2 = new Entry<>("Test Entry 2");
        entry2.setInterval(LocalDate.now().plusDays(1), LocalTime.of(14, 0), LocalDate.now().plusDays(1), LocalTime.of(15, 0));
        testCalendar.addEntry(entry2);
        LOGGER.log(Level.INFO, "Added entry: id={0}, title={1}, interval={2}",
                new Object[]{entry2.getId(), entry2.getTitle(), entry2.getInterval()});

        LOGGER.info("Testing findEntries...");
        LocalDate startDate = LocalDate.now().minusYears(10);
        LocalDate endDate = LocalDate.now().plusYears(10);
        ZoneId zoneId = ZoneId.systemDefault();

        Map<LocalDate, List<Entry<?>>> entriesMap = testCalendar.findEntries(startDate, endDate, zoneId);
        LOGGER.log(Level.INFO, "findEntries returned map with {0} days", entriesMap.size());

        List<EntryData> allEntries = new ArrayList<>();
        for (List<Entry<?>> entries : entriesMap.values()) {
            for (Entry<?> entry : entries) {
                LOGGER.log(Level.INFO, "Found entry: id={0}, title={1}",
                        new Object[]{entry.getId(), entry.getTitle()});
                allEntries.add(new EntryData(entry));
            }
        }

        LOGGER.log(Level.INFO, "Total entries found: {0}", allEntries.size());

        LOGGER.info("Saving entries to JSON...");
        EntryJsonStorage.saveEntries(allEntries);

        LOGGER.info("Loading entries from JSON...");
        List<EntryData> loaded = EntryJsonStorage.loadEntries();
        LOGGER.log(Level.INFO, "Loaded {0} entries", loaded.size());

        for (EntryData data : loaded) {
            LOGGER.log(Level.INFO, "Loaded entry: id={0}, title={1}",
                    new Object[]{data.getId(), data.getTitle()});
        }

        LOGGER.info("Test completed!");
    }
}
