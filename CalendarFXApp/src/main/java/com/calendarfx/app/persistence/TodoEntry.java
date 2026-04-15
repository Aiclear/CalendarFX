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

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

public class TodoEntry {

    private String id;
    private String title;
    private String location;
    private String startDate;
    private String startTime;
    private String endDate;
    private String endTime;
    private String zoneId;
    private boolean fullDay;
    private String calendarName;
    private String minimumDurationMinutes;

    public TodoEntry() {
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

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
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

    public String getCalendarName() {
        return calendarName;
    }

    public void setCalendarName(String calendarName) {
        this.calendarName = calendarName;
    }

    public String getMinimumDurationMinutes() {
        return minimumDurationMinutes;
    }

    public void setMinimumDurationMinutes(String minimumDurationMinutes) {
        this.minimumDurationMinutes = minimumDurationMinutes;
    }

    public LocalDate getStartDateAsLocalDate() {
        return startDate != null ? LocalDate.parse(startDate) : LocalDate.now();
    }

    public LocalDate getEndDateAsLocalDate() {
        return endDate != null ? LocalDate.parse(endDate) : LocalDate.now();
    }

    public LocalTime getStartTimeAsLocalTime() {
        return startTime != null ? LocalTime.parse(startTime) : LocalTime.of(12, 0);
    }

    public LocalTime getEndTimeAsLocalTime() {
        return endTime != null ? LocalTime.parse(endTime) : LocalTime.of(13, 0);
    }

    public ZoneId getZoneIdAsZoneId() {
        return zoneId != null ? ZoneId.of(zoneId) : ZoneId.systemDefault();
    }

    public Duration getMinimumDurationAsDuration() {
        if (minimumDurationMinutes != null) {
            try {
                return Duration.ofMinutes(Long.parseLong(minimumDurationMinutes));
            } catch (NumberFormatException e) {
                return Duration.ofMinutes(15);
            }
        }
        return Duration.ofMinutes(15);
    }
}
