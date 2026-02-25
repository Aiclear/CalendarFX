package com.calendarfx.app.util;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.Entry;
import com.calendarfx.model.Interval;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

public class EntryData {

    private String id;
    private String title;
    private LocalDate startDate;
    private LocalTime startTime;
    private LocalDate endDate;
    private LocalTime endTime;
    private String zoneId;
    private boolean fullDay;
    private String location;
    private String calendarName;

    public EntryData() {
    }

    public EntryData(Entry<?> entry) {
        this.id = entry.getId();
        this.title = entry.getTitle();
        Interval interval = entry.getInterval();
        this.startDate = interval.getStartDate();
        this.startTime = interval.getStartTime();
        this.endDate = interval.getEndDate();
        this.endTime = interval.getEndTime();
        this.zoneId = interval.getZoneId().getId();
        this.fullDay = entry.isFullDay();
        this.location = entry.getLocation();
        Calendar calendar = entry.getCalendar();
        if (calendar != null) {
            this.calendarName = calendar.getName();
        }
    }

    public Entry<?> toEntry() {
        Entry<?> entry = new Entry<>(this.title, this.id);
        entry.setInterval(
                this.startDate, this.startTime,
                this.endDate, this.endTime,
                ZoneId.of(this.zoneId)
        );
        entry.setFullDay(this.fullDay);
        entry.setLocation(this.location);
        return entry;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getZoneId() {
        return zoneId;
    }

    public void setZoneId(String zoneId) {
        this.zoneId = zoneId;
    }

    public boolean isFullDay() {
        return fullDay;
    }

    public void setFullDay(boolean fullDay) {
        this.fullDay = fullDay;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getCalendarName() {
        return calendarName;
    }

    public void setCalendarName(String calendarName) {
        this.calendarName = calendarName;
    }
}