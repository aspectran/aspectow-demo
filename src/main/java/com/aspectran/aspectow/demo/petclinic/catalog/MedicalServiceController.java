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
package com.aspectran.aspectow.demo.petclinic.catalog;

import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.Request;
import com.aspectran.jpa.repository.PageQuery;
import org.jspecify.annotations.NonNull;

import java.util.List;

/**
 * Controller for displaying the clinic's standardized medical services and fee catalog.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class MedicalServiceController {

    private final MedicalServiceDao medicalServiceDao;

    private final VetDao vetDao;

    @Autowired
    public MedicalServiceController(MedicalServiceDao medicalServiceDao, VetDao vetDao) {
        this.medicalServiceDao = medicalServiceDao;
        this.vetDao = vetDao;
    }

    @Request("/services")
    @Dispatch("services/serviceList")
    public void serviceList(@NonNull Translet translet, String category, Integer specialtyId, String keyword) {
        MedicalServiceCategory selectedCategory = MedicalServiceCategory.parse(category);
        PageQuery pageQuery = PageQuery.of(translet, 10);
        List<MedicalService> listServices = medicalServiceDao.findAll(
                pageQuery, selectedCategory, specialtyId, keyword, true);

        if (listServices.isEmpty() && pageQuery.getNumber() > 1) {
            int lastPage = pageQuery.getTotalPages() > 0 ? pageQuery.getTotalPages() : pageQuery.getNumber() - 1;
            pageQuery = PageQuery.of(lastPage, pageQuery.getSize());
            listServices = medicalServiceDao.findAll(
                    pageQuery, selectedCategory, specialtyId, keyword, true);
        }

        translet.setAttribute("listServices", listServices);
        translet.setAttribute("pageInfo", pageQuery);
        translet.setAttribute("categories", MedicalServiceCategory.values());
        translet.setAttribute("specialties", vetDao.findSpecialties());
        translet.setAttribute("selectedCategory", selectedCategory);
        translet.setAttribute("selectedSpecialtyId", specialtyId);
        translet.setAttribute("keyword", keyword);
    }

}
