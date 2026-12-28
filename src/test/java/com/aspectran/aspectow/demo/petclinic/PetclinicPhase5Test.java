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

import com.aspectran.aspectow.demo.petclinic.account.AccountActivity;
import com.aspectran.aspectow.demo.petclinic.account.AccountService;
import com.aspectran.aspectow.demo.petclinic.account.ClinicAccessDeniedException;
import com.aspectran.aspectow.demo.petclinic.account.RegistrationForm;
import com.aspectran.aspectow.demo.petclinic.appointment.Appointment;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentService;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerService;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.owner.PetType;
import com.aspectran.aspectow.demo.petclinic.owner.Vaccination;
import com.aspectran.aspectow.demo.petclinic.system.AdminCodeActivity;
import com.aspectran.aspectow.demo.petclinic.system.WelcomeActivity;
import com.aspectran.aspectow.demo.petclinic.vet.Specialty;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetSchedule;
import com.aspectran.aspectow.demo.petclinic.vet.VetScheduleDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetService;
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
import com.aspectran.jpa.tx.JpaTransactionalInterceptor;
import com.aspectran.utils.ResourceUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for PetClinic Phase 5 (Role-based dashboard, Admin master codes &amp;
 * schedule management, RBAC enforcement, and i18n message completeness).
 */
class PetclinicPhase5Test {

    private static ActivityContext context;
    private static HybridActivityContextBuilder builder;
    private static Path tempBaseDir;

