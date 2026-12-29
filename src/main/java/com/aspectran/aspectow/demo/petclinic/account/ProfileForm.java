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

import com.aspectran.aspectow.demo.petclinic.common.validation.constraints.TelephoneNumber;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import org.jspecify.annotations.NonNull;

/**
 * Form command object for updating the signed-in user's profile and linked owner contact details.
 *
 * <p>Created: 2026-12-28</p>
 */
public class ProfileForm {

    @NotBlank(groups = {Default.class, OwnerProfile.class})
    @Size(max = 80, groups = {Default.class, OwnerProfile.class})
    private String displayName;

    @NotBlank(groups = {Default.class, OwnerProfile.class})
    @Email(groups = {Default.class, OwnerProfile.class})
    @Size(max = 100, groups = {Default.class, OwnerProfile.class})
    private String email;

    @NotBlank(groups = OwnerProfile.class)
    @Size(max = 30, groups = OwnerProfile.class)
    private String firstName;

    @NotBlank(groups = OwnerProfile.class)
    @Size(max = 30, groups = OwnerProfile.class)
    private String lastName;

    @NotBlank(groups = OwnerProfile.class)
    @Size(max = 255, groups = OwnerProfile.class)
    private String address;

    @NotBlank(groups = OwnerProfile.class)
    @Size(max = 80, groups = OwnerProfile.class)
    private String city;

    @NotBlank(groups = OwnerProfile.class)
    @TelephoneNumber(groups = OwnerProfile.class)
    private String telephone;

    public interface OwnerProfile {
    }

    @NonNull
    public static ProfileForm from(@NotNull @NonNull ClinicUser user, Owner owner) {
        ProfileForm form = new ProfileForm();
        form.setDisplayName(user.getDisplayName());
        form.setEmail(user.getEmail());
        if (owner != null) {
            form.setFirstName(owner.getFirstName());
            form.setLastName(owner.getLastName());
            form.setAddress(owner.getAddress());
            form.setCity(owner.getCity());
            form.setTelephone(owner.getTelephone());
        }
        return form;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

}
