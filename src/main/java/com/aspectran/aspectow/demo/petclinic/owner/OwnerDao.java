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
 * Repository class for <code>Owner</code> domain objects All method names are compliant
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
public class OwnerDao {

    private final EntityQuery entityQuery;

    @Autowired
    public OwnerDao(PetclinicEntityQuery entityQuery) {
        this.entityQuery = entityQuery;
    }

	/**
	 * Retrieve all {@link PetType}s from the data store.
	 * @return a Collection of {@link PetType}s.
	 */
	public List<PetType> findPetTypes() {
        QPetType petType = QPetType.petType;
        return entityQuery
                .selectFrom(petType)
                .orderBy(petType.name.asc())
                .fetch();
    }

	/**
	 * Retrieve {@link Owner}s from the data store by last name, returning all owners
	 * whose last name <i>starts</i> with the given name.
	 * @param lastName Value to search for
	 * @return a Collection of matching {@link Owner}s (or an empty Collection if none
	 * found)
	 */
	public List<Owner> findByLastName(String lastName, @NonNull PageQuery pageQuery) {
        QOwner owner = QOwner.owner;
        JPQLQuery<Integer> idQuery = entityQuery
                .select(owner.id)
                .from(owner)
                .where(owner.lastName.startsWith(lastName))
                .orderBy(owner.id.desc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(owner.count())
                .from(owner)
                .where(owner.lastName.startsWith(lastName));

        List<Integer> ownerIds = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        return fetchOwnersWithPetsByIds(ownerIds);
    }

	/**
	 * Retrieve an {@link Owner} from the data store by id.
	 * @param id the id to search for
	 * @return the {@link Owner} if found
	 */
	public Owner findById(int id) {
        QOwner owner = QOwner.owner;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        Owner result = entityQuery
                .selectDistinct(owner)
                .from(owner)
                .leftJoin(owner.pets, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .where(owner.id.eq(id))
                .fetchOne();
        initializeVisits(result);
        return result;
    }

	/**
	 * Retrieve an {@link Owner} from the data store by id.
	 * @param ownerId the id to search for
	 * @param petId the id to search for
	 * @return the {@link Owner} if found
	 */
	public Owner findById(int ownerId, int petId) {
        QOwner owner = QOwner.owner;
        QPet pet = QPet.pet;
        QPetType petType = QPetType.petType;
        Owner result = entityQuery
                .selectDistinct(owner)
                .from(owner)
                .leftJoin(owner.pets, pet).fetchJoin()
                .leftJoin(pet.type, petType).fetchJoin()
                .where(owner.id.eq(ownerId).and(owner.pets.any().id.eq(petId)))
                .fetchOne();
        initializeVisits(result);
        return result;
    }

    private void initializeVisits(Owner owner) {
        if (owner == null || owner.getPets().isEmpty()) {
            return;
        }
        QPet pet = QPet.pet;
        QVisit visit = QVisit.visit;
        entityQuery
                .selectDistinct(pet)
                .from(pet)
                .leftJoin(pet.visits, visit).fetchJoin()
                .where(pet.in(owner.getPets()))
                .fetch();
    }

	/**
	 * Save an {@link Owner} to the data store, either inserting or updating it.
	 * @param owner the {@link Owner} to save
	 */
	public void save(@NonNull Owner owner) {
        if (owner.isNew()) {
            entityQuery.persist(owner);
        } else {
            entityQuery.merge(owner);
        }
    }

	/**
	 * Delete an {@link Owner} from the data store.
	 * @param owner the {@link Owner} to delete
	 */
	public void delete(@NonNull Owner owner) {
        entityQuery.remove(entityQuery.contains(owner) ? owner : entityQuery.merge(owner));
    }

	/**
	 * Returns all the owners from data store.
	 **/
	public List<Owner> findAll(@NonNull PageQuery pageQuery) {
        QOwner owner = QOwner.owner;
        JPQLQuery<Integer> idQuery = entityQuery
                .select(owner.id)
                .from(owner)
                .orderBy(owner.id.desc());

        JPQLQuery<Long> countQuery = entityQuery
                .select(owner.count())
                .from(owner);

        List<Integer> ownerIds = QuerydslPagingSupport.fetch(idQuery, countQuery, pageQuery);
        return fetchOwnersWithPetsByIds(ownerIds);
    }

    public long count() {
        QOwner owner = QOwner.owner;
        Long count = entityQuery
                .select(owner.count())
                .from(owner)
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public long countPets() {
        QPet pet = QPet.pet;
        Long count = entityQuery
                .select(pet.count())
                .from(pet)
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public PetType findPetTypeById(int id) {
        QPetType petType = QPetType.petType;
        return entityQuery
                .selectFrom(petType)
                .where(petType.id.eq(id))
                .fetchOne();
    }

    public long countPetsByTypeId(int typeId) {
        QPet pet = QPet.pet;
        Long count = entityQuery
                .select(pet.count())
                .from(pet)
                .where(pet.type.id.eq(typeId))
                .fetchOne();
        return (count != null ? count : 0L);
    }

    public void savePetType(@NonNull PetType petType) {
        if (petType.isNew()) {
            entityQuery.persist(petType);
        } else {
            entityQuery.merge(petType);
        }
    }

    public void deletePetType(@NonNull PetType petType) {
        entityQuery.remove(entityQuery.contains(petType) ? petType : entityQuery.merge(petType));
    }

    private List<Owner> fetchOwnersWithPetsByIds(@NonNull List<Integer> ownerIds) {
        if (ownerIds.isEmpty()) {
            return Collections.emptyList();
        }
        QOwner owner = QOwner.owner;
        QPet pet = QPet.pet;
        return entityQuery
                .selectDistinct(owner)
                .from(owner)
                .leftJoin(owner.pets, pet).fetchJoin()
                .where(owner.id.in(ownerIds))
                .orderBy(owner.id.desc())
                .fetch();
    }

}
