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

import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceCategory;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.common.validation.DefaultValidator;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.Redirect;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Objects;

/**
 * Controller for recording and deleting pet vaccination records.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component("/owners/${ownerId}/pets/${petId}/vaccinations")
public class VaccinationActivity {

    private final OwnerDao ownerDao;

    private final VaccinationDao vaccinationDao;

    private final MedicalServiceDao medicalServiceDao;

    private final VetDao vetDao;

    private final ClinicSessionHolder clinicSessionHolder;

    private final DefaultValidator validator;

    @Autowired
    public VaccinationActivity(OwnerDao ownerDao,
                                 VaccinationDao vaccinationDao,
                                 MedicalServiceDao medicalServiceDao,
                                 VetDao vetDao,
                                 ClinicSessionHolder clinicSessionHolder,
                                 DefaultValidator validator) {
        this.ownerDao = ownerDao;
        this.vaccinationDao = vaccinationDao;
        this.medicalServiceDao = medicalServiceDao;
        this.vetDao = vetDao;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
    }

    @RequestToGet("/new")
    @Dispatch("pets/createVaccinationForm")
    public void initCreationForm(@NonNull Translet translet, @NonNull Integer ownerId, @NonNull Integer petId) {
        clinicSessionHolder.requireStaff();
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);
        Vaccination vaccination = new Vaccination();
        if (clinicSessionHolder.get(false) != null && clinicSessionHolder.get(false).getVetId() != null) {
            vaccination.setVetId(clinicSessionHolder.get(false).getVetId());
        }

        populateFormModel(translet, owner, pet, vaccination);
    }

    @RequestToPost("/new")
    @Redirect("/owners/${ownerId}/pets/${petId}")
    public void processCreationForm(@NonNull Translet translet,
                                    @NonNull Integer ownerId,
                                    @NonNull Integer petId,
                                    @NonNull Vaccination vaccination) {
        clinicSessionHolder.requireStaff();
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);
        vaccination.setPet(pet);

        if (vaccination.getServiceId() != null) {
            MedicalService service = medicalServiceDao.findById(vaccination.getServiceId());
            if (service != null) {
                vaccination.setService(service);
                if (!StringUtils.hasText(vaccination.getVaccineName())) {
                    vaccination.setVaccineName(service.getName());
                }
                if (vaccination.getNextDueDate() == null &&
                        vaccination.getAdministeredDate() != null &&
                        service.getVaccineValidityDays() != null) {
                    vaccination.setNextDueDate(
                            vaccination.getAdministeredDate().plusDays(service.getVaccineValidityDays()));
                }
            }
        }

        if (vaccination.getVetId() != null) {
            Vet vet = vetDao.findById(vaccination.getVetId());
            vaccination.setVet(vet);
        }

        ValidationResult result = validator.validate(vaccination);
        if (vaccination.getNextDueDate() != null &&
                vaccination.getAdministeredDate() != null &&
                vaccination.getNextDueDate().isBefore(vaccination.getAdministeredDate())) {
            result.putError("nextDueDate",
                    translet.getMessage("vaccination.nextDueBeforeAdministered",
                            "Next due date must not be before administered date"));
        }

        if (result.hasErrors()) {
            translet.setAttribute("errors", result.getErrors());
            populateFormModel(translet, owner, pet, vaccination);
            translet.dispatch("pets/createVaccinationForm");
            return;
        }

        vaccinationDao.save(vaccination);
        translet.getOutputFlashMap().put("message",
                translet.getMessage("vaccination.saved", "Vaccination record saved."));
    }

    @RequestToPost("/${vaccinationId}/delete")
    @Redirect("/owners/${ownerId}/pets/${petId}")
    public void deleteVaccination(@NonNull Translet translet,
                                  @NonNull Integer ownerId,
                                  @NonNull Integer petId,
                                  @NonNull Integer vaccinationId) {
        clinicSessionHolder.requireStaff();
        Vaccination vaccination = vaccinationDao.findById(vaccinationId);
        if (vaccination != null && vaccination.getPet() != null && Objects.equals(vaccination.getPet().getId(), petId)) {
            vaccinationDao.delete(vaccination);
            translet.getOutputFlashMap().put("message",
                    translet.getMessage("vaccination.deleted", "Vaccination record deleted."));
        }
    }

    private void populateFormModel(@NonNull Translet translet, Owner owner, Pet pet, Vaccination vaccination) {
        List<MedicalService> vaccineServices = medicalServiceDao.findAll(
                PageQuery.of(1, 50), MedicalServiceCategory.VACCINATION, null, null, true);
        List<Vet> vets = vetDao.findAll(PageQuery.of(1, 50));

        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("vaccination", vaccination);
        translet.setAttribute("vaccineServices", vaccineServices);
        translet.setAttribute("vets", vets);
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
