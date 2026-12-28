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
package com.aspectran.aspectow.demo.petclinic.catalog;

import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.aspectow.demo.petclinic.vet.QSpecialty;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.querydsl.EntityQuery;
import com.aspectran.jpa.querydsl.support.QuerydslPagingSupport;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.JPQLQuery;
import org.jspecify.annotations.NonNull;

import java.util.Collections;
import java.util.List;

/**
 * Repository class for {@link MedicalService} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class MedicalServiceDao {

    private final EntityQuery entityQuery;

    @Autowired
    public MedicalServiceDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public MedicalService findById(int id) {
        QMedicalService service = QMedicalService.medicalService;
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(service)
                .leftJoin(service.specialty, specialty).fetchJoin()
                .where(service.id.eq(id))
                .fetchOne();
    }

    public MedicalService findByCode(String code) {
        QMedicalService service = QMedicalService.medicalService;
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(service)
                .leftJoin(service.specialty, specialty).fetchJoin()
                .where(service.code.eq(code))
                .fetchOne();
    }

    public List<MedicalService> findActiveAll() {
        QMedicalService service = QMedicalService.medicalService;
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(service)
                .leftJoin(service.specialty, specialty).fetchJoin()
                .where(service.active.isTrue())
                .orderBy(service.category.asc(), service.name.asc())
                .fetch();
    }

    public List<MedicalService> findAllIncludingInactive() {
        QMedicalService service = QMedicalService.medicalService;
        QSpecialty specialty = QSpecialty.specialty;
        return entityQuery
                .selectFrom(service)
                .leftJoin(service.specialty, specialty).fetchJoin()
                .orderBy(service.category.asc(), service.code.asc())
                .fetch();
    }

    public long countBySpecialtyId(int specialtyId) {
        QMedicalService service = QMedicalService.medicalService;
        Long count = entityQuery
                .select(service.count())
                .from(service)
                .where(service.specialty.id.eq(specialtyId))
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public List<MedicalService> findAll(@NonNull PageQuery pageQuery,
                                        MedicalServiceCategory category,
                                        Integer specialtyId,
                                        String keyword,
                                        boolean activeOnly) {
        QMedicalService service = QMedicalService.medicalService;
        QSpecialty specialty = QSpecialty.specialty;

        BooleanBuilder predicate = buildPredicate(service, category, specialtyId, keyword, activeOnly);

        JPQLQuery<Integer> idQuery = entityQuery
                .select(service.id)
                .from(service)
                .where(predicate)
                .orderBy(service.category.asc(), service.name.asc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(service.count())
                .from(service)
                .where(predicate);

        List<Integer> serviceIds = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        if (serviceIds.isEmpty()) {
            return Collections.emptyList();
        }

        return entityQuery
                .selectFrom(service)
                .leftJoin(service.specialty, specialty).fetchJoin()
                .where(service.id.in(serviceIds))
                .orderBy(service.category.asc(), service.name.asc())
                .fetch();
    }

    public long countActive() {
        QMedicalService service = QMedicalService.medicalService;
        Long count = entityQuery
                .select(service.count())
                .from(service)
                .where(service.active.isTrue())
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public void save(@NonNull MedicalService service) {
        if (service.isNew()) {
            entityQuery.persist(service);
        } else {
            entityQuery.merge(service);
        }
    }

    public void delete(@NonNull MedicalService service) {
        entityQuery.remove(entityQuery.contains(service) ? service : entityQuery.merge(service));
    }

    @NonNull
    private BooleanBuilder buildPredicate(QMedicalService service,
                                          MedicalServiceCategory category,
                                          Integer specialtyId,
                                          String keyword,
                                          boolean activeOnly) {
        BooleanBuilder predicate = new BooleanBuilder();
        if (activeOnly) {
            predicate.and(service.active.isTrue());
        }
        if (category != null) {
            predicate.and(service.category.eq(category));
        }
        if (specialtyId != null) {
            predicate.and(service.specialty.id.eq(specialtyId));
        }
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            predicate.and(
                    service.name.containsIgnoreCase(trimmed)
                            .or(service.code.containsIgnoreCase(trimmed))
                            .or(service.description.containsIgnoreCase(trimmed))
            );
        }
        return predicate;
    }

}
