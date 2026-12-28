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
import com.aspectran.aspectow.demo.petclinic.account.ClinicUserDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.billing.PaymentDao;
import com.aspectran.aspectow.demo.petclinic.common.validation.DefaultValidator;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.Request;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import com.aspectran.web.support.http.HttpStatusSetter;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 */
@Component
public class OwnerController {

    private final OwnerDao ownerDao;

    private final VaccinationDao vaccinationDao;

    private final AppointmentDao appointmentDao;

    private final VisitDao visitDao;

    private final InvoiceDao invoiceDao;

    private final PaymentDao paymentDao;

    private final ClinicUserDao clinicUserDao;

    private final ClinicSessionHolder clinicSessionHolder;

    private final DefaultValidator validator;

	@Autowired
    public OwnerController(OwnerDao ownerDao,
                           VaccinationDao vaccinationDao,
                           AppointmentDao appointmentDao,
                           VisitDao visitDao,
                           InvoiceDao invoiceDao,
                           PaymentDao paymentDao,
                           ClinicUserDao clinicUserDao,
                           ClinicSessionHolder clinicSessionHolder,
                           DefaultValidator validator) {
        this.ownerDao = ownerDao;
        this.vaccinationDao = vaccinationDao;
        this.appointmentDao = appointmentDao;
        this.visitDao = visitDao;
        this.invoiceDao = invoiceDao;
        this.paymentDao = paymentDao;
        this.clinicUserDao = clinicUserDao;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
	}

	@Request("/owners/find")
    @Dispatch("owners/findOwners")
	public void initFindForm(@NonNull Translet translet, Integer ownerId) {
        Owner owner = (ownerId == null ? new Owner() : ownerDao.findById(ownerId));
        translet.setAttribute("owner", owner);
	}

	@Request("/owners")
    @Dispatch("owners/ownersList")
	public void processFindForm(@NonNull Translet translet, String lastName) {
		// find owners by last name
        PageQuery pageQuery = PageQuery.of(translet, 5);
        List<Owner> listOwners = ownerDao.findByLastName(StringUtils.nullToEmpty(lastName), pageQuery);
        if (listOwners.isEmpty() && pageQuery.getNumber() > 1) {
            int lastPage = pageQuery.getTotalPages() > 0 ? pageQuery.getTotalPages() : pageQuery.getNumber() - 1;
            pageQuery = PageQuery.of(lastPage, pageQuery.getSize());
            listOwners = ownerDao.findByLastName(StringUtils.nullToEmpty(lastName), pageQuery);
        }
		if (listOwners.isEmpty()) {
			// no owners found
            Owner owner = new Owner();
            owner.setLastName(lastName);
            ValidationResult result = new ValidationResult();
            result.putError("lastName", translet.getMessage("notFound", "Not found"));
            translet.setAttribute("errors", result.getErrors());
            translet.setAttribute("owner", owner);
            translet.dispatch("owners/findOwners");
			return;
		}

		if (lastName != null && listOwners.size() == 1) {
			// 1 owner found
			Owner owner = listOwners.getFirst();
            translet.redirect("/owners/" + owner.getId());
			return;
		}

        // multiple owners found
        translet.setAttribute("listOwners", listOwners);
        translet.setAttribute("pageInfo", pageQuery);
	}

    @RequestToGet("/owners/new")
    @Dispatch("owners/createOrUpdateOwnerForm")
    public void initCreationForm(@NonNull Translet translet) {
        clinicSessionHolder.requireStaff();
        Owner owner = new Owner();
        translet.setAttribute("owner", owner);
    }

    @RequestToPost("/owners/new")
    public void processCreationForm(@NonNull Translet translet, Owner owner, Integer page) {
        clinicSessionHolder.requireStaff();
        ValidationResult result = validator.validate(owner);
        if (result.hasErrors()) {
            translet.setAttribute("errors", result.getErrors());
            translet.setAttribute("owner", owner);
            translet.getOutputFlashMap().put("error", "There was an error in creating the owner.");
            translet.dispatch("owners/createOrUpdateOwnerForm");
            return;
        }

        ownerDao.save(owner);
        assert owner.getId() != null;

        translet.getOutputFlashMap().put("message", "New Owner Created");
        translet.redirect("/owners/" + owner.getId(),
                (page != null ? Map.of("page", Integer.toString(page)) : null));
    }

    @Request("/owners/${ownerId}/edit")
    @Dispatch("owners/createOrUpdateOwnerForm")
	public void initUpdateOwnerForm(@NonNull Translet translet, @NonNull Integer ownerId) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        showOwner(translet, ownerId);
	}

    @RequestToPost("/owners/${ownerId}/edit")
	public void processUpdateOwnerForm(@NonNull Translet translet, Owner owner, @NonNull Integer ownerId, Integer page) {
        clinicSessionHolder.assertOwnerAccess(ownerId);
        ValidationResult result = validator.validate(owner);
        if (result.hasErrors()) {
            translet.setAttribute("errors", result.getErrors());
            translet.setAttribute("owner", owner);
            translet.getOutputFlashMap().put("error", "There was an error in updating the owner.");
            translet.dispatch("owners/createOrUpdateOwnerForm");
            return;
        }

        Owner existingOwner = findOwner(ownerId);
        existingOwner.updateOwner(owner);
        ownerDao.save(existingOwner);

        translet.getOutputFlashMap().put("message", "Owner information Updated");
        translet.redirect("/owners/" + ownerId,
                (page != null ? Map.of("page", Integer.toString(page)) : null));
	}

    @RequestToPost("/owners/${ownerId}/delete")
    public void deleteOwner(@NonNull Translet translet, @NonNull Integer ownerId, Integer page) {
        clinicSessionHolder.requireAdmin();
        Owner owner = ownerDao.findById(ownerId);
        if (owner != null) {
            clinicUserDao.unlinkOwner(ownerId);
            List<Integer> petIds = owner.getPets().stream().map(Pet::getId).toList();
            List<Integer> visitIds = visitDao.findIdsByPetIds(petIds);
            List<Integer> invoiceIds = invoiceDao.findIdsByOwnerId(ownerId);
            paymentDao.deleteByInvoiceIds(invoiceIds);
            invoiceDao.deleteByIds(invoiceIds);
            visitDao.deleteItemsByVisitIds(visitIds);
            visitDao.clearAppointmentReferenceByOwnerId(ownerId);
            appointmentDao.deleteByOwnerId(ownerId);
            vaccinationDao.deleteByPetIds(petIds);
            ownerDao.delete(owner);
            translet.getOutputFlashMap().put("message", "Owner Deleted");
        }
        translet.redirect("/owners",
                (page != null ? Map.of("page", Integer.toString(page)) : null));
    }

	/**
	 * Custom handler for displaying an owner.
	 * @param ownerId the ID of the owner to display
	 */
	@Request("/owners/${ownerId}")
    @Dispatch("owners/ownerDetails")
	public void showOwner(@NonNull Translet translet, @NonNull Integer ownerId) {
        Owner owner = ownerDao.findById(ownerId);
        if (owner == null) {
            translet.setAttribute("error", "The owner with id " + ownerId + " doesn't exist.");
            HttpStatusSetter.notFound(translet);
            return;
        }
        translet.setAttribute("owner", owner);
	}

    @NonNull
    private Owner findOwner(int ownerId) {
        Owner owner = ownerDao.findById(ownerId);
        if (owner == null) {
            throw new IllegalArgumentException("Owner ID not found: " + ownerId);
        }
        return owner;
    }

}
