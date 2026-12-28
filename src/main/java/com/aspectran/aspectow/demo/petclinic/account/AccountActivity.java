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

import com.aspectran.aspectow.demo.petclinic.common.validation.DefaultValidator;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.Request;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.utils.StringUtils;
import com.aspectran.web.support.http.HttpStatusSetter;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Controller handling login, one-click demo role switching, registration,
 * profile updates, and password changes.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class AccountActivity {

    private final AccountService accountService;

    private final ClinicUserDao clinicUserDao;

    private final OwnerDao ownerDao;

    private final ClinicSessionHolder clinicSessionHolder;

    private final DefaultValidator validator;

    @Autowired
    public AccountActivity(AccountService accountService,
                             ClinicUserDao clinicUserDao,
                             OwnerDao ownerDao,
                             ClinicSessionHolder clinicSessionHolder,
                             DefaultValidator validator) {
        this.accountService = accountService;
        this.clinicUserDao = clinicUserDao;
        this.ownerDao = ownerDao;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
    }

    @RequestToGet("/account/login")
    @Dispatch("account/login")
    public void loginForm(@NonNull Translet translet, String referer) {
        if (clinicSessionHolder.isAuthenticated()) {
            translet.redirect("/");
            return;
        }
        translet.setAttribute("referer", sanitizeReferer(referer));
    }

    @RequestToPost("/account/login")
    public void login(@NonNull Translet translet, String username, String password, String referer) {
        if (clinicSessionHolder.isAuthenticated()) {
            translet.redirect("/");
            return;
        }
        ClinicUser user = accountService.authenticate(username, password);
        if (user == null) {
            String safeReferer = sanitizeReferer(referer);
            if (safeReferer != null) {
                translet.redirect("/account/login", Map.of("retry", "true", "referer", safeReferer));
            } else {
                translet.redirect("/account/login", Map.of("retry", "true"));
            }
            return;
        }
        establishSession(translet, user);
        redirectAfterLogin(translet, referer);
    }

    @RequestToPost("/account/demo-login")
    public void demoLogin(@NonNull Translet translet, String username, String referer) {
        ClinicUser user = accountService.authenticateDemo(username);
        if (user == null) {
            translet.getOutputFlashMap().put("error", "Demo account is not available.");
            translet.redirect("/account/login");
            return;
        }
        establishSession(translet, user);
        translet.getOutputFlashMap().put("message",
                "Signed in as " + user.getDisplayName() + " (" + user.getRole().getLabel() + ")");
        redirectAfterLogin(translet, referer);
    }

    @Request("/account/logout")
    public void logout(@NonNull Translet translet) {
        clinicSessionHolder.expire();
        translet.redirect("/account/login", Map.of("logout", "true"));
    }

    @RequestToGet("/account/register")
    @Dispatch("account/register")
    public void registerForm(@NonNull Translet translet) {
        if (clinicSessionHolder.isAuthenticated()) {
            translet.redirect("/");
            return;
        }
        translet.setAttribute("form", new RegistrationForm());
    }

    @RequestToPost("/account/register")
    public void register(@NonNull Translet translet, @NonNull RegistrationForm form) {
        if (clinicSessionHolder.isAuthenticated()) {
            translet.redirect("/");
            return;
        }
        ValidationResult result = validator.validate(form);
        if (StringUtils.hasText(form.getUsername()) && !accountService.isUsernameAvailable(form.getUsername())) {
            result.putError("username", translet.getMessage("account.usernameTaken", "This username is already taken"));
        }
        if (result.hasErrors()) {
            HttpStatusSetter.badRequest(translet);
            translet.setAttribute("errors", result.getErrors());
            translet.setAttribute("form", form);
            translet.dispatch("account/register");
            return;
        }

        accountService.registerOwner(form);
        translet.redirect("/account/login", Map.of("created", "true"));
    }

    @RequestToGet("/account/profile")
    @Dispatch("account/profile")
    public void profileForm(@NonNull Translet translet) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        ClinicUser user = clinicUserDao.findById(session.getUserId());
        Owner owner = (user.getOwnerId() != null ? ownerDao.findById(user.getOwnerId()) : null);

        translet.setAttribute("user", user);
        translet.setAttribute("owner", owner);
        translet.setAttribute("profileForm", ProfileForm.from(user, owner));
        translet.setAttribute("passwordForm", new PasswordChangeForm());
    }

    @RequestToPost("/account/profile")
    public void updateProfile(@NonNull Translet translet, @NonNull ProfileForm form) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        ClinicUser user = accountService.getUserById(session.getUserId());
        Class<?> validationGroup = (user.getOwnerId() != null
                ? ProfileForm.OwnerProfile.class
                : jakarta.validation.groups.Default.class);

        ValidationResult result = validator.validate(form, validationGroup);
        if (result.hasErrors()) {
            HttpStatusSetter.badRequest(translet);
            Owner owner = (user.getOwnerId() != null ? ownerDao.findById(user.getOwnerId()) : null);
            translet.setAttribute("user", user);
            translet.setAttribute("owner", owner);
            translet.setAttribute("profileForm", form);
            translet.setAttribute("passwordForm", new PasswordChangeForm());
            translet.setAttribute("errors", result.getErrors());
            translet.dispatch("account/profile");
            return;
        }

        ClinicUser updated = accountService.updateProfile(user.getId(), form);
        clinicSessionHolder.save(ClinicSession.fromUser(updated));
        translet.getOutputFlashMap().put("message",
                translet.getMessage("account.profileUpdated", "Profile updated successfully."));
        translet.redirect("/account/profile");
    }

    @RequestToPost("/account/password")
    public void changePassword(@NonNull Translet translet, @NonNull PasswordChangeForm form) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        ValidationResult result = validator.validate(form);
        if (!result.hasErrors() &&
                !accountService.changePassword(session.getUserId(), form.getCurrentPassword(), form.getNewPassword())) {
            result.putError("currentPassword",
                    translet.getMessage("account.currentPasswordMismatch", "Current password does not match"));
        }
        if (result.hasErrors()) {
            HttpStatusSetter.badRequest(translet);
            ClinicUser user = clinicUserDao.findById(session.getUserId());
            Owner owner = (user.getOwnerId() != null ? ownerDao.findById(user.getOwnerId()) : null);
            translet.setAttribute("user", user);
            translet.setAttribute("owner", owner);
            translet.setAttribute("profileForm", ProfileForm.from(user, owner));
            translet.setAttribute("passwordForm", form);
            translet.setAttribute("errors", result.getErrors());
            translet.dispatch("account/profile");
            return;
        }

        translet.getOutputFlashMap().put("message",
                translet.getMessage("account.passwordUpdated", "Password changed successfully."));
        translet.redirect("/account/profile");
    }

    @Request("/my/pets")
    public void myPets(@NonNull Translet translet) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        if (session.isOwner() && session.getOwnerId() != null) {
            translet.redirect("/owners/" + session.getOwnerId());
        } else {
            translet.redirect("/owners/find");
        }
    }

    private void establishSession(@NonNull Translet translet, @NonNull ClinicUser user) {
        if (translet.hasSessionAdapter() && translet.getSessionAdapter().getId(false) != null) {
            translet.getSessionAdapter().changeSessionId();
        }
        clinicSessionHolder.save(ClinicSession.fromUser(user));
    }

    private void redirectAfterLogin(@NonNull Translet translet, String referer) {
        String safeReferer = sanitizeReferer(referer);
        if (safeReferer != null) {
            translet.redirect(safeReferer);
        } else {
            translet.redirect("/");
        }
    }

    @Nullable
    private static String sanitizeReferer(String referer) {
        if (!StringUtils.hasText(referer)) {
            return null;
        }
        String trimmed = referer.trim();
        if (trimmed.startsWith("/") && !trimmed.startsWith("//") && !trimmed.startsWith("/account/")) {
            return trimmed;
        }
        return null;
    }

}
