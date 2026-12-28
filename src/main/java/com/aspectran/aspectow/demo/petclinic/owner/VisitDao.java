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

import com.aspectran.aspectow.demo.petclinic.appointment.QAppointment;
import com.aspectran.aspectow.demo.petclinic.catalog.QMedicalService;
import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.aspectow.demo.petclinic.vet.QVet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.querydsl.EntityQuery;
import org.jspecify.annotations.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Repository class for {@link Visit} and {@link VisitItem} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class VisitDao {

    private final EntityQuery entityQuery;

    @Autowired
    public VisitDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public Visit findById(int id) {
        QVisit visit = QVisit.visit;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        QVet vet = QVet.vet;
        QAppointment appointment = QAppointment.appointment;
        QVisitItem item = QVisitItem.visitItem;
        QMedicalService service = QMedicalService.medicalService;
        return entityQuery
                .selectDistinct(visit)
                .from(visit)
                .leftJoin(visit.pet, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .leftJoin(visit.vet, vet).fetchJoin()
                .leftJoin(visit.appointment, appointment).fetchJoin()
                .leftJoin(visit.items, item).fetchJoin()
                .leftJoin(item.service, service).fetchJoin()
                .where(visit.id.eq(id))
                .fetchOne();
    }

    public Owner findOwnerByPetId(int petId) {
        QOwner owner = QOwner.owner;
        return entityQuery
                .selectFrom(owner)
                .where(owner.pets.any().id.eq(petId))
                .fetchOne();
    }

    public List<Visit> findByPetId(int petId) {
        QVisit visit = QVisit.visit;
        QVet vet = QVet.vet;
        QAppointment appointment = QAppointment.appointment;
        QVisitItem item = QVisitItem.visitItem;
        return entityQuery
                .selectDistinct(visit)
                .from(visit)
                .leftJoin(visit.vet, vet).fetchJoin()
                .leftJoin(visit.appointment, appointment).fetchJoin()
                .leftJoin(visit.items, item).fetchJoin()
                .where(visit.pet.id.eq(petId))
                .orderBy(visit.date.desc(), visit.id.desc())
                .fetch();
    }

    public Visit findByAppointmentId(int appointmentId) {
        QVisit visit = QVisit.visit;
        return entityQuery
                .selectFrom(visit)
                .where(visit.appointment.id.eq(appointmentId))
                .fetchOne();
    }

    public List<Integer> findIdsByPetIds(Collection<Integer> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return Collections.emptyList();
        }
        QVisit visit = QVisit.visit;
        return entityQuery
                .select(visit.id)
                .from(visit)
                .where(visit.pet.id.in(petIds))
                .fetch();
    }

    public void save(@NonNull Visit visit) {
        if (visit.isNew()) {
            entityQuery.persist(visit);
        } else {
            entityQuery.merge(visit);
        }
    }

    public void deleteItemsByVisitIds(Collection<Integer> visitIds) {
        if (visitIds == null || visitIds.isEmpty()) {
            return;
        }
        QVisitItem item = QVisitItem.visitItem;
        entityQuery
                .delete(item)
                .where(item.visit.id.in(visitIds))
                .execute();
    }

    public void clearVetReference(int vetId) {
        QVisit visit = QVisit.visit;
        entityQuery
                .update(visit)
                .setNull(visit.vet)
                .where(visit.vet.id.eq(vetId))
                .execute();
    }

    public void clearAppointmentReferenceByVetId(int vetId) {
        QAppointment appt = QAppointment.appointment;
        List<Integer> apptIds = entityQuery
                .select(appt.id)
                .from(appt)
                .where(appt.vet.id.eq(vetId))
                .fetch();
        clearAppointmentReferences(apptIds);
    }

    public void clearAppointmentReferenceByPetId(int petId) {
        QAppointment appt = QAppointment.appointment;
        List<Integer> apptIds = entityQuery
                .select(appt.id)
                .from(appt)
                .where(appt.pet.id.eq(petId))
                .fetch();
        clearAppointmentReferences(apptIds);
    }

    public void clearAppointmentReferenceByOwnerId(int ownerId) {
        QAppointment appt = QAppointment.appointment;
        List<Integer> apptIds = entityQuery
                .select(appt.id)
                .from(appt)
                .where(appt.owner.id.eq(ownerId))
                .fetch();
        clearAppointmentReferences(apptIds);
    }

    private void clearAppointmentReferences(Collection<Integer> appointmentIds) {
        if (appointmentIds == null || appointmentIds.isEmpty()) {
            return;
        }
        QVisit visit = QVisit.visit;
        entityQuery
                .update(visit)
                .setNull(visit.appointment)
                .where(visit.appointment.id.in(appointmentIds))
                .execute();
    }

}
