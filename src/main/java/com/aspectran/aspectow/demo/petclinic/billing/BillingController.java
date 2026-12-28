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
package com.aspectran.aspectow.demo.petclinic.billing;

import com.aspectran.aspectow.demo.petclinic.account.ClinicAccessDeniedException;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSession;
import com.aspectran.aspectow.demo.petclinic.account.ClinicSessionHolder;
import com.aspectran.aspectow.demo.petclinic.common.validation.DefaultValidator;
import com.aspectran.aspectow.demo.petclinic.common.validation.ValidationResult;
import com.aspectran.core.activity.Translet;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.core.component.bean.annotation.Dispatch;
import com.aspectran.core.component.bean.annotation.RequestToGet;
import com.aspectran.core.component.bean.annotation.RequestToPost;
import com.aspectran.jpa.repository.PageQuery;
import com.aspectran.utils.StringUtils;
import jakarta.validation.groups.Default;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * Controller for clinic invoices, payment checkout, and printable electronic receipts.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component("/billing/invoices")
public class BillingController {

    private final InvoiceDao invoiceDao;
    private final BillingService billingService;
    private final ClinicSessionHolder clinicSessionHolder;
    private final DefaultValidator validator;

    @Autowired
    public BillingController(InvoiceDao invoiceDao,
                             BillingService billingService,
                             ClinicSessionHolder clinicSessionHolder,
                             DefaultValidator validator) {
        this.invoiceDao = invoiceDao;
        this.billingService = billingService;
        this.clinicSessionHolder = clinicSessionHolder;
        this.validator = validator;
    }

    @RequestToGet("")
    @Dispatch("billing/invoiceList")
    public void listInvoices(@NonNull Translet translet,
                             String status,
                             String startDate,
                             String endDate,
                             String keyword) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        InvoiceStatus selectedStatus = InvoiceStatus.parse(status);
        LocalDate parsedStart = parseDate(startDate);
        LocalDate parsedEnd = parseDate(endDate);
        PageQuery pageQuery = PageQuery.of(translet, 10);

        List<Invoice> invoices;
        if (session.isStaff()) {
            invoices = invoiceDao.findAll(pageQuery, selectedStatus, parsedStart, parsedEnd, keyword);
            if (invoices.isEmpty() && pageQuery.getNumber() > 1) {
                int lastPage = pageQuery.getTotalPages() > 0 ? pageQuery.getTotalPages() : pageQuery.getNumber() - 1;
                pageQuery = PageQuery.of(lastPage, pageQuery.getSize());
                invoices = invoiceDao.findAll(pageQuery, selectedStatus, parsedStart, parsedEnd, keyword);
            }
            Map<InvoiceStatus, Long> invoiceCounts = invoiceDao.countGroupByStatus();
            translet.setAttribute("unpaidCount", invoiceCounts.getOrDefault(InvoiceStatus.UNPAID, 0L));
            translet.setAttribute("partialCount", invoiceCounts.getOrDefault(InvoiceStatus.PARTIAL, 0L));
            translet.setAttribute("paidCount", invoiceCounts.getOrDefault(InvoiceStatus.PAID, 0L));
        } else {
            if (session.getOwnerId() == null) {
                translet.redirect("/");
                return;
            }
            invoices = invoiceDao.findByOwner(
                    session.getOwnerId(), pageQuery, selectedStatus, parsedStart, parsedEnd);
            if (invoices.isEmpty() && pageQuery.getNumber() > 1) {
                int lastPage = pageQuery.getTotalPages() > 0 ? pageQuery.getTotalPages() : pageQuery.getNumber() - 1;
                pageQuery = PageQuery.of(lastPage, pageQuery.getSize());
                invoices = invoiceDao.findByOwner(
                        session.getOwnerId(), pageQuery, selectedStatus, parsedStart, parsedEnd);
            }
        }

