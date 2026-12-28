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
package com.aspectran.aspectow.demo.petclinic.vet;

import com.aspectran.aspectow.demo.petclinic.account.ClinicUserDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.owner.VaccinationDao;
import com.aspectran.aspectow.demo.petclinic.owner.VisitDao;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.tx.Transactional;

/**
 * Service handling transactional lifecycle operations for {@link Vet},
 * including unlinking references and deleting schedules/appointments on removal.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class VetService {

    private final VetDao vetDao;
    private final VetScheduleDao vetScheduleDao;
    private final AppointmentDao appointmentDao;
    private final ClinicUserDao clinicUserDao;
    private final VaccinationDao vaccinationDao;
    private final VisitDao visitDao;

    @Autowired
    public VetService(VetDao vetDao,
                      VetScheduleDao vetScheduleDao,
                      AppointmentDao appointmentDao,
                      ClinicUserDao clinicUserDao,
                      VaccinationDao vaccinationDao,
                      VisitDao visitDao) {
        this.vetDao = vetDao;
        this.vetScheduleDao = vetScheduleDao;
        this.appointmentDao = appointmentDao;
        this.clinicUserDao = clinicUserDao;
        this.vaccinationDao = vaccinationDao;
        this.visitDao = visitDao;
    }

    /**
     * Deletes a veterinarian after unlinking clinical/user references and removing schedules and appointments.
     * @param vetId the veterinarian ID
     */
    @Transactional
    public void deleteVet(int vetId) {
        Vet existingVet = vetDao.findById(vetId);
        if (existingVet == null) {
            throw new IllegalArgumentException("Vet ID not found: " + vetId);
        }
        clinicUserDao.unlinkVet(vetId);
        vaccinationDao.clearVetReference(vetId);
        visitDao.clearVetReference(vetId);
        visitDao.clearAppointmentReferenceByVetId(vetId);
        appointmentDao.deleteByVetId(vetId);
        vetScheduleDao.deleteByVetId(vetId);
        vetDao.delete(existingVet);
    }

}
