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

import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.querydsl.EntityQuery;
import com.aspectran.jpa.querydsl.support.QuerydslPagingSupport;
import com.aspectran.jpa.repository.PageQuery;
import com.querydsl.jpa.JPQLQuery;
import org.jspecify.annotations.NonNull;

import java.util.Collections;
import java.util.List;

/**
 * Repository class for <code>Vet</code> domain objects All method names are compliant
 * with Spring Data naming conventions so this interface can easily be extended for Spring
 * Data. See:
 * https://docs.spring.io/spring-data/jpa/docs/current/reference/html/#repositories.query-methods.query-creation
 *
 * @author Ken Krebs
 * @author Juergen Hoeller
 * @author Sam Brannen
 * @author Michael Isvy
 */
@Component
public class VetDao {

    private final EntityQuery entityQuery;

    @Autowired
    public VetDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public Vet findById(int id) {
        QVet vet = QVet.vet;
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(vet)
                .leftJoin(vet.specialties, specialty).fetchJoin()
                .where(vet.id.eq(id))
                .fetchOne();
    }

    public List<Specialty> findSpecialties() {
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(specialty)
                .orderBy(specialty.name.asc())
                .fetch();
    }

    public List<Vet> findAll(@NonNull PageQuery pageQuery) {
        return findAll(pageQuery, null);
    }

    public List<Vet> findAll(@NonNull PageQuery pageQuery, Integer specialtyId) {
        QVet vet = QVet.vet;
        QSpecialty specialty = QSpecialty.specialty;

        JPQLQuery<Integer> idQuery;
        JPQLQuery<Long> countQuery;

        if (specialtyId != null) {
            idQuery = entityQuery
                    .selectDistinct(vet.id)
                    .from(vet)
                    .innerJoin(vet.specialties, specialty)
                    .where(specialty.id.eq(specialtyId))
                    .orderBy(vet.id.desc());

            countQuery = entityQuery
                    .select(vet.countDistinct())
                    .from(vet)
                    .innerJoin(vet.specialties, specialty)
                    .where(specialty.id.eq(specialtyId));
        } else {
            idQuery = entityQuery
                    .select(vet.id)
                    .from(vet)
                    .orderBy(vet.id.desc());

            countQuery = entityQuery
                    .select(vet.count())
                    .from(vet);
        }

        List<Integer> vetIds = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        if (vetIds.isEmpty()) {
            return Collections.emptyList();
        }

        return entityQuery
                .selectDistinct(vet)
                .from(vet)
                .leftJoin(vet.specialties, specialty).fetchJoin()
                .where(vet.id.in(vetIds))
                .orderBy(vet.id.desc())
                .fetch();
    }

    public void save(@NonNull Vet vet) {
        if (vet.isNew()) {
            entityQuery.persist(vet);
        } else {
            entityQuery.merge(vet);
        }
    }

    public void delete(@NonNull Vet vet) {
        entityQuery.remove(entityQuery.contains(vet) ? vet : entityQuery.merge(vet));
    }

    public long count() {
        QVet vet = QVet.vet;
        Long count = entityQuery
                .select(vet.count())
                .from(vet)
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public Specialty findSpecialtyById(int id) {
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(specialty)
                .where(specialty.id.eq(id))
                .fetchOne();
    }

    public long countVetsBySpecialtyId(int specialtyId) {
        QVet vet = QVet.vet;
        QSpecialty specialty = QSpecialty.specialty;
        Long count = entityQuery
                .select(vet.countDistinct())
                .from(vet)
                .innerJoin(vet.specialties, specialty)
                .where(specialty.id.eq(specialtyId))
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public void saveSpecialty(@NonNull Specialty specialty) {
        if (specialty.isNew()) {
            entityQuery.persist(specialty);
        } else {
            entityQuery.merge(specialty);
        }
    }

    public void deleteSpecialty(@NonNull Specialty specialty) {
        entityQuery.remove(entityQuery.contains(specialty) ? specialty : entityQuery.merge(specialty));
    }

}
