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
package com.aspectran.aspectow.demo.petclinic.system;

import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceCategory;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.PetType;
import com.aspectran.aspectow.demo.petclinic.vet.Specialty;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetSchedule;
import com.aspectran.aspectow.demo.petclinic.vet.VetScheduleDao;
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
import java.math.RoundingMode;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Administrative controller for managing master reference codes (pet types, specialties,
 * medical service fee catalog) and veterinarian weekly working schedules.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component("/admin/codes")
public class AdminCodeController {

    private final OwnerDao ownerDao;
    private final VetDao vetDao;
    private final MedicalServiceDao medicalServiceDao;
    private final VetScheduleDao vetScheduleDao;
    private final ClinicSessionHolder clinicSessionHolder;

    @Autowired
    public AdminCodeController(OwnerDao ownerDao,
                               VetDao vetDao,
                               MedicalServiceDao medicalServiceDao,
                               VetScheduleDao vetScheduleDao,
                               ClinicSessionHolder clinicSessionHolder) {
        this.ownerDao = ownerDao;
        this.vetDao = vetDao;
        this.medicalServiceDao = medicalServiceDao;
        this.vetScheduleDao = vetScheduleDao;
        this.clinicSessionHolder = clinicSessionHolder;
    }

    @RequestToGet("")
    @Dispatch("admin/codes")
    public void showCodes(@NonNull Translet translet, String tab) {
        clinicSessionHolder.requireAdmin();

        String activeTab = normalizeTab(tab);
        translet.setAttribute("activeTab", activeTab);
        translet.setAttribute("petTypes", ownerDao.findPetTypes());
        translet.setAttribute("specialties", vetDao.findSpecialties());
        translet.setAttribute("services", medicalServiceDao.findAllIncludingInactive());
        translet.setAttribute("categories", MedicalServiceCategory.values());
        translet.setAttribute("vets", vetDao.findAll(PageQuery.of(1, 50)));
        translet.setAttribute("schedules", vetScheduleDao.findAllWithVet());
    }

    @RequestToPost("/pet-types")
    public void savePetType(@NonNull Translet translet, Integer id, String name) {
        clinicSessionHolder.requireAdmin();

        String trimmed = StringUtils.hasText(name) ? name.trim() : null;
        if (trimmed == null || trimmed.length() > 80) {
            translet.getOutputFlashMap().put("error", "Pet type name is required (max 80 characters).");
            translet.redirect("/admin/codes", Map.of("tab", "types"));
            return;
        }

        List<PetType> existing = ownerDao.findPetTypes();
        boolean duplicate = existing.stream()
                .anyMatch(t -> t.getName().equalsIgnoreCase(trimmed) && !Objects.equals(t.getId(), id));
        if (duplicate) {
            translet.getOutputFlashMap().put("error", "Pet type '" + trimmed + "' already exists.");
            translet.redirect("/admin/codes", Map.of("tab", "types"));
            return;
        }

        PetType petType = (id != null ? ownerDao.findPetTypeById(id) : null);
        if (petType == null) {
            petType = new PetType();
        }
        petType.setName(trimmed);
        ownerDao.savePetType(petType);

        translet.getOutputFlashMap().put("message", "Pet type '" + trimmed + "' saved.");
        translet.redirect("/admin/codes", Map.of("tab", "types"));
    }

    @RequestToPost("/pet-types/${id}/delete")
    public void deletePetType(@NonNull Translet translet, @NonNull Integer id) {
        clinicSessionHolder.requireAdmin();

        if (ownerDao.countPetsByTypeId(id) > 0) {
            translet.getOutputFlashMap().put("error", "Cannot delete pet type that is referenced by existing pets.");
            translet.redirect("/admin/codes", Map.of("tab", "types"));
            return;
        }

        PetType petType = ownerDao.findPetTypeById(id);
        if (petType != null) {
            ownerDao.deletePetType(petType);
            translet.getOutputFlashMap().put("message", "Pet type '" + petType.getName() + "' deleted.");
        }
        translet.redirect("/admin/codes", Map.of("tab", "types"));
    }

