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
package com.aspectran.aspectow.demo.petclinic.catalog;

import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.Nullable;

/**
 * Categories for veterinary medical services and fee catalog items.
 *
 * <p>Created: 2026-12-28</p>
 */
public enum MedicalServiceCategory {

    CONSULTATION("Consultation", "service.category.consultation", "bg-primary-subtle text-primary-emphasis border-primary-subtle"),
    VACCINATION("Vaccination", "service.category.vaccination", "bg-success-subtle text-success-emphasis border-success-subtle"),
    DIAGNOSTIC("Diagnostic", "service.category.diagnostic", "bg-info-subtle text-info-emphasis border-info-subtle"),
    DENTAL("Dental", "service.category.dental", "bg-warning-subtle text-warning-emphasis border-warning-subtle"),
    SURGERY("Surgery", "service.category.surgery", "bg-danger-subtle text-danger-emphasis border-danger-subtle"),
    MEDICATION("Medication", "service.category.medication", "bg-secondary-subtle text-secondary-emphasis border-secondary-subtle");

    private final String label;
    private final String messageKey;
    private final String badgeClass;

    MedicalServiceCategory(String label, String messageKey, String badgeClass) {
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

    /**
     * Parses a category name safely, returning {@code null} when blank or unrecognized.
     * @param value the raw category string
     * @return the matching {@link MedicalServiceCategory}, or {@code null}
     */
    @Nullable
    public static MedicalServiceCategory parse(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return MedicalServiceCategory.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

}
