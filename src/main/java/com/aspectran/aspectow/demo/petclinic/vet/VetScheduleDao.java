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
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository class for {@link VetSchedule} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class VetScheduleDao {

    private final EntityQuery entityQuery;

    @Autowired
    public VetScheduleDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public VetSchedule findById(int id) {
        QVetSchedule schedule = QVetSchedule.vetSchedule;
        QVet vet = QVet.vet;
        return entityQuery
                .selectFrom(schedule)
                .join(schedule.vet, vet).fetchJoin()
                .where(schedule.id.eq(id))
                .fetchOne();
    }

    public List<VetSchedule> findAllWithVet() {
        QVetSchedule schedule = QVetSchedule.vetSchedule;
        QVet vet = QVet.vet;
        return entityQuery
                .selectFrom(schedule)
                .join(schedule.vet, vet).fetchJoin()
                .orderBy(vet.firstName.asc(), vet.lastName.asc(), schedule.dayOfWeek.asc())
                .fetch();
    }

    public List<VetSchedule> findByVetId(int vetId) {
        QVetSchedule schedule = QVetSchedule.vetSchedule;
        return entityQuery
                .selectFrom(schedule)
                .where(schedule.vet.id.eq(vetId))
                .orderBy(schedule.dayOfWeek.asc())
                .fetch();
    }

    public Map<Integer, List<VetSchedule>> findByVetIds(Collection<Integer> vetIds) {
        if (vetIds == null || vetIds.isEmpty()) {
            return Collections.emptyMap();
        }
        QVetSchedule schedule = QVetSchedule.vetSchedule;
        QVet vet = QVet.vet;
        List<VetSchedule> schedules = entityQuery
                .selectFrom(schedule)
                .join(schedule.vet, vet).fetchJoin()
                .where(vet.id.in(vetIds).and(schedule.available.isTrue()))
                .orderBy(vet.id.asc(), schedule.dayOfWeek.asc())
                .fetch();

        Map<Integer, List<VetSchedule>> result = new LinkedHashMap<>();
        for (VetSchedule s : schedules) {
            Integer vetId = s.getVet().getId();
            result.computeIfAbsent(vetId, k -> new ArrayList<>()).add(s);
        }
        return result;
    }

    public VetSchedule findByVetIdAndDayOfWeek(int vetId, int dayOfWeek) {
        QVetSchedule schedule = QVetSchedule.vetSchedule;
        return entityQuery
                .selectFrom(schedule)
                .where(schedule.vet.id.eq(vetId).and(schedule.dayOfWeek.eq(dayOfWeek)))
                .fetchOne();
    }

    public void save(@NonNull VetSchedule schedule) {
        if (schedule.isNew()) {
            entityQuery.persist(schedule);
        } else {
            entityQuery.merge(schedule);
        }
    }

    public void delete(@NonNull VetSchedule schedule) {
        entityQuery.remove(entityQuery.contains(schedule) ? schedule : entityQuery.merge(schedule));
    }

    public void deleteByVetId(int vetId) {
        QVetSchedule schedule = QVetSchedule.vetSchedule;
        entityQuery
                .delete(schedule)
                .where(schedule.vet.id.eq(vetId))
                .execute();
    }

}