    @RequestToPost("/specialties")
    public void saveSpecialty(@NonNull Translet translet, Integer id, String name) {
        clinicSessionHolder.requireAdmin();

        String trimmed = StringUtils.hasText(name) ? name.trim() : null;
        if (trimmed == null || trimmed.length() > 80) {
            translet.getOutputFlashMap().put("error", "Specialty name is required (max 80 characters).");
            translet.redirect("/admin/codes", Map.of("tab", "specialties"));
            return;
        }

        List<Specialty> existing = vetDao.findSpecialties();
        boolean duplicate = existing.stream()
                .anyMatch(s -> s.getName().equalsIgnoreCase(trimmed) && !Objects.equals(s.getId(), id));
        if (duplicate) {
            translet.getOutputFlashMap().put("error", "Specialty '" + trimmed + "' already exists.");
            translet.redirect("/admin/codes", Map.of("tab", "specialties"));
            return;
        }

        Specialty specialty = (id != null ? vetDao.findSpecialtyById(id) : null);
        if (specialty == null) {
            specialty = new Specialty();
        }
        specialty.setName(trimmed);
        vetDao.saveSpecialty(specialty);

        translet.getOutputFlashMap().put("message", "Specialty '" + trimmed + "' saved.");
        translet.redirect("/admin/codes", Map.of("tab", "specialties"));
    }

    @RequestToPost("/specialties/${id}/delete")
    public void deleteSpecialty(@NonNull Translet translet, @NonNull Integer id) {
        clinicSessionHolder.requireAdmin();

        if (vetDao.countVetsBySpecialtyId(id) > 0 || medicalServiceDao.countBySpecialtyId(id) > 0) {
            translet.getOutputFlashMap().put(
                    "error", "Cannot delete specialty that is assigned to veterinarians or medical services.");
            translet.redirect("/admin/codes", Map.of("tab", "specialties"));
            return;
        }

        Specialty specialty = vetDao.findSpecialtyById(id);
        if (specialty != null) {
            vetDao.deleteSpecialty(specialty);
            translet.getOutputFlashMap().put("message", "Specialty '" + specialty.getName() + "' deleted.");
        }
        translet.redirect("/admin/codes", Map.of("tab", "specialties"));
    }

    @RequestToPost("/services")
    public void saveMedicalService(@NonNull Translet translet,
                                   Integer id,
                                   String code,
                                   String name,
                                   String category,
                                   Integer specialtyId,
                                   BigDecimal unitPrice,
                                   Integer durationMinutes,
                                   Integer vaccineValidityDays,
                                   String description,
                                   Boolean active) {
        clinicSessionHolder.requireAdmin();

        String normalizedCode = StringUtils.hasText(code) ? code.trim().toUpperCase() : null;
        String trimmedName = StringUtils.hasText(name) ? name.trim() : null;
        MedicalServiceCategory parsedCategory = MedicalServiceCategory.parse(category);
        if (normalizedCode == null || trimmedName == null || parsedCategory == null
                || unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            translet.getOutputFlashMap().put(
                    "error", "Code, name, category, and non-negative price are required for medical service.");
            translet.redirect("/admin/codes", Map.of("tab", "services"));
            return;
        }

        MedicalService existingByCode = medicalServiceDao.findByCode(normalizedCode);
        if (existingByCode != null && !Objects.equals(existingByCode.getId(), id)) {
            translet.getOutputFlashMap().put("error", "Service code '" + normalizedCode + "' is already in use.");
            translet.redirect("/admin/codes", Map.of("tab", "services"));
            return;
        }

        MedicalService service = (id != null ? medicalServiceDao.findById(id) : null);
        if (service == null) {
            service = new MedicalService();
        }
        service.setCode(normalizedCode);
        service.setName(trimmedName);
        service.setCategory(parsedCategory);
        service.setSpecialty(specialtyId != null ? vetDao.findSpecialtyById(specialtyId) : null);
        service.setUnitPrice(unitPrice.setScale(2, RoundingMode.HALF_UP));
        service.setDurationMinutes(durationMinutes != null && durationMinutes >= 5 ? durationMinutes : 30);
        service.setVaccineValidityDays(vaccineValidityDays != null && vaccineValidityDays > 0 ? vaccineValidityDays : null);
        service.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        service.setActive(active == null || active);

        medicalServiceDao.save(service);
        translet.getOutputFlashMap().put("message", "Medical service '" + service.getCode() + "' saved.");
        translet.redirect("/admin/codes", Map.of("tab", "services"));
    }

