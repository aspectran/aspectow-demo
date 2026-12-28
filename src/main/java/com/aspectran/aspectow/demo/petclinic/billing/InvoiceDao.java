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
package com.aspectran.aspectow.demo.petclinic.billing;

import com.aspectran.aspectow.demo.petclinic.catalog.QMedicalService;
import com.aspectran.aspectow.demo.petclinic.common.db.PetclinicEntityQuery;
import com.aspectran.aspectow.demo.petclinic.owner.QOwner;
import com.aspectran.aspectow.demo.petclinic.owner.QPet;
import com.aspectran.aspectow.demo.petclinic.owner.QPetType;
import com.aspectran.aspectow.demo.petclinic.owner.QVisit;
import com.aspectran.aspectow.demo.petclinic.owner.QVisitItem;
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
import java.time.LocalTime;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository class for {@link Invoice} domain objects.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class InvoiceDao {

    private final EntityQuery entityQuery;

    @Autowired
    public InvoiceDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

    public Invoice findById(int id) {
        QInvoice invoice = QInvoice.invoice;
        QOwner owner = QOwner.owner;
        QVisit visit = QVisit.visit;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        QVet vet = QVet.vet;
        QPayment payment = QPayment.payment;

        Invoice result = entityQuery
                .selectDistinct(invoice)
                .from(invoice)
                .join(invoice.owner, owner).fetchJoin()
                .join(invoice.visit, visit).fetchJoin()
                .leftJoin(visit.pet, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .leftJoin(visit.vet, vet).fetchJoin()
                .leftJoin(invoice.payments, payment).fetchJoin()
                .where(invoice.id.eq(id))
                .fetchOne();

        if (result != null && result.getVisit() != null) {
            QVisit v = QVisit.visit;
            QVisitItem item = QVisitItem.visitItem;
            QMedicalService service = QMedicalService.medicalService;
            entityQuery
                    .selectDistinct(v)
                    .from(v)
                    .leftJoin(v.items, item).fetchJoin()
                    .leftJoin(item.service, service).fetchJoin()
                    .where(v.id.eq(result.getVisit().getId()))
                    .fetchOne();
        }
        return result;
    }

    public Invoice findByVisitId(int visitId) {
        QInvoice invoice = QInvoice.invoice;
        return entityQuery
                .selectFrom(invoice)
                .where(invoice.visit.id.eq(visitId))
                .fetchOne();
    }

    public Map<Integer, Invoice> findMapByVisitIds(Collection<Integer> visitIds) {
        if (visitIds == null || visitIds.isEmpty()) {
            return Collections.emptyMap();
        }
        QInvoice invoice = QInvoice.invoice;
        List<Invoice> list = entityQuery
                .selectFrom(invoice)
                .where(invoice.visit.id.in(visitIds))
                .fetch();
        Map<Integer, Invoice> map = new LinkedHashMap<>();
        for (Invoice inv : list) {
            if (inv.getVisit() != null) {
                map.put(inv.getVisit().getId(), inv);
            }
        }
        return map;
    }

    public List<Invoice> findByOwner(int ownerId,
                                     @NonNull PageQuery pageQuery,
                                     InvoiceStatus status,
                                     LocalDate startDate,
                                     LocalDate endDate) {
        QInvoice invoice = QInvoice.invoice;
        BooleanBuilder predicate = buildPredicate(invoice, ownerId, status, startDate, endDate, null);

        JPQLQuery<Integer> idQuery = entityQuery
                .select(invoice.id)
                .from(invoice)
                .where(predicate)
                .orderBy(invoice.issuedAt.desc(), invoice.id.desc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(invoice.count())
                .from(invoice)
                .where(predicate);

        List<Integer> ids = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        return fetchByIds(ids);
    }

    public List<Invoice> findAll(@NonNull PageQuery pageQuery,
                                 InvoiceStatus status,
                                 LocalDate startDate,
                                 LocalDate endDate,
                                 String keyword) {
        QInvoice invoice = QInvoice.invoice;
        BooleanBuilder predicate = buildPredicate(invoice, null, status, startDate, endDate, keyword);

        JPQLQuery<Integer> idQuery = entityQuery
                .select(invoice.id)
                .from(invoice)
                .where(predicate)
                .orderBy(invoice.issuedAt.desc(), invoice.id.desc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(invoice.count())
                .from(invoice)
                .where(predicate);

        List<Integer> ids = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        return fetchByIds(ids);
    }

    public long countByStatus(InvoiceStatus status) {
        QInvoice invoice = QInvoice.invoice;
        BooleanBuilder predicate = new BooleanBuilder();
        if (status != null) {
            predicate.and(invoice.status.eq(status));
        }
        Long count = entityQuery
                .select(invoice.count())
                .from(invoice)
                .where(predicate)
                .fetchOne();
        return (count != null ? count : 0L);
    }

    /**
     * Returns invoice counts grouped by {@link InvoiceStatus} in a single aggregate query.
     * @return map of status to count
     */
    @NonNull
    public Map<InvoiceStatus, Long> countGroupByStatus() {
        QInvoice invoice = QInvoice.invoice;
        NumberExpression<Long> countExpr = invoice.count();
        List<Tuple> rows = entityQuery
                .select(invoice.status, countExpr)
                .from(invoice)
                .groupBy(invoice.status)
                .fetch();
        Map<InvoiceStatus, Long> counts = new EnumMap<>(InvoiceStatus.class);
        for (Tuple row : rows) {
            InvoiceStatus status = row.get(invoice.status);
            Long count = row.get(countExpr);
            if (status != null && count != null) {
                counts.put(status, count);
            }
        }
        return counts;
    }

    public List<Invoice> findUnpaidByOwnerId(int ownerId, int limit) {
        QInvoice invoice = QInvoice.invoice;
        QVisit visit = QVisit.visit;
        QPet pet = QPet.pet;
        return entityQuery
                .selectFrom(invoice)
                .join(invoice.visit, visit).fetchJoin()
                .leftJoin(visit.pet, pet).fetchJoin()
                .where(invoice.owner.id.eq(ownerId)
                        .and(invoice.status.in(InvoiceStatus.UNPAID, InvoiceStatus.PARTIAL)))
                .orderBy(invoice.issuedAt.desc())
                .limit(limit)
                .fetch();
    }

    public List<Integer> findIdsByOwnerId(int ownerId) {
        QInvoice invoice = QInvoice.invoice;
        return entityQuery
                .select(invoice.id)
                .from(invoice)
                .where(invoice.owner.id.eq(ownerId))
                .fetch();
    }

    public List<Integer> findIdsByVisitIds(Collection<Integer> visitIds) {
        if (visitIds == null || visitIds.isEmpty()) {
            return Collections.emptyList();
        }
        QInvoice invoice = QInvoice.invoice;
        return entityQuery
                .select(invoice.id)
                .from(invoice)
                .where(invoice.visit.id.in(visitIds))
                .fetch();
    }

    public void save(@NonNull Invoice invoice) {
        if (invoice.isNew()) {
            entityQuery.persist(invoice);
        } else {
            entityQuery.merge(invoice);
        }
    }

    public void deleteByIds(Collection<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        QInvoice invoice = QInvoice.invoice;
        entityQuery
                .delete(invoice)
                .where(invoice.id.in(ids))
                .execute();
    }

    @NonNull
    private BooleanBuilder buildPredicate(QInvoice invoice,
                                                   Integer ownerId,
                                                   InvoiceStatus status,
                                                   LocalDate startDate,
                                                   LocalDate endDate,
                                                   String keyword) {
        BooleanBuilder predicate = new BooleanBuilder();
        if (ownerId != null) {
            predicate.and(invoice.owner.id.eq(ownerId));
        }
        if (status != null) {
            predicate.and(invoice.status.eq(status));
        }
        if (startDate != null) {
            predicate.and(invoice.issuedAt.goe(startDate.atStartOfDay()));
        }
        if (endDate != null) {
            predicate.and(invoice.issuedAt.loe(endDate.atTime(LocalTime.MAX)));
        }
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            predicate.and(
                    invoice.invoiceNo.containsIgnoreCase(trimmed)
                            .or(invoice.owner.firstName.containsIgnoreCase(trimmed))
                            .or(invoice.owner.lastName.containsIgnoreCase(trimmed))
                            .or(invoice.visit.pet.name.containsIgnoreCase(trimmed))
            );
        }
        return predicate;
    }

    private List<Invoice> fetchByIds(@NonNull List<Integer> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        QInvoice invoice = QInvoice.invoice;
        QOwner owner = QOwner.owner;
        QVisit visit = QVisit.visit;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        QVet vet = QVet.vet;
        return entityQuery
                .selectFrom(invoice)
                .join(invoice.owner, owner).fetchJoin()
                .join(invoice.visit, visit).fetchJoin()
                .leftJoin(visit.pet, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .leftJoin(visit.vet, vet).fetchJoin()
                .where(invoice.id.in(ids))
                .orderBy(invoice.issuedAt.desc(), invoice.id.desc())
                .fetch();
    }

}
