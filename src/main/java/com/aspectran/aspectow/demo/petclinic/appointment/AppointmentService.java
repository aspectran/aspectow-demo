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

import com.aspectran.aspectow.demo.petclinic.account.ClinicAccessDeniedException;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetSchedule;
import com.aspectran.aspectow.demo.petclinic.vet.VetScheduleDao;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.tx.Transactional;
import com.aspectran.utils.ExceptionUtils;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Service handling veterinarian slot calculation, conflict-safe appointment booking,
 * and status lifecycle transitions.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class AppointmentService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_NO_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final AppointmentDao appointmentDao;
    private final VetScheduleDao vetScheduleDao;
    private final OwnerDao ownerDao;
    private final VetDao vetDao;
    private final MedicalServiceDao medicalServiceDao;

    @Autowired
    public AppointmentService(AppointmentDao appointmentDao,
                              VetScheduleDao vetScheduleDao,
                              OwnerDao ownerDao,
                              VetDao vetDao,
                              MedicalServiceDao medicalServiceDao) {
        this.appointmentDao = appointmentDao;
        this.vetScheduleDao = vetScheduleDao;
        this.ownerDao = ownerDao;
        this.vetDao = vetDao;
        this.medicalServiceDao = medicalServiceDao;
    }

    @Transactional(readOnly = true)
    public List<TimeSlot> getAvailableSlots(int vetId, LocalDate date) {
        if (date == null || date.isBefore(LocalDate.now())) {
            return Collections.emptyList();
        }
        int dayOfWeek = date.getDayOfWeek().getValue();
        VetSchedule schedule = vetScheduleDao.findByVetIdAndDayOfWeek(vetId, dayOfWeek);
        if (schedule == null || !schedule.isAvailable()) {
            return Collections.emptyList();
        }

        LocalTime start = LocalTime.parse(schedule.getStartTime(), TIME_FORMATTER);
        LocalTime end = LocalTime.parse(schedule.getEndTime(), TIME_FORMATTER);
        LocalTime breakStart = StringUtils.hasText(schedule.getBreakStart())
                ? LocalTime.parse(schedule.getBreakStart(), TIME_FORMATTER) : null;
        LocalTime breakEnd = StringUtils.hasText(schedule.getBreakEnd())
                ? LocalTime.parse(schedule.getBreakEnd(), TIME_FORMATTER) : null;
        int slotMinutes = Math.max(10, schedule.getSlotMinutes());

        Set<String> bookedTimes = appointmentDao.findBookedTimes(vetId, date);
        List<TimeSlot> slots = new ArrayList<>();
        LocalTime cursor = start;
        while (!cursor.plusMinutes(slotMinutes).isAfter(end)) {
            boolean inBreak = (breakStart != null && breakEnd != null
                    && !cursor.isBefore(breakStart) && cursor.isBefore(breakEnd));
            if (!inBreak) {
                String timeText = cursor.format(TIME_FORMATTER);
                slots.add(new TimeSlot(timeText, !bookedTimes.contains(timeText)));
            }
            cursor = cursor.plusMinutes(slotMinutes);
        }
        return slots;
    }

    @Transactional
    public Appointment bookAppointment(@NonNull AppointmentForm form, @NonNull ClinicSession actor) {
        if (!actor.canAccessOwner(form.getOwnerId())) {
            throw new ClinicAccessDeniedException("You do not have permission to book an appointment for this owner.");
        }
        if (form.getAppointmentDate() == null || form.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new SlotConflictException("Appointment date cannot be in the past.");
        }

        Owner owner = ownerDao.findById(form.getOwnerId(), form.getPetId());
        if (owner == null || owner.getPet(form.getPetId()) == null) {
            throw new IllegalArgumentException("Invalid owner or pet selected.");
        }
        Pet pet = owner.getPet(form.getPetId());

        Vet vet = vetDao.findById(form.getVetId());
        if (vet == null) {
            throw new IllegalArgumentException("Veterinarian not found: " + form.getVetId());
        }

        MedicalService service = null;
        if (form.getServiceId() != null) {
            service = medicalServiceDao.findById(form.getServiceId());
        }

        List<TimeSlot> slots = getAvailableSlots(vet.getId(), form.getAppointmentDate());
        boolean slotValidAndFree = slots.stream()
                .anyMatch(s -> s.getTime().equals(form.getAppointmentTime()) && s.isAvailable());
        if (!slotValidAndFree || appointmentDao.existsActiveSlot(
                vet.getId(), form.getAppointmentDate(), form.getAppointmentTime())) {
            throw new SlotConflictException(
                    "The selected time slot (" + form.getAppointmentDate() + " " + form.getAppointmentTime() +
                            ") is no longer available. Please choose another slot.");
        }

        Appointment appointment = new Appointment();
        appointment.setAppointmentNo(generateAppointmentNo(form.getAppointmentDate()));
        appointment.setOwner(owner);
        appointment.setPet(pet);
        appointment.setVet(vet);
        appointment.setService(service);
        appointment.setAppointmentDate(form.getAppointmentDate());
        appointment.setAppointmentTime(form.getAppointmentTime());
        appointment.setStatus(actor.isStaff() ? AppointmentStatus.CONFIRMED : AppointmentStatus.REQUESTED);
        appointment.setReason(form.getReason().trim());
        appointment.setUrgent(form.isUrgent());
        appointment.setCreatedAt(LocalDateTime.now());
        appointment.setUpdatedAt(LocalDateTime.now());
        appointment.syncActiveSlotKey();

        try {
            appointmentDao.save(appointment);
        } catch (RuntimeException e) {
            if (ExceptionUtils.hasCause(e, SQLIntegrityConstraintViolationException.class)) {
                throw new SlotConflictException(
                        "Another booking just reserved this time slot. Please choose another time.", e);
            }
            throw e;
        }
        return appointment;
    }

    @Transactional
    public Appointment transitionStatus(int appointmentId,
                                          @NonNull AppointmentStatus targetStatus,
                                          String notes,
                                          @NonNull ClinicSession actor) {
        Appointment appointment = appointmentDao.findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }

        if (targetStatus == AppointmentStatus.CANCELLED) {
            if (!actor.canAccessOwner(appointment.getOwner().getId())) {
                throw new ClinicAccessDeniedException("You do not have permission to cancel this appointment.");
            }
        } else if (!actor.isStaff()) {
            throw new ClinicAccessDeniedException("Only clinic staff can update appointment status to " + targetStatus);
        }

        if (!appointment.getStatus().canTransitionTo(targetStatus)) {
            throw new IllegalStateException(
                    "Cannot transition appointment from " + appointment.getStatus() + " to " + targetStatus);
        }

        appointment.setStatus(targetStatus);
        if (StringUtils.hasText(notes)) {
            appointment.setNotes(notes.trim());
        }
        appointment.setUpdatedAt(LocalDateTime.now());
        appointment.syncActiveSlotKey();
        appointmentDao.save(appointment);
        return appointment;
    }

    @NonNull
    private static String generateAppointmentNo(@NonNull LocalDate date) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "APT-" + date.format(DATE_NO_FORMATTER) + "-" + suffix;
    }

}
