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

import com.aspectran.aspectow.demo.petclinic.common.validation.constraints.NumericCharacters;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Form command object for invoice checkout with validation-group support for card details.
 *
 * <p>Created: 2026-12-28</p>
 */
public class PaymentForm {

    /**
     * Bean validation group applied only when {@link PaymentMethod#CARD} is selected.
     */
    public interface CardPayment {
    }

    @NotNull
    private PaymentMethod paymentMethod = PaymentMethod.CARD;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal amount;

    @Size(max = 20)
    private String cardType = "Visa";

    @NotBlank(groups = CardPayment.class)
    @NumericCharacters(groups = CardPayment.class)
    @Size(min = 12, max = 19, groups = CardPayment.class)
    private String cardNumber;

    @NotBlank(groups = CardPayment.class)
    @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "{payment.validation.expiryFormat}", groups = CardPayment.class)
    private String expiryDate;

    @Size(max = 60)
    private String referenceNo;

    @Size(max = 255)
    private String notes;

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCardType() {
        return cardType;
    }

    public void setCardType(String cardType) {
        this.cardType = cardType;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = (cardNumber != null ? cardNumber.replaceAll("[\\s-]+", "") : null);
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getReferenceNo() {
        return referenceNo;
    }

    public void setReferenceNo(String referenceNo) {
        this.referenceNo = referenceNo;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String extractCardLast4() {
        if (cardNumber == null) {
            return null;
        }
        String digits = cardNumber.replaceAll("\\D", "");
        if (digits.length() >= 4) {
            return digits.substring(digits.length() - 4);
        }
        return digits.isEmpty() ? null : digits;
    }

}
