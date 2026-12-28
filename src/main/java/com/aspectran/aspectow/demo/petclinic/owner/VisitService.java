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

import com.aspectran.aspectow.demo.petclinic.account.ClinicAccessDeniedException;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.appointment.Appointment;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentStatus;
import com.aspectran.aspectow.demo.petclinic.billing.BillingService;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceCategory;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.tx.Transactional;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Service coordinating clinical EMR visit recording, pet weight synchronization,
 * automatic vaccination history creation, appointment completion, and invoice issuance.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class VisitService {

    private final OwnerDao ownerDao;
    private final VisitDao visitDao;
    private final VetDao vetDao;
    private final MedicalServiceDao medicalServiceDao;
    private final AppointmentDao appointmentDao;
    private final VaccinationDao vaccinationDao;
    private final BillingService billingService;

    @Autowired
    public VisitService(OwnerDao ownerDao,
                        VisitDao visitDao,
                        VetDao vetDao,
                        MedicalServiceDao medicalServiceDao,
                        AppointmentDao appointmentDao,
                        VaccinationDao vaccinationDao,
                        BillingService billingService) {
        this.ownerDao = ownerDao;
        this.visitDao = visitDao;
        this.vetDao = vetDao;
        this.medicalServiceDao = medicalServiceDao;
        this.appointmentDao = appointmentDao;
        this.vaccinationDao = vaccinationDao;
        this.billingService = billingService;
    }

    public record VisitRecordResult(Visit visit, Invoice invoice, int vaccinationsCreated) {
    }

    public record TreatmentItemInput(Integer serviceId, Integer quantity, BigDecimal unitPrice, String notes) {
    }

    @Transactional
    public VisitRecordResult recordVisit(int ownerId,
                                         int petId,
                                         @NonNull Visit visitForm,
                                         List<TreatmentItemInput> itemInputs,
                                         BigDecimal discountAmount,
                                         @NonNull ClinicSession actor) {
        if (!actor.isStaff()) {
            throw new ClinicAccessDeniedException("Only clinic staff can record clinical visits.");
        }

        Owner owner = ownerDao.findById(ownerId, petId);
        if (owner == null || owner.getPet(petId) == null) {
            throw new IllegalArgumentException("Owner or pet not found.");
        }
        Pet pet = owner.getPet(petId);

        Integer resolvedVetId = (visitForm.getVetId() != null ? visitForm.getVetId() : actor.getVetId());
        Vet vet = (resolvedVetId != null ? vetDao.findById(resolvedVetId) : null);

        Appointment appointment = null;
        if (visitForm.getAppointmentId() != null) {
            appointment = appointmentDao.findById(visitForm.getAppointmentId());
            if (appointment == null || !Objects.equals(appointment.getPet().getId(), petId)) {
                throw new IllegalArgumentException("Invalid appointment selected for this pet.");
            }
            if (vet == null) {
                vet = appointment.getVet();
            }
        }

        Visit visit = new Visit();
        visit.setPet(pet);
        visit.setVet(vet);
        visit.setAppointment(appointment);
        visit.setDate(visitForm.getDate() != null ? visitForm.getDate() : LocalDate.now());
        visit.setVisitType(visitForm.getVisitType() != null ? visitForm.getVisitType() : VisitType.CHECKUP);
        visit.setWeightKg(visitForm.getWeightKg());
        visit.setTemperatureC(visitForm.getTemperatureC());
        visit.setChiefComplaint(trimToNull(visitForm.getChiefComplaint()));
        visit.setDiagnosis(trimToNull(visitForm.getDiagnosis()));
        visit.setDescription(visitForm.getDescription().trim());
        visit.setPrescriptionNotes(trimToNull(visitForm.getPrescriptionNotes()));
        visit.setFollowUpDate(visitForm.getFollowUpDate());

        if (itemInputs != null) {
            for (TreatmentItemInput input : itemInputs) {
                if (input == null || input.serviceId() == null) {
                    continue;
                }
                MedicalService service = medicalServiceDao.findById(input.serviceId());
                if (service == null) {
                    continue;
                }
                int qty = (input.quantity() != null && input.quantity() > 0) ? input.quantity() : 1;
                BigDecimal price = (input.unitPrice() != null && input.unitPrice().compareTo(BigDecimal.ZERO) >= 0)
                        ? input.unitPrice().setScale(2, RoundingMode.HALF_UP)
                        : service.getUnitPrice().setScale(2, RoundingMode.HALF_UP);

                VisitItem item = new VisitItem();
                item.setService(service);
                item.setServiceName(service.getName());
                item.setQuantity(qty);
                item.setUnitPrice(price);
                item.setNotes(trimToNull(input.notes()));
                item.recalculateLineTotal();
                visit.addItem(item);
            }
        }

        visitDao.save(visit);
        pet.getVisits().add(visit);

        if (visit.getWeightKg() != null) {
            pet.setWeightKg(visit.getWeightKg());
            ownerDao.save(owner);
        }

        int vaccinationsCreated = 0;
        for (VisitItem item : visit.getItems()) {
            MedicalService service = item.getService();
            if (service.getCategory() == MedicalServiceCategory.VACCINATION) {
                Vaccination vaccination = new Vaccination();
                vaccination.setPet(pet);
                vaccination.setVisit(visit);
                vaccination.setService(service);
                vaccination.setVet(vet);
                vaccination.setVaccineName(service.getName());
                vaccination.setAdministeredDate(visit.getDate());
                if (service.getVaccineValidityDays() != null && service.getVaccineValidityDays() > 0) {
                    vaccination.setNextDueDate(visit.getDate().plusDays(service.getVaccineValidityDays()));
                }
                vaccination.setNotes(StringUtils.hasText(item.getNotes())
                        ? item.getNotes()
                        : "Recorded via clinical visit #" + visit.getId());
                vaccinationDao.save(vaccination);
                vaccinationsCreated++;
            }
        }

        if (appointment != null && appointment.getStatus().canTransitionTo(AppointmentStatus.COMPLETED)) {
            appointment.setStatus(AppointmentStatus.COMPLETED);
            appointment.setUpdatedAt(LocalDateTime.now());
            appointment.syncActiveSlotKey();
            appointmentDao.save(appointment);
        }

        Invoice invoice = null;
        if (!visit.getItems().isEmpty()) {
            invoice = billingService.createInvoiceForVisit(visit, owner, discountAmount, null);
        }

        return new VisitRecordResult(visit, invoice, vaccinationsCreated);
    }

    @Nullable
    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

}
