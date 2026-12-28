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
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.billing.PaymentDao;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.Redirect;
import com.aspectran.core.component.bean.annotation.Request;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 */
@Component("/owners/${ownerId}")
public class PetController {

    private final OwnerDao ownerDao;

    private final VaccinationDao vaccinationDao;

    private final AppointmentDao appointmentDao;

    private final VisitDao visitDao;

    private final InvoiceDao invoiceDao;

    private final PaymentDao paymentDao;

    private final ClinicSessionHolder clinicSessionHolder;

    private final PetValidator validator;

	@Autowired
    public PetController(OwnerDao ownerDao,
                         VaccinationDao vaccinationDao,
                         AppointmentDao appointmentDao,
                         VisitDao visitDao,
                         InvoiceDao invoiceDao,
                         PaymentDao paymentDao,
                         ClinicSessionHolder clinicSessionHolder,
                         PetValidator validator) {
        this.ownerDao = ownerDao;
        this.vaccinationDao = vaccinationDao;
        this.appointmentDao = appointmentDao;
        this.visitDao = visitDao;
        this.invoiceDao = invoiceDao;
        this.paymentDao = paymentDao;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
	}

    @Request("/pets/${petId}")
    @Dispatch("pets/petDetails")
    public void showPet(@NonNull Translet translet, @NonNull Integer ownerId, @NonNull Integer petId) {
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);
        List<Vaccination> vaccinations = vaccinationDao.findByPetId(petId);
        List<Visit> detailedVisits = visitDao.findByPetId(petId);
        List<Integer> visitIds = detailedVisits.stream().map(Visit::getId).toList();
        Map<Integer, Invoice> visitInvoices = visitIds.isEmpty()
                ? Collections.emptyMap()
                : invoiceDao.findMapByVisitIds(visitIds);

        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("vaccinations", vaccinations);
        translet.setAttribute("detailedVisits", detailedVisits);
        translet.setAttribute("visitInvoices", visitInvoices);
        translet.setAttribute("appointments", appointmentDao.findByPetId(petId));
    }

	@RequestToGet("/pets/new")
    @Dispatch("pets/createOrUpdatePetForm")
	public void initCreationForm(@NonNull Translet translet, @NonNull Integer ownerId) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        Owner owner = findOwner(ownerId);
		Pet pet = new Pet();
		owner.addPet(pet);

        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("types", populatePetTypes());
        translet.setAttribute("genders", PetGender.values());
    }

	@RequestToPost("/pets/new")
    @Redirect("/owners/${ownerId}")
	public void processCreationForm(@NonNull Translet translet, @NonNull Integer ownerId, @NonNull Pet pet) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        Owner owner = findOwner(ownerId);
        PetType petType = findPetTypeById(pet.getTypeId());
        if (petType != null) {
            pet.setType(petType);
        }

        ValidationResult result = validator.validate(translet, pet);
		if (StringUtils.hasText(pet.getName()) && pet.isNew() && owner.getPet(pet.getName(), true) != null) {
            result.putError("name", translet.getMessage("duplicate", "already exists"));
		}

		LocalDate currentDate = LocalDate.now();
		if (pet.getBirthDate() != null && pet.getBirthDate().isAfter(currentDate)) {
            result.putError("birthDate", translet.getMessage("typeMismatch.birthDate"));
		}

        if (result.hasErrors()) {
            translet.setAttribute("owner", owner);
            translet.setAttribute("pet", pet);
            translet.setAttribute("types", populatePetTypes());
            translet.setAttribute("genders", PetGender.values());
            translet.setAttribute("errors", result.getErrors());
            translet.dispatch("pets/createOrUpdatePetForm");
            return;
        }

        owner.addPet(pet);
        ownerDao.save(owner);
        assert pet.getId() != null;

        translet.getOutputFlashMap().put("message", "New Pet has been Added");
	}

	@RequestToGet("/pets/${petId}/edit")
    @Dispatch("pets/createOrUpdatePetForm")
	public void initUpdateForm(@NonNull Translet translet, @NonNull Integer ownerId, @NonNull Integer petId) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);

        translet.setAttribute("owner", owner);
        translet.setAttribute("pet", pet);
        translet.setAttribute("types", populatePetTypes());
        translet.setAttribute("genders", PetGender.values());
    }

	@RequestToPost("/pets/${petId}/edit")
    @Redirect("/owners/${ownerId}/pets/${petId}")
	public void processUpdateForm(@NonNull Translet translet, @NonNull Integer ownerId, @NonNull Integer petId, Pet pet) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        Owner owner = findOwner(ownerId);
        ValidationResult result = validator.validate(translet, pet);

        String petName = pet.getName();
		// checking if the pet name already exist for the owner
		if (StringUtils.hasText(petName)) {
			Pet existingPet = owner.getPet(petName, false);
			if (existingPet != null && !Objects.equals(existingPet.getId(), pet.getId())) {
                result.putError("name", translet.getMessage("duplicate", "already exists"));
			}
		}

		LocalDate currentDate = LocalDate.now();
		if (pet.getBirthDate() != null && pet.getBirthDate().isAfter(currentDate)) {
            result.putError("birthDate", translet.getMessage("typeMismatch.birthDate"));
		}

        PetType petType = findPetTypeById(pet.getTypeId());
        if (petType == null) {
            result.putError("typeId", translet.getMessage("required"));
        } else {
            pet.setType(petType);
        }

        if (result.hasErrors()) {
            translet.setAttribute("owner", owner);
            translet.setAttribute("pet", pet);
            translet.setAttribute("types", populatePetTypes());
            translet.setAttribute("genders", PetGender.values());
            translet.setAttribute("errors", result.getErrors());
            translet.dispatch("pets/createOrUpdatePetForm");
            return;
		}

        Pet existingPet = owner.getPet(petId);
        existingPet.updatePet(pet);
        owner.addPet(existingPet);
		ownerDao.save(owner);

        translet.getOutputFlashMap().put("message", "Pet details has been edited");
	}

    @RequestToPost("/pets/${petId}/delete")
    @Redirect("/owners/${ownerId}")
    public void deletePet(@NonNull Translet translet, @NonNull Integer ownerId, @NonNull Integer petId) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        Owner owner = findOwner(ownerId, petId);
        Pet pet = owner.getPet(petId);
        if (pet != null) {
            List<Integer> visitIds = visitDao.findIdsByPetIds(List.of(petId));
            List<Integer> invoiceIds = invoiceDao.findIdsByVisitIds(visitIds);
            paymentDao.deleteByInvoiceIds(invoiceIds);
            invoiceDao.deleteByIds(invoiceIds);
            visitDao.deleteItemsByVisitIds(visitIds);
            visitDao.clearAppointmentReferenceByPetId(petId);
            appointmentDao.deleteByPetId(petId);
            vaccinationDao.deleteByPetId(petId);
            owner.getPets().remove(pet);
            ownerDao.save(owner);
            translet.getOutputFlashMap().put("message", "Pet has been removed");
        }
    }

    private Collection<PetType> populatePetTypes() {
        return ownerDao.findPetTypes();
    }

    @NonNull
    private Owner findOwner(int ownerId) {
        Owner owner = ownerDao.findById(ownerId);
        if (owner == null) {
            throw new IllegalArgumentException("Owner ID not found: " + ownerId);
        }
        return owner;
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

    private PetType findPetTypeById(Integer petTypeId) {
        if (petTypeId == null) {
            return null;
        }
        Collection<PetType> petTypes = populatePetTypes();
        for (PetType type : petTypes) {
            if (type.getId().equals(petTypeId)) {
                return type;
            }
        }
        return null;
    }

}
