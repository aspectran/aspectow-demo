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
 * Biological gender options for a {@link Pet}.
 *
 * <p>Created: 2026-12-28</p>
 */
public enum PetGender {

    MALE("Male", "pet.gender.male"),
    FEMALE("Female", "pet.gender.female"),
    UNKNOWN("Unknown", "pet.gender.unknown");

    private final String label;
    private final String messageKey;

    PetGender(String label, String messageKey) {
        this.label = label;
        this.messageKey = messageKey;
    }

    public String getLabel() {
        return label;
    }

    public String getMessageKey() {
        return messageKey;
    }

}
