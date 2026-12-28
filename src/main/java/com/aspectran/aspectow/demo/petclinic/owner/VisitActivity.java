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

import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.appointment.Appointment;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.common.validation.DefaultValidator;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Activity handling clinical visit recording, treatment item entry with
 * automatic invoice issuance, and visit detail views.
 */
@Component("/owners/${ownerId}/pets/${petId}/visits")
public class VisitActivity {

    private final OwnerDao ownerDao;
    private final VisitDao visitDao;
    private final VisitService visitService;
    private final VetDao vetDao;
    private final MedicalServiceDao medicalServiceDao;
    private final AppointmentDao appointmentDao;
    private final InvoiceDao invoiceDao;
    private final ClinicSessionHolder clinicSessionHolder;
    private final DefaultValidator validator;

    @Autowired
    public VisitActivity(OwnerDao ownerDao,
                           VisitDao visitDao,
                           VisitService visitService,
                           VetDao vetDao,
                           MedicalServiceDao medicalServiceDao,
                           AppointmentDao appointmentDao,
                           InvoiceDao invoiceDao,
                           ClinicSessionHolder clinicSessionHolder,
                           DefaultValidator validator) {
        this.ownerDao = ownerDao;
        this.visitDao = visitDao;
        this.visitService = visitService;
        this.vetDao = vetDao;
        this.medicalServiceDao = medicalServiceDao;
        this.appointmentDao = appointmentDao;
        this.invoiceDao = invoiceDao;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
    }

    @RequestToGet("/new")
    @Dispatch("pets/createOrUpdateVisitForm")
    public void initNewVisitForm(@NonNull Translet translet,
                                 @NonNull Integer ownerId,
                                 @NonNull Integer petId,
                                 Integer appointmentId) {
        ClinicSession session = clinicSessionHolder.requireStaff();
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);
        Visit visit = new Visit();
        visit.setWeightKg(pet.getWeightKg());
        if (session.getVetId() != null) {
            visit.setVetId(session.getVetId());
        }

        Appointment appointment = null;
        if (appointmentId != null) {
            Appointment candidate = appointmentDao.findById(appointmentId);
            if (candidate != null && Objects.equals(candidate.getPet().getId(), petId)) {
                appointment = candidate;
                visit.setAppointmentId(candidate.getId());
                if (candidate.getVet() != null) {
                    visit.setVetId(candidate.getVet().getId());
                }
                visit.setChiefComplaint(candidate.getReason());
            }
        }

        populateVisitFormModel(translet, owner, pet, visit, appointment);
    }

    @RequestToPost("/new")
    public void processNewVisitForm(@NonNull Translet translet,
                                    @NonNull Integer ownerId,
                                    @NonNull Integer petId,
                                    Visit visit,
                                    Integer[] itemServiceIds,
                                    Integer[] itemQuantities,
                                    String[] itemUnitPrices,
                                    String[] itemNotes,
                                    BigDecimal discountAmount) {
        ClinicSession session = clinicSessionHolder.requireStaff();
        if (visit == null) {
            visit = new Visit();
        }

        ValidationResult result = validator.validate(visit);
        if (result.hasErrors()) {
            Owner owner = findOwner(ownerId, petId);
            Pet pet = owner.getPet(petId);
            Appointment appointment = (visit.getAppointmentId() != null)
                    ? appointmentDao.findById(visit.getAppointmentId()) : null;
            translet.setAttribute("errors", result.getErrors());
            populateVisitFormModel(translet, owner, pet, visit, appointment);
            translet.dispatch("pets/createOrUpdateVisitForm");
            return;
        }

        List<VisitService.TreatmentItemInput> items = parseTreatmentItems(
                itemServiceIds, itemQuantities, itemUnitPrices, itemNotes);

        VisitService.VisitRecordResult recorded = visitService.recordVisit(
                ownerId, petId, visit, items, discountAmount, session);

        if (recorded.invoice() != null) {
            translet.getOutputFlashMap().put("message",
                    "Clinical visit saved and invoice " + recorded.invoice().getInvoiceNo() + " issued.");
            translet.redirect("/billing/invoices/" + recorded.invoice().getId());
        } else {
            translet.getOutputFlashMap().put("message", "Your visit has been saved");
            translet.redirect("/owners/" + ownerId + "/pets/" + petId);
        }
    }

    @RequestToGet("/${visitId}")
    @Dispatch("pets/visitDetail")
    public void showVisit(@NonNull Translet translet,
                          @NonNull Integer ownerId,
                          @NonNull Integer petId,
                          @NonNull Integer visitId) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);
        Visit visit = visitDao.findById(visitId);
        if (visit == null || visit.getPet() == null || !Objects.equals(visit.getPet().getId(), petId)) {
            throw new IllegalArgumentException("Visit ID not found: " + visitId);
        }
        Invoice invoice = invoiceDao.findByVisitId(visitId);

        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("visit", visit);
        translet.setAttribute("invoice", invoice);
    }

    private void populateVisitFormModel(@NonNull Translet translet,
                                        @NonNull Owner owner,
                                        @NonNull Pet pet,
                                        @NonNull Visit visit,
                                        Appointment appointment) {
        List<MedicalService> services = medicalServiceDao.findActiveAll();
        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("visit", visit);
        translet.setAttribute("appointment", appointment);
        translet.setAttribute("visitTypes", VisitType.values());
        translet.setAttribute("vets", vetDao.findAll(PageQuery.of(1, 50)));
        translet.setAttribute("services", services);
        translet.setAttribute("detailedVisits", visitDao.findByPetId(pet.getId()));
    }

    @NonNull
    private static List<VisitService.TreatmentItemInput> parseTreatmentItems(Integer[] serviceIds,
                                                                             Integer[] quantities,
                                                                             String[] unitPrices,
                                                                             String[] notes) {
        List<VisitService.TreatmentItemInput> items = new ArrayList<>();
        if (serviceIds == null) {
            return items;
        }
        for (int i = 0; i < serviceIds.length; i++) {
            Integer serviceId = serviceIds[i];
            if (serviceId == null) {
                continue;
            }
            Integer qty = (quantities != null && i < quantities.length && quantities[i] != null && quantities[i] > 0)
                    ? quantities[i] : 1;
            BigDecimal price = null;
            if (unitPrices != null && i < unitPrices.length && StringUtils.hasText(unitPrices[i])) {
                try {
                    price = new BigDecimal(unitPrices[i].trim());
                } catch (NumberFormatException ignored) {
                }
            }
            String note = (notes != null && i < notes.length) ? notes[i] : null;
            items.add(new VisitService.TreatmentItemInput(serviceId, qty, price, note));
        }
        return items;
    }

    @NonNull
    private Owner findOwner(int ownerId, int petId) {
        Owner owner = ownerDao.findById(ownerId, petId);
        if (owner == null) {
            throw new IllegalArgumentException("Owner ID not found: " + ownerId);
        }
        if (owner.getPet(petId) == null) {
            throw new IllegalArgumentException("Pet ID not found: " + petId);
        }
        return owner;
    }

}
