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
package com.aspectran.aspectow.demo.petclinic.account;

/**
 * User roles within the PetClinic application.
 *
 * <p>Created: 2026-12-28</p>
 */
public enum ClinicRole {

    OWNER("Owner", "role.owner", "bg-info-subtle text-info-emphasis border-info-subtle"),
    VET("Veterinarian", "role.vet", "bg-success-subtle text-success-emphasis border-success-subtle"),
    ADMIN("Administrator", "role.admin", "bg-warning-subtle text-warning-emphasis border-warning-subtle");

    private final String label;
    private final String messageKey;
    private final String badgeClass;

    ClinicRole(String label, String messageKey, String badgeClass) {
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

    public boolean isStaff() {
        return (this == VET || this == ADMIN);
    }

}