    @BeforeAll
    static void setUp() throws Exception {
        clearAspectranPathProperties();
        tempBaseDir = Files.createTempDirectory("petclinic-p5-test-");
        Path configDir = Files.createDirectories(tempBaseDir.resolve("config"));

        File appDir = new File("app").getCanonicalFile();
        Files.createSymbolicLink(tempBaseDir.resolve("webapps"), appDir.toPath().resolve("webapps"));

        String jdbcUrl = "jdbc:h2:mem:petclinic_phase5_test;MODE=MariaDB;DB_CLOSE_DELAY=-1";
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

    private void loginAs(String username, TestSessionAdapter sessionAdapter) throws Exception {
        AccountActivity accountActivity = context.getBeanRegistry().getBean(AccountActivity.class);
        InstantActivity loginActivity = prepareTestActivity("/account/demo-login", sessionAdapter);
        loginActivity.perform(() -> {
            accountActivity.demoLogin(loginActivity.getTranslet(), username, null);
            return null;
        });
    }

    @Test
    void testRoleBasedWelcomeDashboardWidgets() throws Exception {
        WelcomeActivity welcomeActivity = context.getBeanRegistry().getBean(WelcomeActivity.class);

        // Anonymous request shows KPIs without creating HTTP session
        TestSessionAdapter anonSession = new TestSessionAdapter();
        InstantActivity anonActivity = prepareTestActivity("/", anonSession);
        anonActivity.perform(() -> {
            welcomeActivity.welcome(anonActivity.getTranslet());
            assertEquals(10L, anonActivity.getTranslet().<Long>getAttribute("ownerCount"));
            assertEquals(13L, anonActivity.getTranslet().<Long>getAttribute("petCount"));
            assertEquals(6L, anonActivity.getTranslet().<Long>getAttribute("vetCount"));
            assertEquals(15L, anonActivity.getTranslet().<Long>getAttribute("serviceCount"));
            List<Vet> vets = anonActivity.getTranslet().getAttribute("featuredVets");
            assertNotNull(vets);
            assertEquals(6, vets.size());
            assertNull(anonSession.getId(false));
            return null;
        });

        // OWNER (george) dashboard populates pets, appointments, unpaid invoices, and vaccination alerts
        TestSessionAdapter georgeSession = new TestSessionAdapter();
        loginAs("george", georgeSession);
        InstantActivity ownerActivity = prepareTestActivity("/", georgeSession);
        ownerActivity.perform(() -> {
            welcomeActivity.welcome(ownerActivity.getTranslet());
            Owner myOwner = ownerActivity.getTranslet().getAttribute("myOwner");
            assertNotNull(myOwner);
            assertEquals("George", myOwner.getFirstName());
            List<Pet> myPets = ownerActivity.getTranslet().getAttribute("myPets");
            assertFalse(myPets.isEmpty());
            List<Appointment> appts = ownerActivity.getTranslet().getAttribute("upcomingAppointments");
            assertFalse(appts.isEmpty());
            List<Invoice> unpaid = ownerActivity.getTranslet().getAttribute("unpaidInvoices");
            assertFalse(unpaid.isEmpty());
            List<Vaccination> alerts = ownerActivity.getTranslet().getAttribute("upcomingVaccinations");
            assertFalse(alerts.isEmpty());
            return null;
        });

        // ADMIN (staff) dashboard populates today's clinic desk timeline & billing summary
        TestSessionAdapter adminSession = new TestSessionAdapter();
        loginAs("admin", adminSession);
        InstantActivity staffActivity = prepareTestActivity("/", adminSession);
        staffActivity.perform(() -> {
            welcomeActivity.welcome(staffActivity.getTranslet());
            long todayTotal = staffActivity.getTranslet().<Long>getAttribute("todayTotal");
            long todayRequested = staffActivity.getTranslet().<Long>getAttribute("todayRequested");
            long todayConfirmed = staffActivity.getTranslet().<Long>getAttribute("todayConfirmed");
            long todayCheckedIn = staffActivity.getTranslet().<Long>getAttribute("todayCheckedIn");
            long todayInProgress = staffActivity.getTranslet().<Long>getAttribute("todayInProgress");
            long todayCompleted = staffActivity.getTranslet().<Long>getAttribute("todayCompleted");
            assertEquals(4L, todayTotal);
            assertEquals(todayTotal, todayRequested + todayConfirmed + todayCheckedIn + todayInProgress + todayCompleted);
            List<Appointment> todayAppts = staffActivity.getTranslet().getAttribute("todayAppointments");
            assertEquals(4, todayAppts.size());
            assertNotNull(staffActivity.getTranslet().getAttribute("unpaidInvoiceCount"));
            assertNotNull(staffActivity.getTranslet().getAttribute("partialInvoiceCount"));
            return null;
        });
    }

    @Test
    void testAdminMasterCodesAndScheduleManagement() throws Exception {
        AdminCodeActivity adminActivity = context.getBeanRegistry().getBean(AdminCodeActivity.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);
        MedicalServiceDao serviceDao = context.getBeanRegistry().getBean(MedicalServiceDao.class);
        VetScheduleDao scheduleDao = context.getBeanRegistry().getBean(VetScheduleDao.class);

        // Non-admin (helen VET) is denied access to /admin/codes
        TestSessionAdapter helenSession = new TestSessionAdapter();
        loginAs("helen", helenSession);
        InstantActivity deniedActivity = prepareTestActivity("/admin/codes", helenSession);
        deniedActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> adminActivity.showCodes(deniedActivity.getTranslet(), "services"));
            return null;
        });

        TestSessionAdapter adminSession = new TestSessionAdapter();
        loginAs("admin", adminSession);

        // Create and delete unused PetType
        InstantActivity addTypeActivity = prepareTestActivity("/admin/codes/pet-types", adminSession);
        addTypeActivity.perform(() -> {
            adminActivity.savePetType(addTypeActivity.getTranslet(), null, "rabbit");
            return null;
        });
        PetType rabbit = inActivity(ownerDao::findPetTypes).stream()
                .filter(t -> "rabbit".equals(t.getName()))
                .findFirst()
                .orElseThrow();

        InstantActivity delTypeActivity = prepareTestActivity("/admin/codes/pet-types/" + rabbit.getId() + "/delete", adminSession);
        delTypeActivity.perform(() -> {
            adminActivity.deletePetType(delTypeActivity.getTranslet(), rabbit.getId());
            return null;
        });
        assertFalse(inActivity(ownerDao::findPetTypes).stream().anyMatch(t -> "rabbit".equals(t.getName())));

        // Deleting referenced PetType (cat) must be blocked safely
        PetType cat = inActivity(ownerDao::findPetTypes).stream()
                .filter(t -> "cat".equals(t.getName()))
                .findFirst()
                .orElseThrow();
        InstantActivity delCatActivity = prepareTestActivity("/admin/codes/pet-types/" + cat.getId() + "/delete", adminSession);
        delCatActivity.perform(() -> {
            adminActivity.deletePetType(delCatActivity.getTranslet(), cat.getId());
            assertNotNull(delCatActivity.getTranslet().getOutputFlashMap().get("error"));
            return null;
        });
        assertNotNull(inActivity(() -> ownerDao.findPetTypeById(cat.getId())));

        // Create & delete unused Specialty
        InstantActivity addSpecActivity = prepareTestActivity("/admin/codes/specialties", adminSession);
        addSpecActivity.perform(() -> {
            adminActivity.saveSpecialty(addSpecActivity.getTranslet(), null, "cardiology");
            return null;
        });
        Specialty cardio = inActivity(vetDao::findSpecialties).stream()
                .filter(s -> "cardiology".equals(s.getName()))
                .findFirst()
                .orElseThrow();

        InstantActivity delSpecActivity = prepareTestActivity("/admin/codes/specialties/" + cardio.getId() + "/delete", adminSession);
        delSpecActivity.perform(() -> {
            adminActivity.deleteSpecialty(delSpecActivity.getTranslet(), cardio.getId());
            return null;
        });
        assertFalse(inActivity(vetDao::findSpecialties).stream().anyMatch(s -> "cardiology".equals(s.getName())));

        // Create & toggle MedicalService
        InstantActivity addSvcActivity = prepareTestActivity("/admin/codes/services", adminSession);
        addSvcActivity.perform(() -> {
            adminActivity.saveMedicalService(addSvcActivity.getTranslet(),
                    null, "DIAG-ECHO", "Echocardiogram", "DIAGNOSTIC", null,
                    new BigDecimal("195.00"), 45, null, "Cardiac ultrasound imaging", true);
            return null;
        });
        MedicalService echo = inActivity(() -> serviceDao.findByCode("DIAG-ECHO"));
        assertNotNull(echo);
        assertTrue(echo.isActive());

        InstantActivity toggleSvcActivity = prepareTestActivity("/admin/codes/services/" + echo.getId() + "/toggle", adminSession);
        toggleSvcActivity.perform(() -> {
            adminActivity.toggleMedicalService(toggleSvcActivity.getTranslet(), echo.getId());
            return null;
        });
        assertFalse(inActivity(() -> serviceDao.findByCode("DIAG-ECHO")).isActive());

        // Upsert & toggle VetSchedule for Helen on Sunday (dayOfWeek = 7)
        Vet helen = inActivity(() -> vetDao.findAll(PageQuery.of(1, 50))).stream()
                .filter(v -> "Helen".equals(v.getFirstName()))
                .findFirst()
                .orElseThrow();
        InstantActivity upsertSchedActivity = prepareTestActivity("/admin/codes/schedules", adminSession);
        upsertSchedActivity.perform(() -> {
            adminActivity.saveVetSchedule(upsertSchedActivity.getTranslet(),
                    helen.getId(), 7, "10:00", "14:00", null, null, 30, true);
            return null;
        });
        VetSchedule sunday = inActivity(() -> scheduleDao.findByVetIdAndDayOfWeek(helen.getId(), 7));
        assertNotNull(sunday);
        assertTrue(sunday.isAvailable());

        InstantActivity toggleSchedActivity = prepareTestActivity("/admin/codes/schedules/" + sunday.getId() + "/toggle", adminSession);
        toggleSchedActivity.perform(() -> {
            adminActivity.toggleVetSchedule(toggleSchedActivity.getTranslet(), sunday.getId());
            return null;
        });
        assertFalse(inActivity(() -> scheduleDao.findByVetIdAndDayOfWeek(helen.getId(), 7)).isAvailable());
    }

    @Test
    void testMultilingualMessagesComplete() {
        List<String> keys = List.of(
                "nav.home",
                "nav.billing",
                "nav.admin",
                "dashboard.hero.title",
                "admin.codes.title",
                "appointment.status.confirmed",
                "visit.type.checkup",
                "invoice.status.paid",
                "payment.method.card"
        );
        for (String key : keys) {
            String en = context.getMessageSource().getMessage(key, Locale.ENGLISH);
            String ko = context.getMessageSource().getMessage(key, Locale.KOREAN);
            assertNotNull(en, "Missing EN key: " + key);
            assertNotNull(ko, "Missing KO key: " + key);
            assertFalse(en.isBlank());
            assertFalse(ko.isBlank());
            assertNotEquals(en, ko, "Expected localized KO translation distinct from EN for: " + key);
        }
    }

    @Test
    void testServiceTransactionalBoundariesAndRollback() throws Exception {
        assertTrue(context.getBeanMethodInterceptors().stream()
                .anyMatch(JpaTransactionalInterceptor.class::isInstance));

        AccountService accountService = context.getBeanRegistry().getBean(AccountService.class);
        AppointmentService appointmentService = context.getBeanRegistry().getBean(AppointmentService.class);
        OwnerService ownerService = context.getBeanRegistry().getBean(OwnerService.class);
        VetService vetService = context.getBeanRegistry().getBean(VetService.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);

        // Execute @Transactional(readOnly = true) directly without an outer Activity
        assertFalse(accountService.isUsernameAvailable("george"));
        assertTrue(appointmentService.getAvailableSlots(1, java.time.LocalDate.now().plusDays(1)) != null);

        // Failed registration on duplicate username must roll back the newly inserted Owner atomically
        long ownerCountBefore = inActivity(ownerDao::count);
        RegistrationForm dupReg = new RegistrationForm();
        dupReg.setUsername("george");
        dupReg.setPassword("pass1234");
        dupReg.setRepeatedPassword("pass1234");
        dupReg.setEmail("dup@example.com");
        dupReg.setFirstName("Dup");
        dupReg.setLastName("User");
        dupReg.setAddress("1 Main St");
        dupReg.setCity("Madison");
        dupReg.setTelephone("6085550000");

        assertThrows(RuntimeException.class, () -> accountService.registerOwner(dupReg));
        assertEquals(ownerCountBefore, inActivity(ownerDao::count));

        // Verify OwnerService.deleteOwner and VetService.deleteVet work inside standalone @Transactional
        RegistrationForm tempReg = new RegistrationForm();
        tempReg.setUsername("temp_tx_owner");
        tempReg.setPassword("pass1234");
        tempReg.setRepeatedPassword("pass1234");
        tempReg.setEmail("temptx@example.com");
        tempReg.setFirstName("Temp");
        tempReg.setLastName("TxOwner");
        tempReg.setAddress("2 Main St");
        tempReg.setCity("Madison");
        tempReg.setTelephone("6085551111");
        var tempUser = accountService.registerOwner(tempReg);
        assertTrue(ownerService.deleteOwner(tempUser.getOwnerId()));
        assertNull(inActivity(() -> ownerDao.findById(tempUser.getOwnerId())));

        Vet tempVet = new Vet();
        tempVet.setFirstName("Temp");
        tempVet.setLastName("TxVet");
        inActivity(() -> {
            vetDao.save(tempVet);
            return null;
        });
        assertNotNull(tempVet.getId());
        vetService.deleteVet(tempVet.getId());
        assertNull(inActivity(() -> vetDao.findById(tempVet.getId())));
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
