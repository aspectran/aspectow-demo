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
import com.aspectran.aspectow.demo.petclinic.account.ClinicAuthRequiredException;
import com.aspectran.aspectow.demo.petclinic.account.ClinicRole;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.account.ClinicUser;
import com.aspectran.aspectow.demo.petclinic.account.ClinicUserDao;
import com.aspectran.aspectow.demo.petclinic.account.PasswordEncoder;
import com.aspectran.aspectow.demo.petclinic.account.ProfileForm;
import com.aspectran.aspectow.demo.petclinic.account.RegistrationForm;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerActivity;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.owner.PetActivity;
import com.aspectran.aspectow.demo.petclinic.owner.PetGender;
import com.aspectran.aspectow.demo.petclinic.owner.Vaccination;
import com.aspectran.aspectow.demo.petclinic.owner.VaccinationActivity;
import com.aspectran.aspectow.demo.petclinic.owner.VaccinationDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetActivity;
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
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for PetClinic Phase 2 (User accounts, role-based access control,
 * extended Pet profiles, and Vaccination management).
 */
class PetclinicPhase2Test {

    private static ActivityContext context;
    private static HybridActivityContextBuilder builder;
    private static Path tempBaseDir;

    @BeforeAll
    static void setUp() throws Exception {
        clearAspectranPathProperties();
        tempBaseDir = Files.createTempDirectory("petclinic-p2-test-");
        Path configDir = Files.createDirectories(tempBaseDir.resolve("config"));

        File appDir = new File("app").getCanonicalFile();
        Files.createSymbolicLink(tempBaseDir.resolve("webapps"), appDir.toPath().resolve("webapps"));

        String jdbcUrl = "jdbc:h2:mem:petclinic_phase2_test;MODE=MariaDB;DB_CLOSE_DELAY=-1";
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

    @Test
    void testPasswordEncoderAndSeededAccounts() throws Exception {
        PasswordEncoder encoder = context.getBeanRegistry().getBean(PasswordEncoder.class);
        String encoded = encoder.encode("secret123");
        assertTrue(encoder.matches("secret123", encoded));
        assertFalse(encoder.matches("wrongpass", encoded));
        assertFalse(encoder.matches("secret123", "invalid-format"));

        AccountService accountService = context.getBeanRegistry().getBean(AccountService.class);
        ClinicUser george = inActivity(() -> accountService.authenticate("george", "petclinic"));
        assertNotNull(george);
        assertEquals(ClinicRole.OWNER, george.getRole());
        assertNotNull(george.getOwnerId());
        assertNotNull(george.getLastLoginAt());

        ClinicUser helen = inActivity(() -> accountService.authenticateDemo("helen"));
        assertNotNull(helen);
        assertEquals(ClinicRole.VET, helen.getRole());
        assertNotNull(helen.getVetId());

        ClinicUser admin = inActivity(() -> accountService.authenticateDemo("admin"));
        assertNotNull(admin);
        assertEquals(ClinicRole.ADMIN, admin.getRole());

        assertNull(inActivity(() -> accountService.authenticate("george", "wrong")));
        assertNull(inActivity(() -> accountService.authenticateDemo("non-demo-user")));
    }

    @Test
    void testOwnerRegistrationProfileAndPasswordChange() throws Exception {
        AccountService accountService = context.getBeanRegistry().getBean(AccountService.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        ClinicUserDao userDao = context.getBeanRegistry().getBean(ClinicUserDao.class);

        RegistrationForm reg = new RegistrationForm();
        reg.setUsername("alice_vet");
        reg.setPassword("pass1234");
        reg.setRepeatedPassword("pass1234");
        reg.setEmail("alice@example.com");
        reg.setFirstName("Alice");
        reg.setLastName("Wonder");
        reg.setAddress("42 Park Ave");
        reg.setCity("Madison");
        reg.setTelephone("6085559999");

        ClinicUser registered = inActivity(() -> accountService.registerOwner(reg));
        assertNotNull(registered.getId());
        assertNotNull(registered.getOwnerId());
        assertEquals(ClinicRole.OWNER, registered.getRole());
        assertFalse(inActivity(() -> accountService.isUsernameAvailable("alice_vet")));

        Owner linkedOwner = inActivity(() -> ownerDao.findById(registered.getOwnerId()));
        assertNotNull(linkedOwner);
        assertEquals("Alice", linkedOwner.getFirstName());
        assertEquals("alice@example.com", linkedOwner.getEmail());

        ProfileForm profile = new ProfileForm();
        profile.setDisplayName("Alice Updated");
        profile.setEmail("alice.new@example.com");
        profile.setFirstName("Alice");
        profile.setLastName("Updated");
        profile.setAddress("99 Oak St");
        profile.setCity("Sun Prairie");
        profile.setTelephone("6085558888");

        ClinicUser updatedUser = inActivity(() -> accountService.updateProfile(registered.getId(), profile));
        assertEquals("Alice Updated", updatedUser.getDisplayName());
        assertEquals("alice.new@example.com", updatedUser.getEmail());

        Owner updatedOwner = inActivity(() -> ownerDao.findById(registered.getOwnerId()));
        assertEquals("Updated", updatedOwner.getLastName());
        assertEquals("Sun Prairie", updatedOwner.getCity());

        assertFalse(inActivity(() -> accountService.changePassword(registered.getId(), "wrong", "newpass123")));
        assertTrue(inActivity(() -> accountService.changePassword(registered.getId(), "pass1234", "newpass123")));
        assertNotNull(inActivity(() -> accountService.authenticate("alice_vet", "newpass123")));

        // Clean up test user/owner
        inActivity(() -> {
            userDao.unlinkOwner(registered.getOwnerId());
            ownerDao.delete(updatedOwner);
            return null;
        });
    }

    @Test
    void testSessionHolderAndRoleBasedAccessControl() throws Exception {
        AccountActivity accountActivity = context.getBeanRegistry().getBean(AccountActivity.class);
        OwnerActivity ownerActivity = context.getBeanRegistry().getBean(OwnerActivity.class);
        VetActivity vetActivity = context.getBeanRegistry().getBean(VetActivity.class);
        PetActivity petActivity = context.getBeanRegistry().getBean(PetActivity.class);
        ClinicSessionHolder sessionHolder = context.getBeanRegistry().getBean(ClinicSessionHolder.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);

        TestSessionAdapter sessionAdapter = new TestSessionAdapter();

        // Calling sessionHolder outside an active Activity returns null / false safely
        assertNull(sessionHolder.get(false));
        assertFalse(sessionHolder.isAuthenticated());

        // Anonymous request does not create session or pass auth checks
        InstantActivity anonActivity = prepareTestActivity("/owners/new", sessionAdapter);
        anonActivity.perform(() -> {
            assertNull(sessionHolder.get(false));
            assertNull(sessionAdapter.getId(false));
            assertThrows(ClinicAuthRequiredException.class, sessionHolder::requireAuthenticated);
            return null;
        });

        // Demo login as OWNER george
        InstantActivity loginActivity = prepareTestActivity("/account/demo-login", sessionAdapter);
        String originalSessionId = sessionAdapter.getId();
        loginActivity.perform(() -> {
            accountActivity.demoLogin(loginActivity.getTranslet(), "george", null);
            return null;
        });
        assertNotEquals(originalSessionId, sessionAdapter.getId());

        ClinicSession georgeSession = sessionAdapter.getAttribute(ClinicSessionHolder.CLINIC_SESSION_KEY);
        assertNotNull(georgeSession);
        assertEquals("george", georgeSession.getUsername());
        assertEquals(ClinicRole.OWNER, georgeSession.getRole());

        // OWNER cannot access staff/admin actions
        InstantActivity vetNewActivity = prepareTestActivity("/vets/new", sessionAdapter);
        vetNewActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> vetActivity.initCreationForm(vetNewActivity.getTranslet()));
            return null;
        });

