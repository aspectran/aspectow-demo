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

import org.jspecify.annotations.NonNull;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Serializable session state representing the currently signed-in PetClinic user.
 *
 * <p>Created: 2026-12-28</p>
 */
public class ClinicSession implements Serializable {

    @Serial
    private static final long serialVersionUID = 4082195531849021174L;

    private Integer userId;
    private String username;
    private String displayName;
    private String email;
    private ClinicRole role;
    private Integer ownerId;
    private Integer vetId;
    private boolean authenticated;

    public static @NonNull ClinicSession fromUser(@NonNull ClinicUser user) {
        ClinicSession session = new ClinicSession();
        session.setUserId(user.getId());
        session.setUsername(user.getUsername());
        session.setDisplayName(user.getDisplayName());
        session.setEmail(user.getEmail());
        session.setRole(user.getRole());
        session.setOwnerId(user.getOwnerId());
        session.setVetId(user.getVetId());
        session.setAuthenticated(true);
        return session;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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

    public ClinicRole getRole() {
        return role;
    }

    public void setRole(ClinicRole role) {
        this.role = role;
    }

    public Integer getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Integer ownerId) {
        this.ownerId = ownerId;
    }

    public Integer getVetId() {
        return vetId;
    }

    public void setVetId(Integer vetId) {
        this.vetId = vetId;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public void setAuthenticated(boolean authenticated) {
        this.authenticated = authenticated;
    }

    public boolean isOwner() {
        return (authenticated && role == ClinicRole.OWNER);
    }

    public boolean isVet() {
        return (authenticated && role == ClinicRole.VET);
    }

    public boolean isAdmin() {
        return (authenticated && role == ClinicRole.ADMIN);
    }

    public boolean isStaff() {
        return (authenticated && role != null && role.isStaff());
    }

    public boolean canAccessOwner(Integer targetOwnerId) {
        if (!authenticated) {
            return false;
        }
        if (isStaff()) {
            return true;
        }
        return (isOwner() && targetOwnerId != null && Objects.equals(ownerId, targetOwnerId));
    }

}
