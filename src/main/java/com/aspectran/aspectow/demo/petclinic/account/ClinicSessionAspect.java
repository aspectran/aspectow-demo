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

import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Aspect;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Before;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.ExceptionThrown;
import com.aspectran.core.component.bean.annotation.Joinpoint;
import com.aspectran.core.context.rule.type.MethodType;
import com.aspectran.web.support.http.HttpStatusSetter;
import org.jspecify.annotations.NonNull;

import java.util.Map;

import static com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder.CLINIC_SESSION_KEY;

/**
 * Global aspect that binds the current {@link ClinicSession} to view attributes
 * without creating an HTTP session for anonymous visitors, and translates
 * authentication/authorization exceptions into redirects or HTTP 403 responses.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
@Aspect(id = "clinicSessionAspect", order = 0)
@Joinpoint(
        pointcut = {
                "+: /**"
        }
)
public class ClinicSessionAspect {

    private final ClinicSessionHolder clinicSessionHolder;

    @Autowired
    public ClinicSessionAspect(ClinicSessionHolder clinicSessionHolder) {
        this.clinicSessionHolder = clinicSessionHolder;
    }

    @Before
    public void bindSession(@NonNull Translet translet) {
        ClinicSession session = clinicSessionHolder.get(false);
        if (session != null && session.isAuthenticated()) {
            translet.setAttribute(CLINIC_SESSION_KEY, session);
        }
    }

    @ExceptionThrown(ClinicAuthRequiredException.class)
    public void handleAuthRequired(@NonNull Translet translet) {
        String requestName = translet.getRequestName();
        if (translet.getRequestMethod() == MethodType.POST ||
                (requestName != null && requestName.endsWith("/delete"))) {
            translet.redirect("/account/login");
        } else if (requestName != null && !requestName.startsWith("/account/")) {
            translet.redirect("/account/login", Map.of("referer", requestName));
        } else {
            translet.redirect("/account/login");
        }
    }

    @ExceptionThrown(ClinicAccessDeniedException.class)
    @Dispatch("error")
    public void handleAccessDenied(@NonNull Translet translet) {
        HttpStatusSetter.forbidden(translet);
        Throwable cause = translet.getRaisedException();
        translet.setAttribute("errorTitle", "Access Denied (403)");
        translet.setAttribute("message", cause != null ? cause.getMessage() : "Access denied.");
    }

}
