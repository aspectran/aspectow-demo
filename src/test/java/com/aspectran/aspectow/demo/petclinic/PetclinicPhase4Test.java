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
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentDao;
import com.aspectran.aspectow.demo.petclinic.appointment.AppointmentStatus;
import com.aspectran.aspectow.demo.petclinic.billing.BillingController;
import com.aspectran.aspectow.demo.petclinic.billing.BillingService;
import com.aspectran.aspectow.demo.petclinic.billing.Invoice;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceDao;
import com.aspectran.aspectow.demo.petclinic.billing.InvoiceStatus;
import com.aspectran.aspectow.demo.petclinic.billing.PaymentForm;
import com.aspectran.aspectow.demo.petclinic.billing.PaymentMethod;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalService;
import com.aspectran.aspectow.demo.petclinic.catalog.MedicalServiceDao;
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.OwnerDao;
import com.aspectran.aspectow.demo.petclinic.owner.Pet;
import com.aspectran.aspectow.demo.petclinic.owner.Vaccination;
import com.aspectran.aspectow.demo.petclinic.owner.VaccinationDao;
import com.aspectran.aspectow.demo.petclinic.owner.Visit;
import com.aspectran.aspectow.demo.petclinic.owner.VisitController;
import com.aspectran.aspectow.demo.petclinic.owner.VisitDao;
import com.aspectran.aspectow.demo.petclinic.owner.VisitService;
import com.aspectran.aspectow.demo.petclinic.owner.VisitType;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for PetClinic Phase 4 (Clinical Visit EMR, treatment items,
 * automatic vaccination &amp; appointment completion, and Invoice/Payment billing).
 */
class PetclinicPhase4Test {

    private static ActivityContext context;
    private static HybridActivityContextBuilder builder;
    private static Path tempBaseDir;

    @BeforeAll
    static void setUp() throws Exception {
        clearAspectranPathProperties();
        tempBaseDir = Files.createTempDirectory("petclinic-p4-test-");
        Path configDir = Files.createDirectories(tempBaseDir.resolve("config"));

        File appDir = new File("app").getCanonicalFile();
        Files.createSymbolicLink(tempBaseDir.resolve("webapps"), appDir.toPath().resolve("webapps"));

        String jdbcUrl = "jdbc:h2:mem:petclinic_phase4_test;MODE=MariaDB;DB_CLOSE_DELAY=-1";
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
    void testVisitEmrAutoCreatesVaccinationInvoiceCompletesApptAndSyncsWeight() throws Exception {
        VisitService visitService = context.getBeanRegistry().getBean(VisitService.class);
        VisitDao visitDao = context.getBeanRegistry().getBean(VisitDao.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        AppointmentDao appointmentDao = context.getBeanRegistry().getBean(AppointmentDao.class);
        MedicalServiceDao serviceDao = context.getBeanRegistry().getBean(MedicalServiceDao.class);
        VaccinationDao vaccinationDao = context.getBeanRegistry().getBean(VaccinationDao.class);
        InvoiceDao invoiceDao = context.getBeanRegistry().getBean(InvoiceDao.class);

        ClinicSession helenSession = loginAs("helen", new TestSessionAdapter());
        ClinicSession georgeSession = loginAs("george", new TestSessionAdapter());

        Owner george = inActivity(() -> ownerDao.findById(georgeSession.getOwnerId()));
        Pet leo = george.getPets().getFirst();
        int beforeVacCount = inActivity(() -> vaccinationDao.findByPetId(leo.getId())).size();

        // Find seeded CHECKED_IN appointment APT-SEED-0003 for George/Leo
        Appointment checkedInAppt = inActivity(() -> appointmentDao.findByPetId(leo.getId())).stream()
                .filter(a -> "APT-SEED-0003".equals(a.getAppointmentNo()))
                .findFirst()
                .orElseThrow();
        assertEquals(AppointmentStatus.CHECKED_IN, checkedInAppt.getStatus());

        MedicalService consult = inActivity(() -> serviceDao.findByCode("CONS-GEN"));
        MedicalService rabies = inActivity(() -> serviceDao.findByCode("VAC-RAB"));

        Visit visitForm = new Visit();
        visitForm.setAppointmentId(checkedInAppt.getId());
        visitForm.setDate(LocalDate.now());
        visitForm.setVisitType(VisitType.VACCINATION);
        visitForm.setWeightKg(new BigDecimal("5.05"));
        visitForm.setTemperatureC(new BigDecimal("38.6"));
        visitForm.setChiefComplaint("Annual rabies booster");
        visitForm.setDiagnosis("Clinically healthy for vaccination");
        visitForm.setDescription("Physical exam and rabies booster administered");
        visitForm.setPrescriptionNotes("Observe for 24h");
        visitForm.setFollowUpDate(LocalDate.now().plusDays(365));

        List<VisitService.TreatmentItemInput> items = List.of(
                new VisitService.TreatmentItemInput(consult.getId(), 1, consult.getUnitPrice(), null),
                new VisitService.TreatmentItemInput(rabies.getId(), 1, rabies.getUnitPrice(), "LOT-P4-001")
        );

        // Non-staff owner cannot record visits
        inActivity(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> visitService.recordVisit(george.getId(), leo.getId(), visitForm, items, null, georgeSession));
            return null;
        });

        VisitService.VisitRecordResult result = inActivity(() -> visitService.recordVisit(
                george.getId(), leo.getId(), visitForm, items, new BigDecimal("5.00"), helenSession));

        assertNotNull(result.visit().getId());
        assertEquals(1, result.vaccinationsCreated());
        assertNotNull(result.invoice());
        assertEquals(0, new BigDecimal("65.00").compareTo(result.invoice().getSubtotalAmount()));
        assertEquals(0, new BigDecimal("5.00").compareTo(result.invoice().getDiscountAmount()));
        assertEquals(0, new BigDecimal("60.00").compareTo(result.invoice().getTotalAmount()));
        assertEquals(InvoiceStatus.UNPAID, result.invoice().getStatus());

        // Pet weight updated
        Owner reloadedGeorge = inActivity(() -> ownerDao.findById(george.getId()));
        assertEquals(0, new BigDecimal("5.05").compareTo(reloadedGeorge.getPet(leo.getId()).getWeightKg()));

        // Vaccination automatically created
        List<Vaccination> leoVacs = inActivity(() -> vaccinationDao.findByPetId(leo.getId()));
        assertEquals(beforeVacCount + 1, leoVacs.size());
        assertTrue(leoVacs.stream().anyMatch(v ->
                v.getVisit() != null && v.getVisit().getId().equals(result.visit().getId())
                        && visitForm.getDate().plusDays(365).equals(v.getNextDueDate())));

        // Appointment completed and slot key released
        Appointment completedAppt = inActivity(() -> appointmentDao.findById(checkedInAppt.getId()));
        assertEquals(AppointmentStatus.COMPLETED, completedAppt.getStatus());
        assertNull(completedAppt.getActiveSlotKey());

        // Invoice details fully fetchable without LazyInitializationException
        Invoice loadedInv = inActivity(() -> invoiceDao.findById(result.invoice().getId()));
        assertEquals(2, loadedInv.getVisit().getItems().size());
        assertNotNull(inActivity(() -> visitDao.findById(result.visit().getId())));
    }

