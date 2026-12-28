/*
 * Copyright (c) 2018-present The Aspectran Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aspectran.aspectow.demo.petclinic.vet;

import com.aspectran.aspectow.demo.petclinic.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.hibernate.type.NumericBooleanConverter;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Domain entity representing a veterinarian's recurring weekly working schedule.
 *
 * <p>Created: 2026-12-28</p>
 */
@Entity
@Table(name = "vet_schedules")
@SuppressWarnings("serial")
public class VetSchedule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vet_id", nullable = false)
    private Vet vet;

    @Column(name = "day_of_week", nullable = false)
    @NotNull
    @Min(1)
    @Max(7)
    private Integer dayOfWeek;

    @Column(name = "start_time", nullable = false)
    @NotBlank
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$")
    private String startTime;

    @Column(name = "end_time", nullable = false)
    @NotBlank
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$")
    private String endTime;

    @Column(name = "break_start")
    @Pattern(regexp = "^$|^([01]\\d|2[0-3]):[0-5]\\d$")
    private String breakStart;

    @Column(name = "break_end")
    @Pattern(regexp = "^$|^([01]\\d|2[0-3]):[0-5]\\d$")
    private String breakEnd;

    @Column(name = "slot_minutes", nullable = false)
    @NotNull
    @Min(10)
    @Max(120)
    private Integer slotMinutes = 30;

    @Convert(converter = NumericBooleanConverter.class)
    @Column(name = "available", nullable = false)
    private boolean available = true;

    public Vet getVet() {
        return vet;
    }

    public void setVet(Vet vet) {
        this.vet = vet;
    }

    public Integer getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(Integer dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public DayOfWeek getDayOfWeekEnum() {
        return (dayOfWeek != null ? DayOfWeek.of(dayOfWeek) : null);
    }

    public String getShortDayName() {
        return getShortDayName(Locale.ENGLISH);
    }

    public String getShortDayName(Locale locale) {
        DayOfWeek dow = getDayOfWeekEnum();
        return (dow != null ? dow.getDisplayName(TextStyle.SHORT, locale != null ? locale : Locale.ENGLISH) : "");
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getBreakStart() {
        return breakStart;
    }

    public void setBreakStart(String breakStart) {
        this.breakStart = breakStart;
    }

    public String getBreakEnd() {
        return breakEnd;
    }

    public void setBreakEnd(String breakEnd) {
        this.breakEnd = breakEnd;
    }

    public Integer getSlotMinutes() {
        return slotMinutes;
    }

    public void setSlotMinutes(Integer slotMinutes) {
        this.slotMinutes = slotMinutes;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

}
