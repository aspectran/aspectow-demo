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

import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.common.validation.DefaultValidator;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.owner.Visit;
import com.aspectran.aspectow.demo.petclinic.owner.VisitDao;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Action;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.core.component.bean.annotation.Transform;
import com.aspectran.core.context.rule.type.FormatType;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for appointment booking, time-slot lookup, owner appointment history,
 * and front-desk appointment management.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentDao appointmentDao;
    private final OwnerDao ownerDao;
    private final VetDao vetDao;
    private final MedicalServiceDao medicalServiceDao;
    private final VisitDao visitDao;
    private final InvoiceDao invoiceDao;
    private final ClinicSessionHolder clinicSessionHolder;
    private final DefaultValidator validator;

    @Autowired
    public AppointmentController(AppointmentService appointmentService,
                                 AppointmentDao appointmentDao,
                                 OwnerDao ownerDao,
                                 VetDao vetDao,
                                 MedicalServiceDao medicalServiceDao,
                                 VisitDao visitDao,
                                 InvoiceDao invoiceDao,
                                 ClinicSessionHolder clinicSessionHolder,
                                 DefaultValidator validator) {
        this.appointmentService = appointmentService;
        this.appointmentDao = appointmentDao;
        this.ownerDao = ownerDao;
        this.vetDao = vetDao;
        this.medicalServiceDao = medicalServiceDao;
        this.visitDao = visitDao;
        this.invoiceDao = invoiceDao;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
    }

    @RequestToGet("/appointments/available-slots")
    @Transform(FormatType.JSON)
    @Action("result")
    public Map<String, Object> availableSlots(Integer vetId, String date) {
        if (vetId == null || !StringUtils.hasText(date)) {
            return Map.of("slots", Collections.emptyList());
        }
        try {
            LocalDate parsedDate = LocalDate.parse(date.trim());
            List<TimeSlot> slots = appointmentService.getAvailableSlots(vetId, parsedDate);
            return Map.of("vetId", vetId, "date", parsedDate.toString(), "slots", slots);
        } catch (DateTimeParseException e) {
            return Map.of("slots", Collections.emptyList());
        }
    }

    @RequestToGet("/appointments")
    @Dispatch("appointments/list")
    public void listMyAppointments(@NonNull Translet translet, String status) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        if (session.isStaff()) {
            translet.redirect("/desk/appointments");
            return;
        }
        if (session.getOwnerId() == null) {
            translet.redirect("/");
            return;
        }

        AppointmentStatus selectedStatus = AppointmentStatus.parse(status);
        PageQuery pageQuery = PageQuery.of(translet, 10);
        List<Appointment> appointments = appointmentDao.findByOwner(session.getOwnerId(), pageQuery, selectedStatus);
        if (appointments.isEmpty() && pageQuery.getNumber() > 1) {
            int lastPage = pageQuery.getTotalPages() > 0 ? pageQuery.getTotalPages() : pageQuery.getNumber() - 1;
            pageQuery = PageQuery.of(lastPage, pageQuery.getSize());
            appointments = appointmentDao.findByOwner(session.getOwnerId(), pageQuery, selectedStatus);
        }

        translet.setAttribute("appointments", appointments);
        translet.setAttribute("pageInfo", pageQuery);
        translet.setAttribute("statuses", AppointmentStatus.values());
        translet.setAttribute("selectedStatus", selectedStatus);
    }

    @RequestToGet("/desk/appointments")
    @Dispatch("desk/appointments")
    public void deskAppointments(@NonNull Translet translet,
                                 String date,
                                 String status,
                                 Integer vetId,
                                 String keyword) {
        clinicSessionHolder.requireStaff();

        LocalDate today = LocalDate.now();
        LocalDate filterDate;
        String dateMode;
        if ("all".equalsIgnoreCase(date)) {
            filterDate = null;
            dateMode = "all";
        } else if (StringUtils.hasText(date)) {
            try {
                filterDate = LocalDate.parse(date.trim());
                dateMode = filterDate.toString();
            } catch (DateTimeParseException e) {
                filterDate = today;
                dateMode = today.toString();
            }
        } else {
            filterDate = today;
            dateMode = today.toString();
        }

        AppointmentStatus selectedStatus = AppointmentStatus.parse(status);
        PageQuery pageQuery = PageQuery.of(translet, 10);
        List<Appointment> appointments = appointmentDao.findForDesk(
                pageQuery, filterDate, selectedStatus, vetId, keyword);
        if (appointments.isEmpty() && pageQuery.getNumber() > 1) {
            int lastPage = pageQuery.getTotalPages() > 0 ? pageQuery.getTotalPages() : pageQuery.getNumber() - 1;
            pageQuery = PageQuery.of(lastPage, pageQuery.getSize());
            appointments = appointmentDao.findForDesk(
                    pageQuery, filterDate, selectedStatus, vetId, keyword);
        }

        translet.setAttribute("appointments", appointments);
        translet.setAttribute("pageInfo", pageQuery);
        translet.setAttribute("statuses", AppointmentStatus.values());
        translet.setAttribute("vets", vetDao.findAll(PageQuery.of(1, 50)));
        translet.setAttribute("selectedDate", filterDate);
        translet.setAttribute("dateMode", dateMode);
        translet.setAttribute("today", today);
        translet.setAttribute("selectedStatus", selectedStatus);
        translet.setAttribute("selectedVetId", vetId);
        translet.setAttribute("keyword", keyword);

        Map<AppointmentStatus, Long> apptCounts = appointmentDao.countGroupByStatus(today);
        long todayTotal = apptCounts.values().stream().mapToLong(Long::longValue).sum();
        translet.setAttribute("todayTotal", todayTotal);
        translet.setAttribute("todayRequested", apptCounts.getOrDefault(AppointmentStatus.REQUESTED, 0L));
        translet.setAttribute("todayConfirmed", apptCounts.getOrDefault(AppointmentStatus.CONFIRMED, 0L));
        translet.setAttribute("todayCheckedIn", apptCounts.getOrDefault(AppointmentStatus.CHECKED_IN, 0L));
        translet.setAttribute("todayCompleted", apptCounts.getOrDefault(AppointmentStatus.COMPLETED, 0L));
    }

    @RequestToGet("/appointments/new")
    @Dispatch("appointments/newForm")
    public void initBookingForm(@NonNull Translet translet,
                                Integer ownerId,
                                Integer petId,
                                Integer vetId,
                                Integer serviceId,
                                String appointmentDate) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        AppointmentForm form = new AppointmentForm();

        if (session.isOwner()) {
            form.setOwnerId(session.getOwnerId());
        } else if (ownerId != null) {
            form.setOwnerId(ownerId);
        }
        form.setPetId(petId);
        form.setVetId(vetId);
        form.setServiceId(serviceId);

        LocalDate date = LocalDate.now();
        if (StringUtils.hasText(appointmentDate)) {
            try {
                date = LocalDate.parse(appointmentDate.trim());
            } catch (DateTimeParseException ignored) {
            }
        }
        form.setAppointmentDate(date);

        populateBookingModel(translet, session, form);
    }

    @RequestToPost("/appointments/confirm")
    public void confirmBooking(@NonNull Translet translet, @NonNull AppointmentForm form) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        if (session.isOwner()) {
            form.setOwnerId(session.getOwnerId());
        }

        ValidationResult result = validator.validate(form);
        if (form.getAppointmentDate() != null && form.getAppointmentDate().isBefore(LocalDate.now())) {
            result.putError("appointmentDate",
                    translet.getMessage("appointment.validation.pastDate", "Appointment date cannot be in the past"));
        }

        Owner owner = (form.getOwnerId() != null ? ownerDao.findById(form.getOwnerId()) : null);
        Pet pet = (owner != null && form.getPetId() != null ? owner.getPet(form.getPetId()) : null);
        if (form.getPetId() != null && pet == null) {
            result.putError("petId", "Selected pet does not belong to this owner.");
        }

        Vet vet = (form.getVetId() != null ? vetDao.findById(form.getVetId()) : null);
        if (form.getVetId() != null && vet == null) {
            result.putError("vetId", "Selected veterinarian was not found.");
        }

        if (!result.hasErrors() && vet != null && form.getAppointmentDate() != null) {
            List<TimeSlot> slots = appointmentService.getAvailableSlots(vet.getId(), form.getAppointmentDate());
            boolean available = slots.stream()
                    .anyMatch(s -> s.getTime().equals(form.getAppointmentTime()) && s.isAvailable());
            if (!available) {
                result.putError("appointmentTime",
                        translet.getMessage("appointment.validation.slotUnavailable",
                                "Selected time slot is not available."));
            }
        }

        if (result.hasErrors()) {
            translet.setAttribute("errors", result.getErrors());
            populateBookingModel(translet, session, form);
            translet.dispatch("appointments/newForm");
            return;
        }

        MedicalService service = (form.getServiceId() != null ? medicalServiceDao.findById(form.getServiceId()) : null);
        translet.setAttribute("form", form);
        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("vet", vet);
        translet.setAttribute("service", service);
        translet.dispatch("appointments/confirmForm");
    }

    @RequestToPost("/appointments/submit")
    public void submitBooking(@NonNull Translet translet, @NonNull AppointmentForm form) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        if (session.isOwner()) {
            form.setOwnerId(session.getOwnerId());
        }

        ValidationResult result = validator.validate(form);
        if (result.hasErrors()) {
            translet.setAttribute("errors", result.getErrors());
            populateBookingModel(translet, session, form);
            translet.dispatch("appointments/newForm");
            return;
        }

        try {
            Appointment created = appointmentService.bookAppointment(form, session);
            translet.getOutputFlashMap().put("message",
                    "Appointment booked successfully (" + created.getAppointmentNo() + ")");
            translet.redirect("/appointments/" + created.getId());
        } catch (SlotConflictException e) {
            ValidationResult conflictResult = new ValidationResult();
            conflictResult.putError("appointmentTime", e.getMessage());
            translet.setAttribute("errors", conflictResult.getErrors());
            translet.setAttribute("error", e.getMessage());
            populateBookingModel(translet, session, form);
            translet.dispatch("appointments/newForm");
        }
    }

    @RequestToGet("/appointments/${appointmentId}")
    @Dispatch("appointments/detail")
    public void viewAppointment(@NonNull Translet translet, @NonNull Integer appointmentId) {
        Appointment appointment = appointmentDao.findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment ID not found: " + appointmentId);
        }
        clinicSessionHolder.assertOwnerAccess(appointment.getOwner().getId());

        Visit linkedVisit = visitDao.findByAppointmentId(appointmentId);
        Invoice linkedInvoice = (linkedVisit != null ? invoiceDao.findByVisitId(linkedVisit.getId()) : null);

        translet.setAttribute("appointment", appointment);
        translet.setAttribute("linkedVisit", linkedVisit);
        translet.setAttribute("linkedInvoice", linkedInvoice);
    }

    @RequestToPost("/appointments/${appointmentId}/status")
    public void updateStatus(@NonNull Translet translet,
                             @NonNull Integer appointmentId,
                             String targetStatus,
                             String notes,
                             String returnTo,
                             String date,
                             String statusFilter) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        AppointmentStatus nextStatus = AppointmentStatus.parse(targetStatus);
        if (nextStatus == null) {
            translet.getOutputFlashMap().put("error", "Invalid appointment status.");
            translet.redirect("/appointments/" + appointmentId);
            return;
        }

        try {
            Appointment updated = appointmentService.transitionStatus(appointmentId, nextStatus, notes, session);
            translet.getOutputFlashMap().put("message",
                    "Appointment " + updated.getAppointmentNo() + " status updated to " + nextStatus.getLabel() + ".");
        } catch (IllegalStateException e) {
            translet.getOutputFlashMap().put("error", e.getMessage());
        }

        if ("desk".equals(returnTo) && session.isStaff()) {
            Map<String, String> params = new LinkedHashMap<>();
            if (StringUtils.hasText(date)) {
                params.put("date", date);
            }
            if (StringUtils.hasText(statusFilter)) {
                params.put("status", statusFilter);
            }
            translet.redirect("/desk/appointments", params.isEmpty() ? null : params);
        } else {
            translet.redirect("/appointments/" + appointmentId);
        }
    }

    private void populateBookingModel(@NonNull Translet translet,
                                      @NonNull ClinicSession session,
                                      @NonNull AppointmentForm form) {
        List<Vet> vets = vetDao.findAll(PageQuery.of(1, 50));
        if (form.getVetId() == null && !vets.isEmpty()) {
            form.setVetId(vets.getFirst().getId());
        }

        List<Owner> owners;
        Owner selectedOwner = null;
        if (session.isStaff()) {
            owners = ownerDao.findAll(PageQuery.of(1, 100));
            if (form.getOwnerId() == null && !owners.isEmpty()) {
                form.setOwnerId(owners.getFirst().getId());
            }
        } else {
            owners = Collections.emptyList();
        }
        if (form.getOwnerId() != null) {
            selectedOwner = ownerDao.findById(form.getOwnerId());
        }
        if (selectedOwner != null && form.getPetId() == null && !selectedOwner.getPets().isEmpty()) {
            form.setPetId(selectedOwner.getPets().getFirst().getId());
        }

        List<TimeSlot> availableSlots = (form.getVetId() != null && form.getAppointmentDate() != null)
                ? appointmentService.getAvailableSlots(form.getVetId(), form.getAppointmentDate())
                : Collections.emptyList();

        translet.setAttribute("form", form);
        translet.setAttribute("owners", owners);
        translet.setAttribute("selectedOwner", selectedOwner);
        translet.setAttribute("pets", selectedOwner != null ? selectedOwner.getPets() : Collections.emptyList());
        translet.setAttribute("vets", vets);
        translet.setAttribute("services", medicalServiceDao.findActiveAll());
        translet.setAttribute("availableSlots", availableSlots);
    }

}
