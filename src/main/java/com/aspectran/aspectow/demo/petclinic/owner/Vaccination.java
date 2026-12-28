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

import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.model.BaseEntity;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Domain entity representing a pet vaccination record and booster schedule.
 *
 * <p>Created: 2026-12-28</p>
 */
@Entity
@Table(name = "vaccinations")
@SuppressWarnings("serial")
public class Vaccination extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "visit_id")
    private Visit visit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id")
    private MedicalService service;

    @Transient
    private Integer serviceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vet_id")
    private Vet vet;

    @Transient
    private Integer vetId;

    @Column(name = "vaccine_name", nullable = false)
    @NotBlank
    @Size(max = 100)
    private String vaccineName;

    @Column(name = "administered_date", nullable = false)
    @NotNull
    private LocalDate administeredDate;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Column(name = "lot_number")
    @Size(max = 50)
    private String lotNumber;

    @Column(name = "notes")
    @Size(max = 255)
    private String notes;

    public Vaccination() {
        this.administeredDate = LocalDate.now();
    }

    public Pet getPet() {
        return pet;
    }

    public void setPet(Pet pet) {
        this.pet = pet;
    }

    public Visit getVisit() {
        return visit;
    }

    public void setVisit(Visit visit) {
        this.visit = visit;
    }

    public MedicalService getService() {
        return service;
    }

    public void setService(MedicalService service) {
        this.service = service;
    }

    public Integer getServiceId() {
        if (serviceId != null) {
            return serviceId;
        }
        return (service != null ? service.getId() : null);
    }

    public void setServiceId(Integer serviceId) {
        this.serviceId = serviceId;
    }

    public Vet getVet() {
        return vet;
    }

    public void setVet(Vet vet) {
        this.vet = vet;
    }

    public Integer getVetId() {
        if (vetId != null) {
            return vetId;
        }
        return (vet != null ? vet.getId() : null);
    }

    public void setVetId(Integer vetId) {
        this.vetId = vetId;
    }

    public String getVaccineName() {
        return vaccineName;
    }

    public void setVaccineName(String vaccineName) {
        this.vaccineName = vaccineName;
    }

    public LocalDate getAdministeredDate() {
        return administeredDate;
    }

    public void setAdministeredDate(LocalDate administeredDate) {
        this.administeredDate = administeredDate;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public String getLotNumber() {
        return lotNumber;
    }

    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getDueStatus() {
        if (nextDueDate == null) {
            return "RECORDED";
        }
        LocalDate today = LocalDate.now();
        if (nextDueDate.isBefore(today)) {
            return "OVERDUE";
        }
        if (!nextDueDate.isAfter(today.plusDays(30))) {
            return "DUE_SOON";
        }
        return "UP_TO_DATE";
    }

}
