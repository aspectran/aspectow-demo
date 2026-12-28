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
package com.aspectran.aspectow.demo.petclinic.owner;

/**
 * Classification of clinical visits for electronic medical records (EMR).
 *
 * <p>Created: 2026-12-28</p>
 */
public enum VisitType {

    CHECKUP("Checkup", "visit.type.checkup", "bg-primary-subtle text-primary-emphasis border-primary-subtle"),
    VACCINATION("Vaccination", "visit.type.vaccination", "bg-success-subtle text-success-emphasis border-success-subtle"),
    DENTAL("Dental", "visit.type.dental", "bg-info-subtle text-info-emphasis border-info-subtle"),
    SURGERY("Surgery", "visit.type.surgery", "bg-danger-subtle text-danger-emphasis border-danger-subtle"),
    EMERGENCY("Emergency", "visit.type.emergency", "bg-warning-subtle text-warning-emphasis border-warning-subtle"),
    FOLLOW_UP("Follow-up", "visit.type.followUp", "bg-secondary-subtle text-body-secondary border-secondary-subtle");

    private final String label;
    private final String messageKey;
    private final String badgeClass;

    VisitType(String label, String messageKey, String badgeClass) {
        this.label = label;
        this.messageKey = messageKey;
        this.badgeClass = badgeClass;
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

    public static VisitType parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return VisitType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

}