    @RequestToPost("/services/${id}/toggle")
    public void toggleMedicalService(@NonNull Translet translet, @NonNull Integer id) {
        clinicSessionHolder.requireAdmin();

        MedicalService service = medicalServiceDao.findById(id);
        if (service != null) {
            service.setActive(!service.isActive());
            medicalServiceDao.save(service);
            translet.getOutputFlashMap().put("message",
                    "Service '" + service.getCode() + "' is now " + (service.isActive() ? "Active." : "Inactive."));
        }
        translet.redirect("/admin/codes", Map.of("tab", "services"));
    }

    @RequestToPost("/schedules")
    public void saveVetSchedule(@NonNull Translet translet,
                                Integer vetId,
                                Integer dayOfWeek,
                                String startTime,
                                String endTime,
                                String breakStart,
                                String breakEnd,
                                Integer slotMinutes,
                                Boolean available) {
        clinicSessionHolder.requireAdmin();

        if (vetId == null || dayOfWeek == null || dayOfWeek < 1 || dayOfWeek > 7) {
            translet.getOutputFlashMap().put("error", "Valid veterinarian and day of week (1-7) are required.");
            translet.redirect("/admin/codes", Map.of("tab", "schedules"));
            return;
        }

        Vet vet = vetDao.findById(vetId);
        if (vet == null) {
            translet.getOutputFlashMap().put("error", "Veterinarian not found: " + vetId);
            translet.redirect("/admin/codes", Map.of("tab", "schedules"));
            return;
        }

        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(startTime != null ? startTime.trim() : "");
            end = LocalTime.parse(endTime != null ? endTime.trim() : "");
        } catch (DateTimeParseException e) {
            translet.getOutputFlashMap().put("error", "Start time and end time must follow HH:mm format.");
            translet.redirect("/admin/codes", Map.of("tab", "schedules"));
            return;
        }

        if (!start.isBefore(end)) {
            translet.getOutputFlashMap().put("error", "Start time must be earlier than end time.");
            translet.redirect("/admin/codes", Map.of("tab", "schedules"));
            return;
        }

        VetSchedule schedule = vetScheduleDao.findByVetIdAndDayOfWeek(vetId, dayOfWeek);
        if (schedule == null) {
            schedule = new VetSchedule();
            schedule.setVet(vet);
            schedule.setDayOfWeek(dayOfWeek);
        }
        schedule.setStartTime(start.toString());
        schedule.setEndTime(end.toString());
        schedule.setBreakStart(StringUtils.hasText(breakStart) ? breakStart.trim() : null);
        schedule.setBreakEnd(StringUtils.hasText(breakEnd) ? breakEnd.trim() : null);
        schedule.setSlotMinutes(slotMinutes != null && slotMinutes >= 10 ? slotMinutes : 30);
        schedule.setAvailable(available == null || available);

        vetScheduleDao.save(schedule);
        translet.getOutputFlashMap().put(
                "message", "Saved schedule for Dr. " + vet.getFirstName() + " " + vet.getLastName()
                        + " (" + schedule.getShortDayName() + ").");
        translet.redirect("/admin/codes", Map.of("tab", "schedules"));
    }

    @RequestToPost("/schedules/${id}/toggle")
    public void toggleVetSchedule(@NonNull Translet translet, @NonNull Integer id) {
        clinicSessionHolder.requireAdmin();

        VetSchedule schedule = vetScheduleDao.findById(id);
        if (schedule != null) {
            schedule.setAvailable(!schedule.isAvailable());
            vetScheduleDao.save(schedule);
            translet.getOutputFlashMap().put("message",
                    "Schedule availability updated to " + (schedule.isAvailable() ? "Available." : "Off."));
        }
        translet.redirect("/admin/codes", Map.of("tab", "schedules"));
    }

    private static String normalizeTab(String tab) {
        if ("types".equalsIgnoreCase(tab)) {
            return "types";
        }
        if ("specialties".equalsIgnoreCase(tab)) {
            return "specialties";
        }
        if ("schedules".equalsIgnoreCase(tab)) {
            return "schedules";
        }
        return "services";
    }

}
