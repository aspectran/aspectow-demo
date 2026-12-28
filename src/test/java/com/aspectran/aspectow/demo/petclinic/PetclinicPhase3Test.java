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
package com.aspectran.aspectow.demo.petclinic;

import com.aspectran.aspectow.demo.petclinic.account.AccountController;
import com.aspectran.aspectow.demo.petclinic.account.ClinicAccessDeniedException;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.appointment.Appointment;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentController;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentForm;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentService;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentStatus;
import com.aspectran.aspectow.demo.petclinic.appointment.SlotConflictException;
import com.aspectran.aspectow.demo.petclinic.appointment.TimeSlot;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.core.activity.InstantAction;
import com.aspectran.core.activity.InstantActivity;
import com.aspectran.core.activity.request.ParameterMap;
import com.aspectran.core.adapter.AbstractSessionAdapter;
import com.aspectran.core.adapter.SessionAdapter;
import com.aspectran.core.context.ActivityContext;
import com.aspectran.core.context.builder.HybridActivityContextBuilder;
import com.aspectran.core.context.config.AspectranConfig;
import com.aspectran.core.context.rule.ResponseRule;
import com.aspectran.core.context.rule.TransletRule;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.ResourceUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for PetClinic Phase 3 (Appointment scheduling, time-slot calculation,
 * conflict prevention, status workflow, and front-desk board).
 */
class PetclinicPhase3Test {

    private static ActivityContext context;
    private static HybridActivityContextBuilder builder;
    private static Path tempBaseDir;

    @BeforeAll
    static void setUp() throws Exception {
        clearAspectranPathProperties();
        tempBaseDir = Files.createTempDirectory("petclinic-p3-test-");
        Path configDir = Files.createDirectories(tempBaseDir.resolve("config"));

        File appDir = new File("app").getCanonicalFile();
        Files.createSymbolicLink(tempBaseDir.resolve("webapps"), appDir.toPath().resolve("webapps"));

        String jdbcUrl = "jdbc:h2:mem:petclinic_phase3_test;MODE=MariaDB;DB_CLOSE_DELAY=-1";
        try (Connection conn = DriverManager.getConnection(jdbcUrl, "sa", "");
             Statement stmt = conn.createStatement()) {
            stmt.execute("RUNSCRIPT FROM 'classpath:com/aspectran/aspectow/demo/petclinic/common/db/h2/petclinic-creation.sql'");
        }

        File dbProps = configDir.resolve("db-h2.properties").toFile();
        try (FileWriter writer = new FileWriter(dbProps)) {
            writer.write("driverClassName=org.h2.Driver\n");
            writer.write("jdbcUrl=" + jdbcUrl + "\n");
            writer.write("dataSource.user=sa\n");
            writer.write("dataSource.password=\n");
        }

        File configFile = ResourceUtils.getResourceAsFile(
                "com/aspectran/aspectow/demo/petclinic/petclinic-config.apon");
        AspectranConfig aspectranConfig = new AspectranConfig(configFile);

        builder = new HybridActivityContextBuilder();
        builder.setBasePath(tempBaseDir.toAbsolutePath().toString());
        builder.configure(aspectranConfig.getContextConfig());
        builder.setContextRules(new String[] {
                "classpath:com/aspectran/aspectow/demo/petclinic/petclinic-root-rules.xml",
                "classpath:com/aspectran/aspectow/demo/root/common/cdn/cdn-assets.xml"
        });
        context = builder.build();
    }

