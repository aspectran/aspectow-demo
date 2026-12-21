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
        return entityQuery.find(Vet.class, id);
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

        JPQLQuery<Vet> contentQuery = entityQuery
                .selectDistinct(vet)
                .from(vet);

        JPQLQuery<Long> countQuery;

        if (specialtyId != null) {
            contentQuery.innerJoin(vet.specialties, specialty)
                    .where(specialty.id.eq(specialtyId));

            countQuery = entityQuery
                    .select(vet.countDistinct())
                    .from(vet)
                    .innerJoin(vet.specialties, specialty)
                    .where(specialty.id.eq(specialtyId));
        } else {
            countQuery = entityQuery
                    .select(vet.count())
                    .from(vet);
        }

        contentQuery.orderBy(vet.id.desc());

        return QuerydslPagingSupport.fetch(contentQuery, countQuery, pageQuery);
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

}
