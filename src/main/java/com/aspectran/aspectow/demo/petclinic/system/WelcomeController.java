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
package com.aspectran.aspectow.demo.petclinic.system;

import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.appointment.Appointment;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentStatus;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceStatus;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.owner.Vaccination;
import com.aspectran.aspectow.demo.petclinic.owner.VaccinationDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.Request;
import com.aspectran.jpa.repository.PageQuery;
import org.jspecify.annotations.NonNull;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Home dashboard controller displaying hospital-wide KPIs alongside role-specific
 * widgets for pet owners, veterinarians, and clinic administrators.
 */
@Component
public class WelcomeController {

    private final OwnerDao ownerDao;
    private final VetDao vetDao;
    private final MedicalServiceDao medicalServiceDao;
    private final AppointmentDao appointmentDao;
    private final VaccinationDao vaccinationDao;
    private final InvoiceDao invoiceDao;
    private final ClinicSessionHolder clinicSessionHolder;

    @Autowired
    public WelcomeController(OwnerDao ownerDao,
                             VetDao vetDao,
                             MedicalServiceDao medicalServiceDao,
                             AppointmentDao appointmentDao,
                             VaccinationDao vaccinationDao,
                             InvoiceDao invoiceDao,
                             ClinicSessionHolder clinicSessionHolder) {
        this.ownerDao = ownerDao;
        this.vetDao = vetDao;
        this.medicalServiceDao = medicalServiceDao;
        this.appointmentDao = appointmentDao;
        this.vaccinationDao = vaccinationDao;
        this.invoiceDao = invoiceDao;
        this.clinicSessionHolder = clinicSessionHolder;
    }

    @Request("/")
    @Dispatch("welcome")
    public void welcome(@NonNull Translet translet) {
        translet.setAttribute("ownerCount", ownerDao.count());
        translet.setAttribute("petCount", ownerDao.countPets());
        translet.setAttribute("vetCount", vetDao.count());
        translet.setAttribute("serviceCount", medicalServiceDao.countActive());
        translet.setAttribute("featuredVets", vetDao.findAll(PageQuery.of(1, 6)));

        ClinicSession session = clinicSessionHolder.get(false);
        if (session == null || !session.isAuthenticated()) {
            return;
        }

        LocalDate today = LocalDate.now();
        translet.setAttribute("today", today);

        if (session.isOwner() && session.getOwnerId() != null) {
            Owner myOwner = ownerDao.findById(session.getOwnerId());
            List<Pet> myPets = (myOwner != null ? myOwner.getPets() : Collections.emptyList());
            List<Integer> petIds = myPets.stream().map(Pet::getId).toList();
            List<Appointment> upcomingAppointments = appointmentDao.findUpcomingByOwnerId(
                    session.getOwnerId(), today, 5);
            List<Invoice> unpaidInvoices = invoiceDao.findUnpaidByOwnerId(session.getOwnerId(), 5);
            List<Vaccination> upcomingVaccinations = petIds.isEmpty()
                    ? Collections.emptyList()
                    : vaccinationDao.findUpcomingByPetIds(petIds, today.plusDays(30));

            translet.setAttribute("myOwner", myOwner);
            translet.setAttribute("myPets", myPets);
            translet.setAttribute("upcomingAppointments", upcomingAppointments);
            translet.setAttribute("unpaidInvoices", unpaidInvoices);
            translet.setAttribute("upcomingVaccinations", upcomingVaccinations);
        } else if (session.isStaff()) {
            Map<AppointmentStatus, Long> apptCounts = appointmentDao.countGroupByStatus(today);
            long todayTotal = apptCounts.values().stream().mapToLong(Long::longValue).sum();
            translet.setAttribute("todayTotal", todayTotal);
            translet.setAttribute("todayRequested", apptCounts.getOrDefault(AppointmentStatus.REQUESTED, 0L));
            translet.setAttribute("todayConfirmed", apptCounts.getOrDefault(AppointmentStatus.CONFIRMED, 0L));
            translet.setAttribute("todayCheckedIn", apptCounts.getOrDefault(AppointmentStatus.CHECKED_IN, 0L));
            translet.setAttribute("todayInProgress", apptCounts.getOrDefault(AppointmentStatus.IN_PROGRESS, 0L));
            translet.setAttribute("todayCompleted", apptCounts.getOrDefault(AppointmentStatus.COMPLETED, 0L));
            translet.setAttribute("todayAppointments",
                    appointmentDao.findForDesk(PageQuery.of(1, 8), today, null, null, null));

            Map<InvoiceStatus, Long> invoiceCounts = invoiceDao.countGroupByStatus();
            translet.setAttribute("unpaidInvoiceCount", invoiceCounts.getOrDefault(InvoiceStatus.UNPAID, 0L));
            translet.setAttribute("partialInvoiceCount", invoiceCounts.getOrDefault(InvoiceStatus.PARTIAL, 0L));
            translet.setAttribute("recentUnpaidInvoices",
                    invoiceDao.findAll(PageQuery.of(1, 5), InvoiceStatus.UNPAID, null, null, null));
        }
    }

}