    @Test
    void testBillingPaymentsCardValidationAndCancellation() throws Exception {
        BillingService billingService = context.getBeanRegistry().getBean(BillingService.class);
        BillingController billingController = context.getBeanRegistry().getBean(BillingController.class);
        InvoiceDao invoiceDao = context.getBeanRegistry().getBean(InvoiceDao.class);

        TestSessionAdapter georgeAdapter = new TestSessionAdapter();
        ClinicSession georgeSession = loginAs("george", georgeAdapter);

        TestSessionAdapter bettyAdapter = new TestSessionAdapter();
        ClinicSession bettySession = loginAs("betty", bettyAdapter);

        ClinicSession adminSession = loginAs("admin", new TestSessionAdapter());

        // Seeded unpaid invoice INV-SEED-0004 ($90.00) for George
        Invoice inv = inActivity(() -> invoiceDao.findByOwner(
                georgeSession.getOwnerId(), PageQuery.of(1, 20), InvoiceStatus.UNPAID, null, null))
                .stream()
                .filter(i -> "INV-SEED-0004".equals(i.getInvoiceNo()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, new BigDecimal("90.00").compareTo(inv.getBalanceDue()));

        // Partial CASH payment ($40.00)
        PaymentForm partial = new PaymentForm();
        partial.setPaymentMethod(PaymentMethod.CASH);
        partial.setAmount(new BigDecimal("40.00"));
        partial.setNotes("Front desk cash");

        Invoice afterPartial = inActivity(() -> billingService.processPayment(inv.getId(), partial, adminSession));
        assertEquals(InvoiceStatus.PARTIAL, afterPartial.getStatus());
        assertEquals(0, new BigDecimal("40.00").compareTo(afterPartial.getPaidAmount()));
        assertEquals(0, new BigDecimal("50.00").compareTo(afterPartial.getBalanceDue()));

        // Unrelated owner Betty cannot pay George's invoice
        PaymentForm bettyPay = new PaymentForm();
        bettyPay.setPaymentMethod(PaymentMethod.CASH);
        bettyPay.setAmount(new BigDecimal("10.00"));
        inActivity(() -> {
            assertThrows(ClinicAccessDeniedException.class,
                    () -> billingService.processPayment(inv.getId(), bettyPay, bettySession));
            return null;
        });

        // Overpayment rejected
        PaymentForm overpay = new PaymentForm();
        overpay.setPaymentMethod(PaymentMethod.CASH);
        overpay.setAmount(new BigDecimal("60.00"));
        inActivity(() -> {
            assertThrows(IllegalArgumentException.class,
                    () -> billingService.processPayment(inv.getId(), overpay, georgeSession));
            return null;
        });

        // Invalid card rejected by CardPayment validation group in controller
        PaymentForm invalidCard = new PaymentForm();
        invalidCard.setPaymentMethod(PaymentMethod.CARD);
        invalidCard.setAmount(new BigDecimal("50.00"));
        invalidCard.setCardNumber("not-digits");
        invalidCard.setExpiryDate("99/28");

        InstantActivity invalidPayActivity = prepareTestActivity(
                "/billing/invoices/" + inv.getId() + "/pay", georgeAdapter);
        invalidPayActivity.perform(() -> {
            billingController.processPayment(invalidPayActivity.getTranslet(), inv.getId(), invalidCard);
            Map<String, String> errors = invalidPayActivity.getTranslet().getAttribute("errors");
            assertNotNull(errors);
            assertTrue(errors.containsKey("cardNumber"));
            assertTrue(errors.containsKey("expiryDate"));
            return null;
        });

        // Valid card settles remaining $50.00
        PaymentForm validCard = new PaymentForm();
        validCard.setPaymentMethod(PaymentMethod.CARD);
        validCard.setAmount(new BigDecimal("50.00"));
        validCard.setCardType("Visa");
        validCard.setCardNumber("4111-2222-3333-4444");
        validCard.setExpiryDate("12/28");

        InstantActivity validPayActivity = prepareTestActivity(
                "/billing/invoices/" + inv.getId() + "/pay", georgeAdapter);
        validPayActivity.perform(() -> {
            billingController.processPayment(validPayActivity.getTranslet(), inv.getId(), validCard);
            return null;
        });

        Invoice settled = inActivity(() -> invoiceDao.findById(inv.getId()));
        assertEquals(InvoiceStatus.PAID, settled.getStatus());
        assertEquals(0, new BigDecimal("90.00").compareTo(settled.getPaidAmount()));
        assertEquals(0, BigDecimal.ZERO.compareTo(settled.getBalanceDue()));
        assertEquals(2, settled.getPayments().size());
        assertEquals("4444", settled.getPayments().getLast().getCardLast4());

        // Paid invoice cannot be cancelled
        inActivity(() -> {
            assertThrows(IllegalStateException.class,
                    () -> billingService.cancelInvoice(inv.getId(), "Too late", adminSession));
            return null;
        });
    }

    @Test
    void testBillingAndVisitControllers() throws Exception {
        BillingController billingController = context.getBeanRegistry().getBean(BillingController.class);
        VisitController visitController = context.getBeanRegistry().getBean(VisitController.class);
        OwnerDao ownerDao = context.getBeanRegistry().getBean(OwnerDao.class);
        VisitDao visitDao = context.getBeanRegistry().getBean(VisitDao.class);

        TestSessionAdapter jeanAdapter = new TestSessionAdapter();
        ClinicSession jeanSession = loginAs("jean", jeanAdapter);

        TestSessionAdapter adminAdapter = new TestSessionAdapter();
        loginAs("admin", adminAdapter);

        // Jean lists only her own invoices
        InstantActivity jeanListActivity = prepareTestActivity("/billing/invoices", jeanAdapter);
        jeanListActivity.perform(() -> {
            billingController.listInvoices(jeanListActivity.getTranslet(), null, null, null, null);
            List<Invoice> list = jeanListActivity.getTranslet().getAttribute("invoices");
            assertNotNull(list);
            assertEquals(3, list.size());
            assertTrue(list.stream().allMatch(i -> i.getOwner().getId().equals(jeanSession.getOwnerId())));
            return null;
        });

        // Admin sees hospital-wide invoices & KPI counts
        InstantActivity adminListActivity = prepareTestActivity("/billing/invoices", adminAdapter);
        adminListActivity.perform(() -> {
            billingController.listInvoices(adminListActivity.getTranslet(), null, null, null, null);
            List<Invoice> list = adminListActivity.getTranslet().getAttribute("invoices");
            assertNotNull(list);
            assertTrue(list.size() >= 5);
            assertNotNull(adminListActivity.getTranslet().getAttribute("paidCount"));
            return null;
        });

        // Jean views Samantha's clinical visit detail
        Owner jean = inActivity(() -> ownerDao.findById(jeanSession.getOwnerId()));
        Pet samantha = jean.getPet("Samantha");
        Visit samVisit = inActivity(() -> visitDao.findByPetId(samantha.getId())).getFirst();

        InstantActivity visitDetailActivity = prepareTestActivity(
                "/owners/" + jean.getId() + "/pets/" + samantha.getId() + "/visits/" + samVisit.getId(),
                jeanAdapter);
        visitDetailActivity.perform(() -> {
            visitController.showVisit(
                    visitDetailActivity.getTranslet(), jean.getId(), samantha.getId(), samVisit.getId());
            Visit loaded = visitDetailActivity.getTranslet().getAttribute("visit");
            assertNotNull(loaded);
            assertFalse(loaded.getItems().isEmpty());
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