    @AfterAll
    static void tearDown() throws Exception {
        if (builder != null) {
            builder.destroy();
        }
        clearAspectranPathProperties();
        if (tempBaseDir != null && Files.exists(tempBaseDir)) {
            try (Stream<Path> walk = Files.walk(tempBaseDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
            }
        }
    }

    private static void clearAspectranPathProperties() {
        System.clearProperty("aspectran.basePath");
        System.clearProperty("aspectran.workPath");
        System.clearProperty("aspectran.tempPath");
        System.clearProperty("aspectran.commandsPath");
        System.clearProperty("aspectran.logsDir");
        System.clearProperty("aspectran.archivedLogsDir");
    }

    private static <V> V inActivity(InstantAction<V> action) throws Exception {
        InstantActivity activity = new InstantActivity(context);
        return activity.perform(action);
    }

    private static InstantActivity prepareTestActivity(String requestName, SessionAdapter sessionAdapter) throws Exception {
        TransletRule rule = new TransletRule();
        rule.setName(requestName);
        rule.touchRequestRule();
        rule.setResponseRule(new ResponseRule(true));
        InstantActivity activity = new InstantActivity(context);
        activity.setParameterMap(new ParameterMap());
        if (sessionAdapter != null) {
            activity.setSessionAdapter(sessionAdapter);
        }
        activity.prepare(rule);
        return activity;
    }

    private ClinicSession loginAs(String username, TestSessionAdapter sessionAdapter) throws Exception {
        AccountController accountController = context.getBeanRegistry().getBean(AccountController.class);
        InstantActivity loginActivity = prepareTestActivity("/account/demo-login", sessionAdapter);
        loginActivity.perform(() -> {
            accountController.demoLogin(loginActivity.getTranslet(), username, null);
            return null;
        });
        return sessionAdapter.getAttribute(ClinicSessionHolder.CLINIC_SESSION_KEY);
    }

    @Test
    void testAvailableSlotsRespectsScheduleAndBreaks() throws Exception {
        AppointmentService appointmentService = context.getBeanRegistry().getBean(AppointmentService.class);
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);

        Vet james = inActivity(() -> vetDao.findAll(PageQuery.of(1, 50))).stream()
                .filter(v -> "James".equals(v.getFirstName()) && "Carter".equals(v.getLastName()))
                .findFirst()
                .orElseThrow();

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        List<TimeSlot> mondaySlots = inActivity(() -> appointmentService.getAvailableSlots(james.getId(), nextMonday));
        assertFalse(mondaySlots.isEmpty());
        assertTrue(mondaySlots.stream().anyMatch(s -> "09:00".equals(s.getTime()) && s.isAvailable()));
        assertTrue(mondaySlots.stream().anyMatch(s -> "17:30".equals(s.getTime()) && s.isAvailable()));
        // Lunch break 12:00-13:00 must be excluded
        assertFalse(mondaySlots.stream().anyMatch(s -> "12:00".equals(s.getTime())));
        assertFalse(mondaySlots.stream().anyMatch(s -> "12:30".equals(s.getTime())));

        // Sunday has no schedule
        LocalDate nextSunday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SUNDAY));
        List<TimeSlot> sundaySlots = inActivity(() -> appointmentService.getAvailableSlots(james.getId(), nextSunday));
        assertTrue(sundaySlots.isEmpty());

        // Past date has no available slots
        List<TimeSlot> pastSlots = inActivity(
                () -> appointmentService.getAvailableSlots(james.getId(), LocalDate.now().minusDays(1)));
        assertTrue(pastSlots.isEmpty());
    }

    @Test
    void testBookingConflictPreventionAndWorkflowTransitions() throws Exception {
        AppointmentService appointmentService = context.getBeanRegistry().getBean(AppointmentService.class);
        AppointmentDao appointmentDao = context.getBeanRegistry().getBean(AppointmentDao.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);
        MedicalServiceDao serviceDao = context.getBeanRegistry().getBean(MedicalServiceDao.class);

        TestSessionAdapter georgeSessionAdapter = new TestSessionAdapter();
        ClinicSession georgeSession = loginAs("george", georgeSessionAdapter);

        TestSessionAdapter bettySessionAdapter = new TestSessionAdapter();
        ClinicSession bettySession = loginAs("betty", bettySessionAdapter);

        TestSessionAdapter helenSessionAdapter = new TestSessionAdapter();
        ClinicSession helenSession = loginAs("helen", helenSessionAdapter);

        Owner george = inActivity(() -> ownerDao.findById(georgeSession.getOwnerId()));
        Pet leo = george.getPets().getFirst();
        Owner betty = inActivity(() -> ownerDao.findById(bettySession.getOwnerId()));
        Pet basil = betty.getPets().getFirst();

        Vet james = inActivity(() -> vetDao.findAll(PageQuery.of(1, 50))).stream()
                .filter(v -> "James".equals(v.getFirstName()) && "Carter".equals(v.getLastName()))
                .findFirst()
                .orElseThrow();
        MedicalService checkup = inActivity(() -> serviceDao.findByCode("CONS-GEN"));

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        // George books 10:00 on nextMonday
        AppointmentForm form1 = new AppointmentForm();
        form1.setOwnerId(george.getId());
        form1.setPetId(leo.getId());
        form1.setVetId(james.getId());
        form1.setServiceId(checkup.getId());
        form1.setAppointmentDate(nextMonday);
        form1.setAppointmentTime("10:00");
        form1.setReason("Annual checkup and dental inspection.");

        Appointment booked = inActivity(() -> appointmentService.bookAppointment(form1, georgeSession));
        assertNotNull(booked.getId());
        assertEquals(AppointmentStatus.REQUESTED, booked.getStatus());
        assertNotNull(booked.getActiveSlotKey());

        // Slot 10:00 must now show unavailable
        List<TimeSlot> updatedSlots = inActivity(() -> appointmentService.getAvailableSlots(james.getId(), nextMonday));
        assertTrue(updatedSlots.stream().anyMatch(s -> "10:00".equals(s.getTime()) && !s.isAvailable()));

        // Betty attempting to book the exact same vet/date/time must fail with SlotConflictException
        AppointmentForm conflictingForm = new AppointmentForm();
        conflictingForm.setOwnerId(betty.getId());
        conflictingForm.setPetId(basil.getId());
        conflictingForm.setVetId(james.getId());
        conflictingForm.setAppointmentDate(nextMonday);
        conflictingForm.setAppointmentTime("10:00");
        conflictingForm.setReason("Wing check");
        inActivity(() -> {
            assertThrows(SlotConflictException.class,
                    () -> appointmentService.bookAppointment(conflictingForm, bettySession));
            return null;
        });

        // OWNER cannot confirm their own appointment
        inActivity(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> appointmentService.transitionStatus(
                            booked.getId(), AppointmentStatus.CONFIRMED, null, georgeSession));
            return null;
        });

        // Staff (helen) moves REQUESTED -> CONFIRMED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED
        Appointment confirmed = inActivity(() -> appointmentService.transitionStatus(
                booked.getId(), AppointmentStatus.CONFIRMED, "Confirmed by desk", helenSession));
        assertEquals(AppointmentStatus.CONFIRMED, confirmed.getStatus());

        Appointment checkedIn = inActivity(() -> appointmentService.transitionStatus(
                booked.getId(), AppointmentStatus.CHECKED_IN, null, helenSession));
        assertEquals(AppointmentStatus.CHECKED_IN, checkedIn.getStatus());

        Appointment completed = inActivity(() -> appointmentService.transitionStatus(
                booked.getId(), AppointmentStatus.COMPLETED, "Exam completed", helenSession));
        assertEquals(AppointmentStatus.COMPLETED, completed.getStatus());
        assertNull(completed.getActiveSlotKey());

        // Terminal state cannot transition further
        inActivity(() -> {
            assertThrows(IllegalStateException.class,
                    () -> appointmentService.transitionStatus(
                            booked.getId(), AppointmentStatus.CANCELLED, null, helenSession));
            return null;
        });

        // Cancellation releases the slot for re-booking
        AppointmentForm form2 = new AppointmentForm();
        form2.setOwnerId(george.getId());
        form2.setPetId(leo.getId());
        form2.setVetId(james.getId());
        form2.setAppointmentDate(nextMonday);
        form2.setAppointmentTime("10:30");
        form2.setReason("Follow-up");

        Appointment slot2 = inActivity(() -> appointmentService.bookAppointment(form2, georgeSession));
        assertNotNull(slot2.getActiveSlotKey());

        // Betty cannot cancel George's appointment
        inActivity(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> appointmentService.transitionStatus(
                            slot2.getId(), AppointmentStatus.CANCELLED, null, bettySession));
            return null;
        });

        // George cancels his own appointment -> slot becomes free again
        Appointment cancelled = inActivity(() -> appointmentService.transitionStatus(
                slot2.getId(), AppointmentStatus.CANCELLED, null, georgeSession));
        assertEquals(AppointmentStatus.CANCELLED, cancelled.getStatus());
        assertNull(cancelled.getActiveSlotKey());

        // Betty can now book 10:30!
        AppointmentForm form3 = new AppointmentForm();
        form3.setOwnerId(betty.getId());
        form3.setPetId(basil.getId());
        form3.setVetId(james.getId());
        form3.setAppointmentDate(nextMonday);
        form3.setAppointmentTime("10:30");
        form3.setReason("Beak trim");

        Appointment rebooked = inActivity(() -> appointmentService.bookAppointment(form3, bettySession));
        assertEquals(AppointmentStatus.REQUESTED, rebooked.getStatus());
        assertNotNull(inActivity(() -> appointmentDao.findById(rebooked.getId())));
    }

    @Test
    void testAppointmentControllerAndDeskBoard() throws Exception {
        AppointmentController controller = context.getBeanRegistry().getBean(AppointmentController.class);
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);

        Vet james = inActivity(() -> vetDao.findAll(PageQuery.of(1, 50))).stream()
                .filter(v -> "James".equals(v.getFirstName()) && "Carter".equals(v.getLastName()))
                .findFirst()
                .orElseThrow();

        // Available slots API
        LocalDate nextTuesday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.TUESDAY));
        Map<String, Object> slotResponse = inActivity(
                () -> controller.availableSlots(james.getId(), nextTuesday.toString()));
        @SuppressWarnings("unchecked")
        List<TimeSlot> slots = (List<TimeSlot>) slotResponse.get("slots");
        assertNotNull(slots);
        assertFalse(slots.isEmpty());

        // Owner listMyAppointments
        TestSessionAdapter georgeSessionAdapter = new TestSessionAdapter();
        loginAs("george", georgeSessionAdapter);
        InstantActivity ownerListActivity = prepareTestActivity("/appointments", georgeSessionAdapter);
        ownerListActivity.perform(() -> {
            controller.listMyAppointments(ownerListActivity.getTranslet(), null);
            List<Appointment> myAppts = ownerListActivity.getTranslet().getAttribute("appointments");
            assertNotNull(myAppts);
            assertTrue(myAppts.size() >= 3);
            return null;
        });

        // Staff desk board
        TestSessionAdapter helenSessionAdapter = new TestSessionAdapter();
        loginAs("helen", helenSessionAdapter);
        InstantActivity deskActivity = prepareTestActivity("/desk/appointments", helenSessionAdapter);
        deskActivity.perform(() -> {
            controller.deskAppointments(deskActivity.getTranslet(), null, null, null, null);
            Long todayTotal = deskActivity.getTranslet().getAttribute("todayTotal");
            assertNotNull(todayTotal);
            assertEquals(4L, todayTotal);
            List<Appointment> deskList = deskActivity.getTranslet().getAttribute("appointments");
            assertNotNull(deskList);
            assertEquals(4, deskList.size());
            return null;
        });
    }

    private static class TestSessionAdapter extends AbstractSessionAdapter {

        private final Map<String, Object> attributes = new HashMap<>();
        private String id;
        private boolean valid = true;
        private boolean isNew = true;

        TestSessionAdapter() {
            super(new Object());
        }

        private String ensureId() {
            if (id == null) {
                id = UUID.randomUUID().toString();
            }
            return id;
        }

        @Override
        public String getId() {
            return ensureId();
        }

        @Override
        public String getId(boolean create) {
            return create ? ensureId() : id;
        }

        @Override
        public long getCreationTime() {
            return 0;
        }

        @Override
        public long getLastAccessedTime() {
            return 0;
        }

        @Override
        public void setMaxInactiveInterval(int interval) {
        }

        @Override
        public int getMaxInactiveInterval() {
            return 1800;
        }

        @Override
        public Enumeration<String> getAttributeNames() {
            return Collections.enumeration(attributes.keySet());
        }

        @Override
        public Set<String> getAttributeNameSet() {
            return Set.copyOf(attributes.keySet());
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getAttribute(String name) {
            return (T) attributes.get(name);
        }

        @Override
        public void setAttribute(String name, Object value) {
            ensureId();
            isNew = false;
            attributes.put(name, value);
        }

        @Override
        public void removeAttribute(String name) {
            attributes.remove(name);
        }

        @Override
        public void invalidate() {
            attributes.clear();
            id = null;
            valid = false;
        }

        @Override
        public boolean isValid() {
            return valid;
        }

        @Override
        public boolean isNew() {
            return isNew;
        }

        @Override
        public String changeSessionId() {
            id = UUID.randomUUID().toString();
            return id;
        }

    }

}
