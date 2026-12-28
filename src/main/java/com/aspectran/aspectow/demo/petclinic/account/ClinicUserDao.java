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
package com.aspectran.aspectow.demo.petclinic.account;

import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.querydsl.EntityQuery;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

/**
 * Repository class for {@link ClinicUser} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class ClinicUserDao {

    private final EntityQuery entityQuery;

    @Autowired
    public ClinicUserDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public ClinicUser findById(int id) {
        return entityQuery.find(ClinicUser.class, id);
    }

    public ClinicUser findByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        QClinicUser user = QClinicUser.clinicUser;
        return entityQuery
                .selectFrom(user)
                .where(user.username.equalsIgnoreCase(username.trim()))
                .fetchOne();
    }

    public ClinicUser findByOwnerId(int ownerId) {
        QClinicUser user = QClinicUser.clinicUser;
        return entityQuery
                .selectFrom(user)
                .where(user.ownerId.eq(ownerId))
                .fetchOne();
    }

    public boolean existsByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return false;
        }
        QClinicUser user = QClinicUser.clinicUser;
        Long count = entityQuery
                .select(user.count())
                .from(user)
                .where(user.username.equalsIgnoreCase(username.trim()))
                .fetchOne();
        return (count != null && count > 0);
    }

    public void save(@NonNull ClinicUser user) {
        if (user.isNew()) {
            entityQuery.persist(user);
        } else {
            entityQuery.merge(user);
        }
    }

    public void unlinkOwner(int ownerId) {
        QClinicUser user = QClinicUser.clinicUser;
        entityQuery
                .update(user)
                .setNull(user.ownerId)
                .set(user.enabled, false)
                .where(user.ownerId.eq(ownerId))
                .execute();
    }

    public void unlinkVet(int vetId) {
        QClinicUser user = QClinicUser.clinicUser;
        entityQuery
                .update(user)
                .setNull(user.vetId)
                .set(user.enabled, false)
                .where(user.vetId.eq(vetId))
                .execute();
    }

}
