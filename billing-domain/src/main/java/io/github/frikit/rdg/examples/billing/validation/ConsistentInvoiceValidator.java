/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing.validation;

import io.github.frikit.rdg.examples.billing.Country;
import io.github.frikit.rdg.examples.billing.Invoice;
import io.github.frikit.rdg.examples.billing.InvoiceLine;
import io.github.frikit.rdg.examples.billing.InvoiceTotals;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.math.BigDecimal;

/** Checks {@link ConsistentInvoice}; missing values are left to the field constraints. */
public final class ConsistentInvoiceValidator implements ConstraintValidator<ConsistentInvoice, Invoice> {

    @Override
    public boolean isValid(Invoice invoice, ConstraintValidatorContext context) {
        if (invoice == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        boolean valid = true;
        if (invoice.issueDate() != null
                && invoice.dueDate() != null
                && invoice.dueDate().isBefore(invoice.issueDate())) {
            valid = reject(context, "dueDate", "is before the issue date");
        }
        Country country = countryOf(invoice);
        if (country == null) {
            return valid;
        }
        if (invoice.currency() != null && !invoice.currency().equals(country.currency())) {
            valid = reject(context, "currency", "is not the currency of " + country);
        }
        if (invoice.lines() == null || invoice.lines().stream().anyMatch(ConsistentInvoiceValidator::incomplete)) {
            return valid;
        }
        InvoiceTotals expected = InvoiceTotals.of(invoice.lines(), country);
        valid &= agrees(context, "netTotal", invoice.netTotal(), expected.net());
        valid &= agrees(context, "taxTotal", invoice.taxTotal(), expected.tax());
        valid &= agrees(context, "grossTotal", invoice.grossTotal(), expected.gross());
        return valid;
    }

    private static Country countryOf(Invoice invoice) {
        if (invoice.customer() == null || invoice.customer().billingAddress() == null) {
            return null;
        }
        return invoice.customer().billingAddress().country();
    }

    private static boolean incomplete(InvoiceLine line) {
        return line == null || line.unitPrice() == null;
    }

    private static boolean agrees(
            ConstraintValidatorContext context, String property, BigDecimal actual, BigDecimal expected) {
        if (actual == null || actual.compareTo(expected) == 0) {
            return true;
        }
        return reject(context, property, "is " + actual + " where the lines and the tax give " + expected);
    }

    private static boolean reject(ConstraintValidatorContext context, String property, String message) {
        // The message holds only numbers, words and a country code, nothing a message template would interpolate.
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(property)
                .addConstraintViolation();
        return false;
    }
}
