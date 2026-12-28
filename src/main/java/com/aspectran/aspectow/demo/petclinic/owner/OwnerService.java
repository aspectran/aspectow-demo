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

import com.aspectran.aspectow.demo.petclinic.account.ClinicUserDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.billing.PaymentDao;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.tx.Transactional;

import java.util.List;

/**
 * Service handling transactional lifecycle operations for {@link Owner} and {@link Pet},
 * including cascading deletion of dependent clinical, billing, and scheduling records.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class OwnerService {

    private final OwnerDao ownerDao;
    private final VaccinationDao vaccinationDao;
    private final AppointmentDao appointmentDao;
    private final VisitDao visitDao;
    private final InvoiceDao invoiceDao;
    private final PaymentDao paymentDao;
    private final ClinicUserDao clinicUserDao;

    @Autowired
    public OwnerService(OwnerDao ownerDao,
                        VaccinationDao vaccinationDao,
                        AppointmentDao appointmentDao,
                        VisitDao visitDao,
                        InvoiceDao invoiceDao,
                        PaymentDao paymentDao,
                        ClinicUserDao clinicUserDao) {
        this.ownerDao = ownerDao;
        this.vaccinationDao = vaccinationDao;
        this.appointmentDao = appointmentDao;
        this.visitDao = visitDao;
        this.invoiceDao = invoiceDao;
        this.paymentDao = paymentDao;
        this.clinicUserDao = clinicUserDao;
    }

    /**
     * Deletes an owner and all dependent clinical, billing, appointment, and user-link records.
     * @param ownerId the owner ID
     * @return {@code true} if the owner existed and was deleted, {@code false} otherwise
     */
    @Transactional
    public boolean deleteOwner(int ownerId) {
        Owner owner = ownerDao.findById(ownerId);
        if (owner == null) {
            return false;
        }
        clinicUserDao.unlinkOwner(ownerId);
        List<Integer> petIds = owner.getPets().stream().map(Pet::getId).toList();
        List<Integer> visitIds = visitDao.findIdsByPetIds(petIds);
        List<Integer> invoiceIds = invoiceDao.findIdsByOwnerId(ownerId);
        deleteInvoicesAndVisitItems(invoiceIds, visitIds);
        visitDao.clearAppointmentReferenceByOwnerId(ownerId);
        appointmentDao.deleteByOwnerId(ownerId);
        vaccinationDao.deleteByPetIds(petIds);
        ownerDao.delete(owner);
        return true;
    }

    /**
     * Deletes a pet owned by the specified owner along with its dependent records.
     * @param ownerId the owner ID
     * @param petId the pet ID
     */
    @Transactional
    public void deletePet(int ownerId, int petId) {
        Owner owner = ownerDao.findById(ownerId, petId);
        if (owner == null) {
            throw new IllegalArgumentException("Owner ID not found: " + ownerId);
        }
        Pet pet = owner.getPet(petId);
        if (pet == null) {
            throw new IllegalArgumentException("Pet ID not found: " + petId);
        }
        List<Integer> visitIds = visitDao.findIdsByPetIds(List.of(petId));
        List<Integer> invoiceIds = invoiceDao.findIdsByVisitIds(visitIds);
        deleteInvoicesAndVisitItems(invoiceIds, visitIds);
        visitDao.clearAppointmentReferenceByPetId(petId);
        appointmentDao.deleteByPetId(petId);
        vaccinationDao.deleteByPetId(petId);
        owner.getPets().remove(pet);
        ownerDao.save(owner);
    }

    private void deleteInvoicesAndVisitItems(List<Integer> invoiceIds, List<Integer> visitIds) {
        paymentDao.deleteByInvoiceIds(invoiceIds);
        invoiceDao.deleteByIds(invoiceIds);
        visitDao.deleteItemsByVisitIds(visitIds);
    }

}
