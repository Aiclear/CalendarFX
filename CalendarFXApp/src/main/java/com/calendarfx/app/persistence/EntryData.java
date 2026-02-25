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

import com.calendarfx.model.Entry;
import com.calendarfx.model.Interval;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

public class EntryData {

    private String id;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalTime startTime;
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
        this.endDate = interval.getEndDate();
        this.startTime = interval.getStartTime();
        this.endTime = interval.getEndTime();
        this.zoneId = interval.getZoneId() != null ? interval.getZoneId().getId() : ZoneId.systemDefault().getId();
        this.fullDay = entry.isFullDay();
        this.location = entry.getLocation();
        this.calendarName = entry.getCalendar() != null ? entry.getCalendar().getName() : null;
    }

    public Entry<?> toEntry() {
        Entry<Object> entry = new Entry<>(title, id);
        ZoneId zone = zoneId != null ? ZoneId.of(zoneId) : ZoneId.systemDefault();
        Interval interval = new Interval(startDate, startTime, endDate, endTime, zone);
        entry.setInterval(interval);
        entry.setFullDay(fullDay);
        entry.setLocation(location);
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

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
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
