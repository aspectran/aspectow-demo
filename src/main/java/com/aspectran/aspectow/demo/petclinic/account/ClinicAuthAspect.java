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

import com.aspectran.core.component.bean.annotation.Aspect;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Before;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Joinpoint;

/**
 * Aspect that enforces authentication on protected PetClinic endpoints.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
@Aspect(id = "clinicAuthAspect", order = 1)
@Joinpoint(
        pointcut = {
                "+: /account/profile**",
                "+: /account/password**",
                "+: /my/**",
                "+: /appointments/**",
                "+: /desk/**",
                "+: /billing/**",
                "+: /admin/**",
                "+: /owners/new",
                "+: /owners/*/edit",
                "+: /owners/*/delete",
                "+: /owners/*/pets/new",
                "+: /owners/*/pets/*/edit",
                "+: /owners/*/pets/*/delete",
                "+: /owners/*/pets/*/visits/**",
                "+: /owners/*/pets/*/vaccinations/**",
                "+: /vets/new",
                "+: /vets/*/edit",
                "+: /vets/*/delete"
        }
)
public class ClinicAuthAspect {

    private final ClinicSessionHolder clinicSessionHolder;

    @Autowired
    public ClinicAuthAspect(ClinicSessionHolder clinicSessionHolder) {
        this.clinicSessionHolder = clinicSessionHolder;
    }

    @Before
    public void requireLogin() {
        clinicSessionHolder.requireAuthenticated();
    }

}