        InstantActivity ownerNewActivity = prepareTestActivity("/owners/new", sessionAdapter);
        ownerNewActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> ownerActivity.initCreationForm(ownerNewActivity.getTranslet()));
            return null;
        });

        InstantActivity ownerFindFormActivity = prepareTestActivity("/owners/find", sessionAdapter);
        ownerFindFormActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> ownerActivity.initFindForm(ownerFindFormActivity.getTranslet(), null));
            return null;
        });

        InstantActivity ownerSearchActivity = prepareTestActivity("/owners", sessionAdapter);
        ownerSearchActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> ownerActivity.processFindForm(ownerSearchActivity.getTranslet(), ""));
            return null;
        });

        // OWNER cannot view or edit another owner or their pet
        Owner jean = inActivity(() -> ownerDao.findByLastName("Coleman", PageQuery.of(1, 5))).getFirst();
        Pet samantha = jean.getPets().getFirst();
        InstantActivity otherOwnerActivity = prepareTestActivity("/owners/" + jean.getId(), sessionAdapter);
        otherOwnerActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> ownerActivity.showOwner(otherOwnerActivity.getTranslet(), jean.getId()));
            return null;
        });

        InstantActivity otherPetViewActivity = prepareTestActivity(
                "/owners/" + jean.getId() + "/pets/" + samantha.getId(), sessionAdapter);
        otherPetViewActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> petActivity.showPet(otherPetViewActivity.getTranslet(), jean.getId(), samantha.getId()));
            return null;
        });

        InstantActivity otherPetActivity = prepareTestActivity(
                "/owners/" + jean.getId() + "/pets/" + samantha.getId() + "/edit", sessionAdapter);
        otherPetActivity.perform(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> petActivity.initUpdateForm(otherPetActivity.getTranslet(), jean.getId(), samantha.getId()));
            return null;
        });

        // OWNER can view and edit their own owner details and pet
        Owner georgeOwner = inActivity(() -> ownerDao.findById(georgeSession.getOwnerId()));
        Pet leo = georgeOwner.getPets().getFirst();
        InstantActivity ownOwnerActivity = prepareTestActivity("/owners/" + georgeOwner.getId(), sessionAdapter);
        ownOwnerActivity.perform(() -> {
            ownerActivity.showOwner(ownOwnerActivity.getTranslet(), georgeOwner.getId());
            Owner loadedOwner = ownOwnerActivity.getTranslet().getAttribute("owner");
            assertEquals(georgeOwner.getId(), loadedOwner.getId());
            return null;
        });

        InstantActivity ownPetViewActivity = prepareTestActivity(
                "/owners/" + georgeOwner.getId() + "/pets/" + leo.getId(), sessionAdapter);
        ownPetViewActivity.perform(() -> {
            petActivity.showPet(ownPetViewActivity.getTranslet(), georgeOwner.getId(), leo.getId());
            Pet loadedPet = ownPetViewActivity.getTranslet().getAttribute("pet");
            assertEquals("Leo", loadedPet.getName());
            return null;
        });

        InstantActivity ownPetActivity = prepareTestActivity(
                "/owners/" + georgeOwner.getId() + "/pets/" + leo.getId() + "/edit", sessionAdapter);
        ownPetActivity.perform(() -> {
            petActivity.initUpdateForm(ownPetActivity.getTranslet(), georgeOwner.getId(), leo.getId());
            Pet loaded = ownPetActivity.getTranslet().getAttribute("pet");
            assertEquals("Leo", loaded.getName());
            assertEquals(PetGender.MALE, loaded.getGender());
            assertTrue(loaded.isNeutered());
            return null;
        });
    }

    @Test
    void testPetChartAndVaccinationLifecycle() throws Exception {
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        VaccinationDao vaccinationDao = context.getBeanRegistry().getBean(VaccinationDao.class);
        MedicalServiceDao serviceDao = context.getBeanRegistry().getBean(MedicalServiceDao.class);
        AccountActivity accountActivity = context.getBeanRegistry().getBean(AccountActivity.class);
        PetActivity petActivity = context.getBeanRegistry().getBean(PetActivity.class);
        VaccinationActivity vaccinationActivity = context.getBeanRegistry().getBean(VaccinationActivity.class);

        Owner george = inActivity(() -> ownerDao.findByLastName("Franklin", PageQuery.of(1, 5))).getFirst();
        Owner loadedGeorge = inActivity(() -> ownerDao.findById(george.getId()));
        Pet leo = loadedGeorge.getPets().getFirst();
        assertEquals("Domestic Shorthair", leo.getBreed());
        assertEquals(0, new BigDecimal("4.85").compareTo(leo.getWeightKg()));

        // Verify seeded vaccinations and due status
        List<Vaccination> leoVacs = inActivity(() -> vaccinationDao.findByPetId(leo.getId()));
        assertEquals(2, leoVacs.size());
        assertTrue(leoVacs.stream().anyMatch(v -> "DUE_SOON".equals(v.getDueStatus())));
        assertTrue(leoVacs.stream().anyMatch(v -> "UP_TO_DATE".equals(v.getDueStatus())));

        Owner jean = inActivity(() -> ownerDao.findByLastName("Coleman", PageQuery.of(1, 5))).getFirst();
        Owner loadedJean = inActivity(() -> ownerDao.findById(jean.getId()));
        Pet samantha = loadedJean.getPet("Samantha");
        List<Vaccination> samVacs = inActivity(() -> vaccinationDao.findByPetId(samantha.getId()));
        assertTrue(samVacs.stream().anyMatch(v -> "OVERDUE".equals(v.getDueStatus())));

        // Sign in as VET helen
        TestSessionAdapter vetSession = new TestSessionAdapter();
        InstantActivity loginActivity = prepareTestActivity("/account/demo-login", vetSession);
        loginActivity.perform(() -> {
            accountActivity.demoLogin(loginActivity.getTranslet(), "helen", null);
            return null;
        });

        // Record new vaccination via controller with auto-filled vaccineName & nextDueDate
        MedicalService rabies = inActivity(() -> serviceDao.findByCode("VAC-RAB"));
        Vaccination newVac = new Vaccination();
        newVac.setServiceId(rabies.getId());
        newVac.setAdministeredDate(LocalDate.of(2026, 12, 1));
        newVac.setLotNumber("LOT-TEST-99");

        InstantActivity vacCreateActivity = prepareTestActivity(
                "/owners/" + george.getId() + "/pets/" + leo.getId() + "/vaccinations/new", vetSession);
        vacCreateActivity.perform(() -> {
            vaccinationActivity.processCreationForm(
                    vacCreateActivity.getTranslet(), george.getId(), leo.getId(), newVac);
            return null;
        });
        assertNotNull(newVac.getId());
        assertEquals("Rabies Vaccination", newVac.getVaccineName());
        assertEquals(LocalDate.of(2026, 12, 1).plusDays(365), newVac.getNextDueDate());

        // PetActivity.showPet populates pet chart attributes
        InstantActivity petDetailActivity = prepareTestActivity(
                "/owners/" + george.getId() + "/pets/" + leo.getId(), vetSession);
        petDetailActivity.perform(() -> {
            petActivity.showPet(petDetailActivity.getTranslet(), george.getId(), leo.getId());
            List<Vaccination> vacs = petDetailActivity.getTranslet().getAttribute("vaccinations");
            assertEquals(3, vacs.size());
            return null;
        });

        // Delete the newly created vaccination
        InstantActivity vacDeleteActivity = prepareTestActivity(
                "/owners/" + george.getId() + "/pets/" + leo.getId() + "/vaccinations/" + newVac.getId() + "/delete",
                vetSession);
        vacDeleteActivity.perform(() -> {
            vaccinationActivity.deleteVaccination(
                    vacDeleteActivity.getTranslet(), george.getId(), leo.getId(), newVac.getId());
            return null;
        });
        assertEquals(2, inActivity(() -> vaccinationDao.findByPetId(leo.getId())).size());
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