        translet.setAttribute("invoices", invoices);
        translet.setAttribute("pageInfo", pageQuery);
        translet.setAttribute("statuses", InvoiceStatus.values());
        translet.setAttribute("selectedStatus", selectedStatus);
        translet.setAttribute("startDate", parsedStart);
        translet.setAttribute("endDate", parsedEnd);
        translet.setAttribute("keyword", keyword);
    }

    @RequestToGet("/${invoiceId}")
    @Dispatch("billing/invoiceDetail")
    public void showInvoice(@NonNull Translet translet, @NonNull Integer invoiceId) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        Invoice invoice = loadAuthorizedInvoice(invoiceId, session);

        PaymentForm form = new PaymentForm();
        form.setAmount(invoice.getBalanceDue());

        populateInvoiceDetailModel(translet, invoice, form);
    }

    @RequestToPost("/${invoiceId}/pay")
    public void processPayment(@NonNull Translet translet,
                               @NonNull Integer invoiceId,
                               @NonNull PaymentForm paymentForm) {
        ClinicSession session = clinicSessionHolder.requireAuthenticated();
        Invoice invoice = loadAuthorizedInvoice(invoiceId, session);

        ValidationResult result = validator.validate(paymentForm, Default.class);
        if (paymentForm.getPaymentMethod() == PaymentMethod.CARD) {
            ValidationResult cardResult = validator.validate(paymentForm, PaymentForm.CardPayment.class);
            if (cardResult.hasErrors()) {
                cardResult.getErrors().forEach(result::putError);
            }
        }

        BigDecimal balanceDue = invoice.getBalanceDue();
        if (paymentForm.getAmount() != null && paymentForm.getAmount().compareTo(balanceDue) > 0) {
            result.putError("amount", translet.getMessage(
                    "payment.validation.exceedsBalance",
                    "Payment amount cannot exceed balance due."));
        }

        if (result.hasErrors()) {
            translet.setAttribute("errors", result.getErrors());
            populateInvoiceDetailModel(translet, invoice, paymentForm);
            translet.dispatch("billing/invoiceDetail");
            return;
        }

        try {
            Invoice updated = billingService.processPayment(invoiceId, paymentForm, session);
            translet.getOutputFlashMap().put("message",
                    "Payment applied to invoice " + updated.getInvoiceNo() + " (" + updated.getStatus().getLabel() + ").");
            translet.redirect("/billing/invoices/" + invoiceId);
        } catch (IllegalStateException | IllegalArgumentException e) {
            translet.setAttribute("error", e.getMessage());
            populateInvoiceDetailModel(translet, invoice, paymentForm);
            translet.dispatch("billing/invoiceDetail");
        }
    }

    @RequestToPost("/${invoiceId}/cancel")
    public void cancelInvoice(@NonNull Translet translet,
                              @NonNull Integer invoiceId,
                              String notes) {
        ClinicSession session = clinicSessionHolder.requireStaff();
        try {
            Invoice cancelled = billingService.cancelInvoice(invoiceId, notes, session);
            translet.getOutputFlashMap().put("message",
                    "Invoice " + cancelled.getInvoiceNo() + " has been cancelled.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            translet.getOutputFlashMap().put("error", e.getMessage());
        }
        translet.redirect("/billing/invoices/" + invoiceId);
    }

    @NonNull
    private Invoice loadAuthorizedInvoice(int invoiceId, @NonNull ClinicSession session) {
        Invoice invoice = invoiceDao.findById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice ID not found: " + invoiceId);
        }
        if (!session.isStaff() && !session.canAccessOwner(invoice.getOwner().getId())) {
            throw new ClinicAccessDeniedException("You do not have permission to view this invoice.");
        }
        return invoice;
    }

    private void populateInvoiceDetailModel(@NonNull Translet translet,
                                            @NonNull Invoice invoice,
                                            @NonNull PaymentForm paymentForm) {
        translet.setAttribute("invoice", invoice);
        translet.setAttribute("visit", invoice.getVisit());
        translet.setAttribute("pet", invoice.getVisit() != null ? invoice.getVisit().getPet() : null);
        translet.setAttribute("owner", invoice.getOwner());
        translet.setAttribute("paymentForm", paymentForm);
        translet.setAttribute("paymentMethods", PaymentMethod.values());
    }

    private static LocalDate parseDate(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

}
