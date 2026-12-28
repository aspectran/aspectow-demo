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

import com.aspectran.aspectow.demo.petclinic.model.BaseEntity;
import com.aspectran.aspectow.demo.petclinic.vet.Specialty;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.type.NumericBooleanConverter;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;

/**
 * Domain entity representing a standardized veterinary medical service,
 * procedure, diagnostic test, or vaccination item in the clinic fee schedule.
 *
 * <p>Created: 2026-12-28</p>
 */
@Entity
@Table(name = "medical_services")
@SuppressWarnings("serial")
public class MedicalService extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true)
    @NotBlank
    @Size(max = 30)
    private String code;

    @Column(name = "name", nullable = false)
    @NotBlank
    @Size(max = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    @NotNull
    private MedicalServiceCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "specialty_id")
    private Specialty specialty;

    @Transient
    private Integer specialtyId;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    @NotNull
    @DecimalMin("0.00")
    private BigDecimal unitPrice;

    @Column(name = "duration_minutes", nullable = false)
    @NotNull
    @Min(5)
    private Integer durationMinutes = 30;

    @Column(name = "vaccine_validity_days")
    private Integer vaccineValidityDays;

    @Column(name = "description")
    @Size(max = 255)
    private String description;

    @Convert(converter = NumericBooleanConverter.class)
    @Column(name = "active", nullable = false)
    private boolean active = true;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public MedicalServiceCategory getCategory() {
        return category;
    }

    public void setCategory(MedicalServiceCategory category) {
        this.category = category;
    }

    public Specialty getSpecialty() {
        return specialty;
    }

    public void setSpecialty(Specialty specialty) {
        this.specialty = specialty;
    }

    public Integer getSpecialtyId() {
        if (specialtyId != null) {
            return specialtyId;
        }
        return (specialty != null ? specialty.getId() : null);
    }

    public void setSpecialtyId(Integer specialtyId) {
        this.specialtyId = specialtyId;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Integer getVaccineValidityDays() {
        return vaccineValidityDays;
    }

    public void setVaccineValidityDays(Integer vaccineValidityDays) {
        this.vaccineValidityDays = vaccineValidityDays;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void updateService(@NonNull MedicalService source) {
        this.code = source.getCode();
        this.name = source.getName();
        this.category = source.getCategory();
        this.specialty = source.getSpecialty();
        this.unitPrice = source.getUnitPrice();
        this.durationMinutes = source.getDurationMinutes();
        this.vaccineValidityDays = source.getVaccineValidityDays();
        this.description = source.getDescription();
        this.active = source.isActive();
    }

}
