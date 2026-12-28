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

import com.aspectran.aspectow.demo.petclinic.catalog.QMedicalService;
import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.aspectow.demo.petclinic.vet.QVet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.querydsl.EntityQuery;
import org.jspecify.annotations.NonNull;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Repository class for {@link Vaccination} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class VaccinationDao {

    private final EntityQuery entityQuery;

    @Autowired
    public VaccinationDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public Vaccination findById(int id) {
        QVaccination vaccination = QVaccination.vaccination;
        QPet pet = QPet.pet;
        QVet vet = QVet.vet;
        QMedicalService service = QMedicalService.medicalService;
        return entityQuery
                .selectFrom(vaccination)
                .join(vaccination.pet, pet).fetchJoin()
                .leftJoin(vaccination.vet, vet).fetchJoin()
                .leftJoin(vaccination.service, service).fetchJoin()
                .where(vaccination.id.eq(id))
                .fetchOne();
    }

    public List<Vaccination> findByPetId(int petId) {
        QVaccination vaccination = QVaccination.vaccination;
        QVet vet = QVet.vet;
        QMedicalService service = QMedicalService.medicalService;
        return entityQuery
                .selectFrom(vaccination)
                .leftJoin(vaccination.vet, vet).fetchJoin()
                .leftJoin(vaccination.service, service).fetchJoin()
                .where(vaccination.pet.id.eq(petId))
                .orderBy(vaccination.administeredDate.desc(), vaccination.id.desc())
                .fetch();
    }

    public List<Vaccination> findUpcomingByPetIds(Collection<Integer> petIds, @NonNull LocalDate dueBefore) {
        if (petIds == null || petIds.isEmpty()) {
            return Collections.emptyList();
        }
        QVaccination vaccination = QVaccination.vaccination;
        QPet pet = QPet.pet;
        QVet vet = QVet.vet;
        return entityQuery
                .selectFrom(vaccination)
                .join(vaccination.pet, pet).fetchJoin()
                .leftJoin(vaccination.vet, vet).fetchJoin()
                .where(pet.id.in(petIds)
                        .and(vaccination.nextDueDate.isNotNull())
                        .and(vaccination.nextDueDate.loe(dueBefore)))
                .orderBy(vaccination.nextDueDate.asc())
                .fetch();
    }

    public void save(@NonNull Vaccination vaccination) {
        if (vaccination.isNew()) {
            entityQuery.persist(vaccination);
        } else {
            entityQuery.merge(vaccination);
        }
    }

    public void delete(@NonNull Vaccination vaccination) {
        entityQuery.remove(entityQuery.contains(vaccination) ? vaccination : entityQuery.merge(vaccination));
    }

    public void deleteByPetId(int petId) {
        QVaccination vaccination = QVaccination.vaccination;
        entityQuery
                .delete(vaccination)
                .where(vaccination.pet.id.eq(petId))
                .execute();
    }

    public void deleteByPetIds(Collection<Integer> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return;
        }
        QVaccination vaccination = QVaccination.vaccination;
        entityQuery
                .delete(vaccination)
                .where(vaccination.pet.id.in(petIds))
                .execute();
    }

    public void clearVetReference(int vetId) {
        QVaccination vaccination = QVaccination.vaccination;
        entityQuery
                .update(vaccination)
                .setNull(vaccination.vet)
                .where(vaccination.vet.id.eq(vetId))
                .execute();
    }

}
