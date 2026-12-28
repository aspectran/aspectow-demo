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
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceActivity;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceCategory;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerActivity;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.vet.Specialty;
import com.aspectran.aspectow.demo.petclinic.vet.Vet;
import com.aspectran.aspectow.demo.petclinic.vet.VetActivity;
import com.aspectran.aspectow.demo.petclinic.vet.VetDao;
import com.aspectran.aspectow.demo.petclinic.vet.VetSchedule;
import com.aspectran.aspectow.demo.petclinic.vet.VetScheduleDao;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for PetClinic Phase 1 (JPA lazy fetch optimization,
 * Querydsl 2-stage paging, H2 schema/dataload, MedicalService, and VetSchedule).
 */
class PetclinicPhase1Test {

    private static ActivityContext context;
    private static HybridActivityContextBuilder builder;
    private static Path tempBaseDir;

    @BeforeAll
    static void setUp() throws Exception {
        clearAspectranPathProperties();
        tempBaseDir = Files.createTempDirectory("petclinic-test-");
        Path configDir = Files.createDirectories(tempBaseDir.resolve("config"));

        File appDir = new File("app").getCanonicalFile();
        Files.createSymbolicLink(tempBaseDir.resolve("webapps"), appDir.toPath().resolve("webapps"));

        String jdbcUrl = "jdbc:h2:mem:petclinic_phase1_test;MODE=MariaDB;DB_CLOSE_DELAY=-1";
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

    @Test
    void testOwnerDaoLazyFetchAndTwoStagePaging() throws Exception {
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);

        PageQuery page1 = PageQuery.of(1, 5);
        List<Owner> owners = inActivity(() -> ownerDao.findByLastName("", page1));
        assertEquals(5, owners.size());
        assertEquals(10, page1.getTotalElements());
        assertEquals(2, page1.getTotalPages());

        // Verify descending ID order from stage-1 ID paging
        for (int i = 1; i < owners.size(); i++) {
            assertTrue(owners.get(i - 1).getId() > owners.get(i).getId());
        }

        // Verify pets are initialized outside transaction/activity without LazyInitializationException
        boolean hasPets = false;
        for (Owner owner : owners) {
            assertNotNull(owner.getPets());
            if (!owner.getPets().isEmpty()) {
                hasPets = true;
            }
        }
        assertTrue(hasPets);

        // Verify findAll 2-stage paging
        PageQuery allPage2 = PageQuery.of(2, 5);
        List<Owner> page2Owners = inActivity(() -> ownerDao.findAll(allPage2));
        assertEquals(5, page2Owners.size());
        assertEquals(10, allPage2.getTotalElements());

        // Verify findById initializes pets, pet.type, and pet.visits outside activity
        List<Owner> jeanList = inActivity(() -> ownerDao.findByLastName("Coleman", PageQuery.of(1, 5)));
        assertEquals(1, jeanList.size());
        Owner jean = inActivity(() -> ownerDao.findById(jeanList.getFirst().getId()));
        assertNotNull(jean);
        assertEquals(2, jean.getPets().size());
        for (Pet pet : jean.getPets()) {
            assertNotNull(pet.getType());
            assertNotNull(pet.getType().getName());
            assertFalse(pet.getVisits().isEmpty());
        }

        // Verify findById(ownerId, petId) initializes all associations outside activity
        Pet firstPet = jean.getPets().getFirst();
        Owner jeanWithPet = inActivity(() -> ownerDao.findById(jean.getId(), firstPet.getId()));
        assertNotNull(jeanWithPet);
        assertNotNull(jeanWithPet.getPet(firstPet.getId()).getType().getName());
        assertFalse(jeanWithPet.getPet(firstPet.getId()).getVisits().isEmpty());
    }

    @Test
    void testVetDaoAndSchedules() throws Exception {
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);
        VetScheduleDao scheduleDao = context.getBeanRegistry().getBean(VetScheduleDao.class);

        PageQuery page1 = PageQuery.of(1, 5);
        List<Vet> vets = inActivity(() -> vetDao.findAll(page1));
        assertEquals(5, vets.size());
        assertEquals(6, page1.getTotalElements());

        // Specialties must be initialized outside activity
        for (Vet vet : vets) {
            assertNotNull(vet.getSpecialties());
        }

        // Filter by radiology specialty
        List<Specialty> specialties = inActivity(vetDao::findSpecialties);
        Specialty radiology = specialties.stream()
                .filter(s -> "radiology".equals(s.getName()))
                .findFirst()
                .orElseThrow();

        PageQuery radPage = PageQuery.of(1, 5);
        List<Vet> radVets = inActivity(() -> vetDao.findAll(radPage, radiology.getId()));
        assertEquals(2, radVets.size());
        assertEquals(2, radPage.getTotalElements());

        // findById initializes specialties outside activity
        Vet loaded = inActivity(() -> vetDao.findById(radVets.getFirst().getId()));
        assertNotNull(loaded);
        assertTrue(loaded.hasSpecialty(radiology.getId()));

