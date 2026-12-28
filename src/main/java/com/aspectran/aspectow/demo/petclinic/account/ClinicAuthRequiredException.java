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

import java.io.Serial;

/**
 * Exception thrown when an unauthenticated visitor attempts to access a protected resource.
 *
 * <p>Created: 2026-12-28</p>
 */
public class ClinicAuthRequiredException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 2918471029384710291L;

    public ClinicAuthRequiredException() {
        super("Authentication is required to access this resource.");
    }

}
