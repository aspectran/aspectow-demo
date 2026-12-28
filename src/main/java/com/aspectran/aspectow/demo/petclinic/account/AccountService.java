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

import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.tx.Transactional;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Service handling authentication, registration, and profile synchronization
 * between {@link ClinicUser} and {@link Owner}.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class AccountService {

    public static final Set<String> DEMO_USERNAMES = Set.of(
            "george", "betty", "jean", "james", "helen", "linda", "admin"
    );

    private final ClinicUserDao clinicUserDao;

    private final OwnerDao ownerDao;

    private final PasswordEncoder passwordEncoder;

    @Autowired
    public AccountService(ClinicUserDao clinicUserDao,
                          OwnerDao ownerDao,
                          PasswordEncoder passwordEncoder) {
        this.clinicUserDao = clinicUserDao;
        this.ownerDao = ownerDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ClinicUser getUserById(int userId) {
        return clinicUserDao.findById(userId);
    }

    @Transactional
    public ClinicUser authenticate(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasLength(password)) {
            return null;
        }
        ClinicUser user = clinicUserDao.findByUsername(username);
        if (user == null || !user.isEnabled()) {
            return null;
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            return null;
        }
        user.setLastLoginAt(LocalDateTime.now());
        clinicUserDao.save(user);
        return user;
    }

    @Transactional
    public ClinicUser authenticateDemo(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        String normalized = username.trim().toLowerCase();
        if (!DEMO_USERNAMES.contains(normalized)) {
            return null;
        }
        ClinicUser user = clinicUserDao.findByUsername(normalized);
        if (user == null || !user.isEnabled()) {
            return null;
        }
        user.setLastLoginAt(LocalDateTime.now());
        clinicUserDao.save(user);
        return user;
    }

    @Transactional(readOnly = true)
    public boolean isUsernameAvailable(String username) {
        return !clinicUserDao.existsByUsername(username);
    }

    @Transactional
    public ClinicUser registerOwner(@NonNull RegistrationForm form) {
        Owner owner = new Owner();
        owner.setFirstName(form.getFirstName().trim());
        owner.setLastName(form.getLastName().trim());
        owner.setAddress(form.getAddress().trim());
        owner.setCity(form.getCity().trim());
        owner.setTelephone(form.getTelephone().trim());
        owner.setEmail(form.getEmail().trim());
        ownerDao.save(owner);

        ClinicUser user = new ClinicUser();
        user.setUsername(form.getUsername().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setDisplayName(owner.getFirstName() + " " + owner.getLastName());
        user.setEmail(owner.getEmail());
        user.setRole(ClinicRole.OWNER);
        user.setOwnerId(owner.getId());
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        clinicUserDao.save(user);
        return user;
    }

    @Transactional
    public ClinicUser updateProfile(int userId, @NonNull ProfileForm form) {
        ClinicUser user = clinicUserDao.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + userId);
        }
        user.setDisplayName(form.getDisplayName().trim());
        user.setEmail(form.getEmail().trim());

        if (user.getOwnerId() != null) {
            Owner owner = ownerDao.findById(user.getOwnerId());
            if (owner != null) {
                owner.setFirstName(form.getFirstName().trim());
                owner.setLastName(form.getLastName().trim());
                owner.setAddress(form.getAddress().trim());
                owner.setCity(form.getCity().trim());
                owner.setTelephone(form.getTelephone().trim());
                owner.setEmail(form.getEmail().trim());
                ownerDao.save(owner);
                user.setDisplayName(owner.getFirstName() + " " + owner.getLastName());
            }
        }
        clinicUserDao.save(user);
        return user;
    }

    @Transactional
    public boolean changePassword(int userId, String currentPassword, String newPassword) {
        ClinicUser user = clinicUserDao.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + userId);
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        clinicUserDao.save(user);
        return true;
    }

}
