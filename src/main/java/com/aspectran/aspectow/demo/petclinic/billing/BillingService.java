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
import com.aspectran.aspectow.demo.petclinic.owner.Owner;
import com.aspectran.aspectow.demo.petclinic.owner.Visit;
import com.aspectran.core.component.bean.annotation.Autowired;
import com.aspectran.core.component.bean.annotation.Component;
import com.aspectran.jpa.tx.Transactional;
import com.aspectran.utils.StringUtils;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Service managing itemized invoice issuance, partial/full settlement payments,
 * and invoice cancellation.
 *
 * <p>Created: 2026-12-28</p>
 */
@Component
public class BillingService {

    private static final DateTimeFormatter DATE_NO_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final InvoiceDao invoiceDao;
    private final PaymentDao paymentDao;

    @Autowired
    public BillingService(InvoiceDao invoiceDao, PaymentDao paymentDao) {
        this.invoiceDao = invoiceDao;
        this.paymentDao = paymentDao;
    }

    @Transactional(readOnly = true)
    @NonNull
    public Invoice getAuthorizedInvoice(int invoiceId, @NonNull ClinicSession actor) {
        Invoice invoice = invoiceDao.findById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice ID not found: " + invoiceId);
        }
        if (!actor.isStaff() && !actor.canAccessOwner(invoice.getOwner().getId())) {
            throw new ClinicAccessDeniedException("You do not have permission to view this invoice.");
        }
        return invoice;
    }

    @Transactional
    public Invoice createInvoiceForVisit(@NonNull Visit visit,
                                         @NonNull Owner owner,
                                         BigDecimal discountAmount,
                                         String notes) {
        BigDecimal subtotal = visit.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = (discountAmount != null && discountAmount.compareTo(BigDecimal.ZERO) > 0)
                ? discountAmount.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }
        BigDecimal total = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = new Invoice();
        invoice.setInvoiceNo(generateInvoiceNo(LocalDateTime.now()));
        invoice.setVisit(visit);
        invoice.setOwner(owner);
        invoice.setIssuedAt(LocalDateTime.now());
        invoice.setSubtotalAmount(subtotal);
        invoice.setDiscountAmount(discount);
        invoice.setTotalAmount(total);
        invoice.setPaidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        invoice.setStatus(total.compareTo(BigDecimal.ZERO) == 0 ? InvoiceStatus.PAID : InvoiceStatus.UNPAID);
        invoice.setNotes(StringUtils.hasText(notes) ? notes.trim() : null);

        invoiceDao.save(invoice);
        return invoice;
    }

    @Transactional
    public Invoice processPayment(int invoiceId, @NonNull PaymentForm form, @NonNull ClinicSession actor) {
        Invoice invoice = invoiceDao.findById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }
        if (!actor.isStaff() && !actor.canAccessOwner(invoice.getOwner().getId())) {
            throw new ClinicAccessDeniedException("You do not have permission to pay this invoice.");
        }
        if (!invoice.getStatus().isPayable()) {
            throw new IllegalStateException("Invoice is not in a payable status: " + invoice.getStatus());
        }

        BigDecimal balanceDue = invoice.getBalanceDue();
        BigDecimal paymentAmount = form.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (paymentAmount.compareTo(balanceDue) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount ($" + paymentAmount + ") cannot exceed balance due ($" + balanceDue + ").");
        }

        Payment payment = new Payment();
        payment.setPaymentMethod(form.getPaymentMethod());
        payment.setAmount(paymentAmount);
        payment.setPaidAt(LocalDateTime.now());
        payment.setReferenceNo(StringUtils.hasText(form.getReferenceNo())
                ? form.getReferenceNo().trim()
                : generatePaymentReferenceNo());
        if (form.getPaymentMethod() == PaymentMethod.CARD) {
            payment.setCardLast4(form.extractCardLast4());
        }
        payment.setProcessedBy(actor.getUsername());
        payment.setNotes(StringUtils.hasText(form.getNotes()) ? form.getNotes().trim() : null);

        invoice.addPayment(payment);
        paymentDao.save(payment);

        BigDecimal newPaid = invoice.getPaidAmount().add(paymentAmount).setScale(2, RoundingMode.HALF_UP);
        invoice.setPaidAmount(newPaid);
        if (newPaid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else {
            invoice.setStatus(InvoiceStatus.PARTIAL);
        }
        invoiceDao.save(invoice);
        return invoice;
    }

    @Transactional
    public Invoice cancelInvoice(int invoiceId, String notes, @NonNull ClinicSession actor) {
        if (!actor.isStaff()) {
            throw new ClinicAccessDeniedException("Only clinic staff can cancel an invoice.");
        }
        Invoice invoice = invoiceDao.findById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }
        if (invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Cannot cancel an invoice that already has recorded payments.");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            return invoice;
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);
        if (StringUtils.hasText(notes)) {
            invoice.setNotes(notes.trim());
        }
        invoiceDao.save(invoice);
        return invoice;
    }

    @NonNull
    private static String generateInvoiceNo(@NonNull LocalDateTime issuedAt) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "INV-" + issuedAt.toLocalDate().format(DATE_NO_FORMATTER) + "-" + suffix;
    }

    @NonNull
    private static String generatePaymentReferenceNo() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "PAY-" + suffix;
    }

}
