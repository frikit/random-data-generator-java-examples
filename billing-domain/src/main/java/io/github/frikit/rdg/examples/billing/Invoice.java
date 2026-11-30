/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import io.github.frikit.rdg.examples.billing.validation.ConsistentInvoice;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * An invoice as it is issued and stored: its totals are written on it, so they must agree with its lines and the
 * tax of the customer's country ({@link ConsistentInvoice}).
 *
 * @param invoiceNumber {@code INV-}, the year and a six-digit serial number
 * @param issueDate the day it was issued, never in the future
 * @param dueDate the day payment is due, never before the issue date
 * @param customer who pays
 * @param lines what was sold, 1 to 20 lines
 * @param currency the ISO 4217 code of the customer country's currency
 * @param netTotal the sum of the lines' net amounts
 * @param taxTotal the tax on the net total at the country's standard rate, rounded half up to the cent
 * @param grossTotal the net total plus the tax
 */
@ConsistentInvoice
public record Invoice(
        @NotBlank @Pattern(regexp = "INV-[0-9]{4}-[0-9]{6}") String invoiceNumber,
        @NotNull @PastOrPresent LocalDate issueDate,
        @NotNull LocalDate dueDate,
        @NotNull @Valid Customer customer,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid InvoiceLine> lines,
        @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,

        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal netTotal,

        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal taxTotal,

        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal grossTotal) {

    /** The country whose tax applies: the country of the customer's billing address. */
    public Country taxCountry() {
        return customer.billingAddress().country();
    }
}