        // Batch schedules lookup
        List<Integer> vetIds = vets.stream().map(Vet::getId).toList();
        Map<Integer, List<VetSchedule>> schedulesMap = inActivity(() -> scheduleDao.findByVetIds(vetIds));
        assertEquals(5, schedulesMap.size());
        for (Integer vetId : vetIds) {
            List<VetSchedule> vetSchedules = schedulesMap.get(vetId);
            assertNotNull(vetSchedules);
            assertFalse(vetSchedules.isEmpty());
        }
    }

    @Test
    void testMedicalServiceDaoFilteringAndPaging() throws Exception {
        MedicalServiceDao serviceDao = context.getBeanRegistry().getBean(MedicalServiceDao.class);
        VetDao vetDao = context.getBeanRegistry().getBean(VetDao.class);

        assertEquals(15L, inActivity(serviceDao::countActive));

        List<MedicalService> allActive = inActivity(serviceDao::findActiveAll);
        assertEquals(15, allActive.size());

        MedicalService xray = inActivity(() -> serviceDao.findByCode("DIAG-XRAY"));
        assertNotNull(xray);
        assertEquals(MedicalServiceCategory.DIAGNOSTIC, xray.getCategory());
        assertNotNull(xray.getSpecialty());
        assertEquals("radiology", xray.getSpecialty().getName());
        assertEquals(0, new BigDecimal("110.00").compareTo(xray.getUnitPrice()));

        Specialty radiology = inActivity(vetDao::findSpecialties).stream()
                .filter(s -> "radiology".equals(s.getName()))
                .findFirst()
                .orElseThrow();

        PageQuery page = PageQuery.of(1, 10);
        List<MedicalService> filtered = inActivity(() -> serviceDao.findAll(
                page, MedicalServiceCategory.DIAGNOSTIC, radiology.getId(), "X-Ray", true));
        assertEquals(1, filtered.size());
        assertEquals("DIAG-XRAY", filtered.getFirst().getCode());
    }

    private static InstantActivity prepareTestActivity(String requestName) throws Exception {
        return prepareTestActivity(requestName, null);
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
    void testActivitiesPopulateExpectedAttributes() throws Exception {
        AccountActivity accountActivityBean = context.getBeanRegistry().getBean(AccountActivity.class);
        MedicalServiceActivity serviceActivityBean = context.getBeanRegistry().getBean(MedicalServiceActivity.class);
        VetActivity vetActivityBean = context.getBeanRegistry().getBean(VetActivity.class);
        OwnerActivity ownerActivityBean = context.getBeanRegistry().getBean(OwnerActivity.class);

        InstantActivity serviceActivity = prepareTestActivity("/services");
        serviceActivity.perform(() -> {
            serviceActivityBean.serviceList(serviceActivity.getTranslet(), "VACCINATION", null, null);
            List<MedicalService> services = serviceActivity.getTranslet().getAttribute("listServices");
            assertNotNull(services);
            assertEquals(4, services.size());
            assertEquals(MedicalServiceCategory.VACCINATION,
                    serviceActivity.getTranslet().getAttribute("selectedCategory"));
            return null;
        });

        InstantActivity vetActivity = prepareTestActivity("/vets");
        vetActivity.perform(() -> {
            vetActivityBean.vetList(vetActivity.getTranslet(), null);
            Map<Integer, List<VetSchedule>> vetSchedulesMap =
                    vetActivity.getTranslet().getAttribute("vetSchedulesMap");
            assertNotNull(vetSchedulesMap);
            assertEquals(5, vetSchedulesMap.size());
            return null;
        });

        TestSessionAdapter staffSession = new TestSessionAdapter();
        InstantActivity loginActivity = prepareTestActivity("/account/demo-login", staffSession);
        loginActivity.perform(() -> {
            accountActivityBean.demoLogin(loginActivity.getTranslet(), "helen", null);
            return null;
        });

        InstantActivity ownerActivity = prepareTestActivity("/owners", staffSession);
        List<Owner> owners = ownerActivity.perform(() -> {
            ownerActivityBean.processFindForm(ownerActivity.getTranslet(), "");
            List<Owner> list = ownerActivity.getTranslet().getAttribute("listOwners");
            assertNotNull(list);
            assertEquals(5, list.size());
            return list;
        });

        Owner firstOwner = owners.getFirst();
        InstantActivity detailActivity = prepareTestActivity("/owners/" + firstOwner.getId(), staffSession);
        detailActivity.perform(() -> {
            ownerActivityBean.showOwner(detailActivity.getTranslet(), firstOwner.getId());
            Owner loadedOwner = detailActivity.getTranslet().getAttribute("owner");
            assertNotNull(loadedOwner);
            assertEquals(firstOwner.getId(), loadedOwner.getId());
            return null;
        });
    }

    @Test
    void testH2SchemaIdempotentExecution() throws Exception {
        String url = "jdbc:h2:mem:petclinic_idempotent_test;MODE=MariaDB;DB_CLOSE_DELAY=-1";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement stmt = conn.createStatement()) {
            stmt.execute("RUNSCRIPT FROM 'classpath:com/aspectran/aspectow/demo/petclinic/common/db/h2/petclinic-creation.sql'");
            // Re-run creation script to confirm idempotency on existing DB
            stmt.execute("RUNSCRIPT FROM 'classpath:com/aspectran/aspectow/demo/petclinic/common/db/h2/petclinic-creation.sql'");
        }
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
