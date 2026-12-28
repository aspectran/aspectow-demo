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
package com.aspectran.aspectow.demo.petclinic.appointment;

import com.aspectran.aspectow.demo.petclinic.catalog.QMedicalService;
import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.aspectow.demo.petclinic.owner.QOwner;
import com.aspectran.aspectow.demo.petclinic.owner.QPet;
import com.aspectran.aspectow.demo.petclinic.owner.QPetType;
import com.aspectran.aspectow.demo.petclinic.vet.QVet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.querydsl.EntityQuery;
import com.aspectran.jpa.querydsl.support.QuerydslPagingSupport;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.JPQLQuery;
import org.jspecify.annotations.NonNull;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Repository class for {@link Appointment} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class AppointmentDao {

    private final EntityQuery entityQuery;

    @Autowired
    public AppointmentDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public Appointment findById(int id) {
        QAppointment appt = QAppointment.appointment;
        QOwner owner = QOwner.owner;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        QVet vet = QVet.vet;
        QMedicalService service = QMedicalService.medicalService;
        return entityQuery
                .selectFrom(appt)
                .join(appt.owner, owner).fetchJoin()
                .join(appt.pet, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .join(appt.vet, vet).fetchJoin()
                .leftJoin(appt.service, service).fetchJoin()
                .where(appt.id.eq(id))
                .fetchOne();
    }

    public Set<String> findBookedTimes(int vetId, @NonNull LocalDate date) {
        QAppointment appt = QAppointment.appointment;
        List<String> times = entityQuery
                .select(appt.appointmentTime)
                .from(appt)
                .where(appt.vet.id.eq(vetId)
                        .and(appt.appointmentDate.eq(date))
                        .and(appt.activeSlotKey.isNotNull()))
                .fetch();
        return new HashSet<>(times);
    }

    public boolean existsActiveSlot(int vetId, @NonNull LocalDate date, @NonNull String time) {
        QAppointment appt = QAppointment.appointment;
        String slotKey = Appointment.buildSlotKey(vetId, date, time);
        Long count = entityQuery
                .select(appt.count())
                .from(appt)
                .where(appt.activeSlotKey.eq(slotKey))
                .fetchOne();
        return (count != null && count > 0);
    }

    public List<Appointment> findByOwner(int ownerId, @NonNull PageQuery pageQuery, AppointmentStatus status) {
        QAppointment appt = QAppointment.appointment;
        BooleanBuilder predicate = new BooleanBuilder();
        predicate.and(appt.owner.id.eq(ownerId));
        if (status != null) {
            predicate.and(appt.status.eq(status));
        }

        JPQLQuery<Integer> idQuery = entityQuery
                .select(appt.id)
                .from(appt)
                .where(predicate)
                .orderBy(appt.appointmentDate.desc(), appt.appointmentTime.desc(), appt.id.desc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(appt.count())
                .from(appt)
                .where(predicate);

        List<Integer> ids = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        return fetchByIds(ids, false);
    }

    public List<Appointment> findForDesk(@NonNull PageQuery pageQuery,
                                         LocalDate date,
                                         AppointmentStatus status,
                                         Integer vetId,
                                         String keyword) {
        QAppointment appt = QAppointment.appointment;
        BooleanBuilder predicate = new BooleanBuilder();
        if (date != null) {
            predicate.and(appt.appointmentDate.eq(date));
        }
        if (status != null) {
            predicate.and(appt.status.eq(status));
        }
        if (vetId != null) {
            predicate.and(appt.vet.id.eq(vetId));
        }
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            predicate.and(
                    appt.appointmentNo.containsIgnoreCase(trimmed)
                            .or(appt.owner.firstName.containsIgnoreCase(trimmed))
                            .or(appt.owner.lastName.containsIgnoreCase(trimmed))
                            .or(appt.pet.name.containsIgnoreCase(trimmed))
            );
        }

        JPQLQuery<Integer> idQuery = entityQuery
                .select(appt.id)
                .from(appt)
                .where(predicate)
                .orderBy(appt.appointmentDate.asc(), appt.appointmentTime.asc(), appt.id.asc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(appt.count())
                .from(appt)
                .where(predicate);

        List<Integer> ids = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        return fetchByIds(ids, true);
    }

    public List<Appointment> findByPetId(int petId) {
        QAppointment appt = QAppointment.appointment;
        QVet vet = QVet.vet;
        QMedicalService service = QMedicalService.medicalService;
        return entityQuery
                .selectFrom(appt)
                .join(appt.vet, vet).fetchJoin()
                .leftJoin(appt.service, service).fetchJoin()
                .where(appt.pet.id.eq(petId))
                .orderBy(appt.appointmentDate.desc(), appt.appointmentTime.desc(), appt.id.desc())
                .fetch();
    }

    public List<Appointment> findUpcomingByOwnerId(int ownerId, @NonNull LocalDate fromDate, int limit) {
        QAppointment appt = QAppointment.appointment;
        QPet pet = QPet.pet;
        QVet vet = QVet.vet;
        QMedicalService service = QMedicalService.medicalService;
        return entityQuery
                .selectFrom(appt)
                .join(appt.pet, pet).fetchJoin()
                .join(appt.vet, vet).fetchJoin()
                .leftJoin(appt.service, service).fetchJoin()
                .where(appt.owner.id.eq(ownerId)
                        .and(appt.appointmentDate.goe(fromDate))
                        .and(appt.activeSlotKey.isNotNull()))
                .orderBy(appt.appointmentDate.asc(), appt.appointmentTime.asc())
                .limit(limit)
                .fetch();
    }

    public long countByDateAndStatus(@NonNull LocalDate date, AppointmentStatus status) {
        QAppointment appt = QAppointment.appointment;
        BooleanBuilder predicate = new BooleanBuilder();
        predicate.and(appt.appointmentDate.eq(date));
        if (status != null) {
            predicate.and(appt.status.eq(status));
        }
        Long count = entityQuery
                .select(appt.count())
                .from(appt)
                .where(predicate)
                .fetchOne();
        return (count != null ? count : 0L);
    }

    /**
     * Returns appointment counts grouped by {@link AppointmentStatus} for the given date
     * in a single aggregate query.
     * @param date target appointment date
     * @return map of status to count
     */
    @NonNull
    public Map<AppointmentStatus, Long> countGroupByStatus(@NonNull LocalDate date) {
        QAppointment appt = QAppointment.appointment;
        NumberExpression<Long> countExpr = appt.count();
        List<Tuple> rows = entityQuery
                .select(appt.status, countExpr)
                .from(appt)
                .where(appt.appointmentDate.eq(date))
                .groupBy(appt.status)
                .fetch();
        Map<AppointmentStatus, Long> counts = new EnumMap<>(AppointmentStatus.class);
        for (Tuple row : rows) {
            AppointmentStatus status = row.get(appt.status);
            Long count = row.get(countExpr);
            if (status != null && count != null) {
                counts.put(status, count);
            }
        }
        return counts;
    }

    public void save(@NonNull Appointment appointment) {
        if (appointment.isNew()) {
            entityQuery.persist(appointment);
        } else {
            entityQuery.merge(appointment);
        }
    }

    public void deleteByOwnerId(int ownerId) {
        QAppointment appt = QAppointment.appointment;
        entityQuery.delete(appt).where(appt.owner.id.eq(ownerId)).execute();
    }

    public void deleteByPetId(int petId) {
        QAppointment appt = QAppointment.appointment;
        entityQuery.delete(appt).where(appt.pet.id.eq(petId)).execute();
    }

    public void deleteByVetId(int vetId) {
        QAppointment appt = QAppointment.appointment;
        entityQuery.delete(appt).where(appt.vet.id.eq(vetId)).execute();
    }

    private List<Appointment> fetchByIds(Collection<Integer> ids, boolean ascending) {
        QAppointment appt = QAppointment.appointment;
        QOwner owner = QOwner.owner;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        QVet vet = QVet.vet;
        QMedicalService service = QMedicalService.medicalService;
        JPQLQuery<Appointment> query = entityQuery
                .selectFrom(appt)
                .join(appt.owner, owner).fetchJoin()
                .join(appt.pet, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .join(appt.vet, vet).fetchJoin()
                .leftJoin(appt.service, service).fetchJoin()
                .where(appt.id.in(ids));
        if (ascending) {
            query.orderBy(appt.appointmentDate.asc(), appt.appointmentTime.asc(), appt.id.asc());
        } else {
            query.orderBy(appt.appointmentDate.desc(), appt.appointmentTime.desc(), appt.id.desc());
        }
        return query.fetch();
    }

}
