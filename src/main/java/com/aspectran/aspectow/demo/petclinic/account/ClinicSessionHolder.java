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

import com.aspectran.core.activity.Activity;
import com.aspectran.core.activity.InstantActivitySupport;
import com.aspectran.core.adapter.SessionAdapter;
import com.aspectran.core.component.bean.annotation.Bean;
import com.aspectran.core.component.bean.annotation.Component;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Manages {@link ClinicSession} storage and access control helpers without
 * prematurely creating HTTP sessions for anonymous visitors.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
@Bean("clinicSessionHolder")
public class ClinicSessionHolder extends InstantActivitySupport {

    public static final String CLINIC_SESSION_KEY = "clinicSession";

    private static final int LOCK_STRIPES = 64;

    private final Object[] sessionLocks = createSessionLocks();

    public ClinicSession get() {
        return get(true);
    }

    public ClinicSession get(boolean create) {
        Activity activity = getActivityContext().getCurrentActivity();
        if (activity == null || !activity.hasSessionAdapter()) {
            return null;
        }
        SessionAdapter sessionAdapter = activity.getSessionAdapter();
        if (!create && sessionAdapter.getId(false) == null) {
            return null;
        }
        try {
            ClinicSession session = sessionAdapter.getAttribute(CLINIC_SESSION_KEY);
            if (session == null && create) {
                String sessionId = sessionAdapter.getId();
                if (sessionId != null) {
                    synchronized (getSessionLock(sessionId)) {
                        session = sessionAdapter.getAttribute(CLINIC_SESSION_KEY);
                        if (session == null) {
                            session = new ClinicSession();
                            sessionAdapter.setAttribute(CLINIC_SESSION_KEY, session);
                        }
                    }
                } else {
                    session = new ClinicSession();
                    sessionAdapter.setAttribute(CLINIC_SESSION_KEY, session);
                }
            }
            return session;
        } catch (ClassCastException e) {
            if (create) {
                ClinicSession session = new ClinicSession();
                sessionAdapter.setAttribute(CLINIC_SESSION_KEY, session);
                return session;
            } else {
                expire();
                return null;
            }
        }
    }

    public void save(ClinicSession clinicSession) {
        SessionAdapter sessionAdapter = getSessionAdapter();
        if (sessionAdapter != null) {
            sessionAdapter.setAttribute(CLINIC_SESSION_KEY, clinicSession);
        }
    }

    public void expire() {
        if (getActivityContext().hasCurrentActivity()) {
            Activity activity = getActivityContext().getCurrentActivity();
            if (activity.hasSessionAdapter()) {
                SessionAdapter sessionAdapter = activity.getSessionAdapter();
                if (sessionAdapter.getId(false) != null) {
                    sessionAdapter.invalidate();
                }
            }
        }
    }

    public boolean isAuthenticated() {
        ClinicSession session = get(false);
        return (session != null && session.isAuthenticated());
    }

    public ClinicSession requireAuthenticated() {
        ClinicSession session = get(false);
        if (session == null || !session.isAuthenticated()) {
            throw new ClinicAuthRequiredException();
        }
        return session;
    }

    public ClinicSession requireStaff() {
        ClinicSession session = requireAuthenticated();
        if (!session.isStaff()) {
            throw new ClinicAccessDeniedException("Staff privileges are required to perform this action.");
        }
        return session;
    }

    public ClinicSession requireAdmin() {
        ClinicSession session = requireAuthenticated();
        if (!session.isAdmin()) {
            throw new ClinicAccessDeniedException("Administrator privileges are required to perform this action.");
        }
        return session;
    }

    public ClinicSession assertOwnerAccess(Integer ownerId) {
        ClinicSession session = requireAuthenticated();
        if (!session.canAccessOwner(ownerId)) {
            throw new ClinicAccessDeniedException("You do not have permission to access this owner's records.");
        }
        return session;
    }

    private @Nullable SessionAdapter getSessionAdapter() {
        if (getActivityContext().hasCurrentActivity()) {
            Activity activity = getActivityContext().getCurrentActivity();
            return activity.hasSessionAdapter() ? activity.getSessionAdapter() : null;
        }
        return null;
    }

    private static Object @NonNull [] createSessionLocks() {
        Object[] locks = new Object[LOCK_STRIPES];
        for (int i = 0; i < LOCK_STRIPES; i++) {
            locks[i] = new Object();
        }
        return locks;
    }

    @NonNull
    private Object getSessionLock(@NonNull String sessionId) {
        return sessionLocks[(sessionId.hashCode() & 0x7fffffff) % LOCK_STRIPES];
    }

}
