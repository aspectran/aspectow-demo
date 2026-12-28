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
package com.aspectran.aspectow.demo.petclinic.appointment;

import com.aspectran.utils.StringUtils;

/**
 * Lifecycle statuses for a veterinary {@link Appointment}.
 *
 * <p>Created: 2026-12-28</p>
 */
public enum AppointmentStatus {

    REQUESTED("Requested", "appointment.status.requested",
            "bg-warning-subtle text-warning-emphasis border-warning-subtle", true),
    CONFIRMED("Confirmed", "appointment.status.confirmed",
            "bg-primary-subtle text-primary-emphasis border-primary-subtle", true),
    CHECKED_IN("Checked In", "appointment.status.checkedIn",
            "bg-info-subtle text-info-emphasis border-info-subtle", true),
    IN_PROGRESS("In Progress", "appointment.status.inProgress",
            "bg-primary text-white border-primary", true),
    COMPLETED("Completed", "appointment.status.completed",
            "bg-success-subtle text-success-emphasis border-success-subtle", false),
    CANCELLED("Cancelled", "appointment.status.cancelled",
            "bg-secondary-subtle text-secondary-emphasis border-secondary-subtle", false),
    NO_SHOW("No Show", "appointment.status.noShow",
            "bg-danger-subtle text-danger-emphasis border-danger-subtle", false);

    private final String label;
    private final String messageKey;
    private final String badgeClass;
    private final boolean active;

    AppointmentStatus(String label, String messageKey, String badgeClass, boolean active) {
        this.label = label;
        this.messageKey = messageKey;
        this.badgeClass = badgeClass;
        this.active = active;
    }

    public String getLabel() {
        return label;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isCancellable() {
        return (this == REQUESTED || this == CONFIRMED || this == CHECKED_IN);
    }

    public boolean canTransitionTo(AppointmentStatus next) {
        if (next == null || next == this) {
            return false;
        }
        return switch (this) {
            case REQUESTED -> (next == CONFIRMED || next == CHECKED_IN || next == CANCELLED);
            case CONFIRMED -> (next == CHECKED_IN || next == IN_PROGRESS || next == CANCELLED || next == NO_SHOW);
            case CHECKED_IN -> (next == IN_PROGRESS || next == COMPLETED || next == CANCELLED);
            case IN_PROGRESS -> (next == COMPLETED || next == CANCELLED);
            case COMPLETED, CANCELLED, NO_SHOW -> false;
        };
    }

    public static AppointmentStatus parse(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return AppointmentStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

}
