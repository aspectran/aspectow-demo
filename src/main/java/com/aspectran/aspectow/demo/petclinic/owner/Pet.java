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

import com.aspectran.aspectow.demo.petclinic.model.NamedEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.BatchSize;
import org.hibernate.type.NumericBooleanConverter;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Simple business object representing a pet.
 *
 * @author Ken Krebs
 * @author Juergen Hoeller
 * @author Sam Brannen
 */
@Entity
@Table(name = "pets")
@SuppressWarnings("serial")
public class Pet extends NamedEntity {

	@Column(name = "birth_date")
	private LocalDate birthDate;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "type_id")
	private PetType type;

    @Transient
    private Integer typeId;

	@Column(name = "breed")
	@Size(max = 60)
	private String breed;

	@Enumerated(EnumType.STRING)
	@Column(name = "gender")
	private PetGender gender;

	@Convert(converter = NumericBooleanConverter.class)
	@Column(name = "neutered", nullable = false)
	private boolean neutered;

	@Column(name = "microchip_no")
	@Size(max = 40)
	private String microchipNo;

	@Column(name = "weight_kg", precision = 5, scale = 2)
	@DecimalMin("0.01")
	private BigDecimal weightKg;

	@Column(name = "allergies")
	@Size(max = 255)
	private String allergies;

	@OneToMany(cascade = CascadeType.ALL, mappedBy = "pet", fetch = FetchType.LAZY)
	@OrderBy("date ASC")
	@BatchSize(size = 50)
	private Set<Visit> visits = new LinkedHashSet<>();

	public void setBirthDate(LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public LocalDate getBirthDate() {
		return this.birthDate;
	}

	public String getAgeSummary() {
		if (this.birthDate == null) {
			return "";
		}
		LocalDate now = LocalDate.now();
		if (this.birthDate.isAfter(now)) {
			return "";
		}
		Period period = Period.between(this.birthDate, now);
		if (period.getYears() > 0) {
			return period.getYears() + "y " + period.getMonths() + "m";
		}
		if (period.getMonths() > 0) {
			return period.getMonths() + "m";
		}
		return period.getDays() + "d";
	}

	public PetType getType() {
		return this.type;
	}

	public void setType(PetType type) {
		this.type = type;
	}

    public Integer getTypeId() {
        return typeId;
    }

	public void setTypeId(Integer typeId) {
		this.typeId = typeId;
	}

	public String getBreed() {
		return breed;
	}

	public void setBreed(String breed) {
		this.breed = breed;
	}

	public PetGender getGender() {
		return gender;
	}

	public void setGender(PetGender gender) {
		this.gender = gender;
	}

	public boolean isNeutered() {
		return neutered;
	}

	public void setNeutered(boolean neutered) {
		this.neutered = neutered;
	}

	public String getMicrochipNo() {
		return microchipNo;
	}

	public void setMicrochipNo(String microchipNo) {
		this.microchipNo = microchipNo;
	}

	public BigDecimal getWeightKg() {
		return weightKg;
	}

	public void setWeightKg(BigDecimal weightKg) {
		this.weightKg = weightKg;
	}

	public String getAllergies() {
		return allergies;
	}

	public void setAllergies(String allergies) {
		this.allergies = allergies;
	}

	public Collection<Visit> getVisits() {
		return this.visits;
	}

	public void addVisit(Visit visit) {
		if (visit != null) {
			visit.setPet(this);
			getVisits().add(visit);
		}
	}

    public void updatePet(@NonNull Pet pet) {
        this.setName(pet.getName());
        this.setBirthDate(pet.getBirthDate());
        this.setType(pet.getType());
        this.setBreed(pet.getBreed());
        this.setGender(pet.getGender());
        this.setNeutered(pet.isNeutered());
        this.setMicrochipNo(pet.getMicrochipNo());
        this.setWeightKg(pet.getWeightKg());
        this.setAllergies(pet.getAllergies());
    }

}
