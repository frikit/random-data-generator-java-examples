/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.frikit.rdg.generator.GeneratorConfig;
import io.github.frikit.rdg.junit.RdgExtension;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The invoices of {@link BillingFixtures}: valid by every constraint, the cross-field ones included. */
@ExtendWith(RdgExtension.class)
class InvoiceFixturesTest {

    private static final int INVOICES = 500;

    @ParameterizedTest
    @EnumSource(Country.class)
    void fiveHundredInvoicesHaveNoViolation(Country country, GeneratorConfig config) {
        List<Invoice> invoices = BillingFixtures.invoices(country, config).generateList(INVOICES);

        assertEquals(List.of(), BeanValidation.violations(invoices));
    }

    @ParameterizedTest
    @EnumSource(Country.class)
    void totalsAreTheLinesPlusTheCountrysTax(Country country, GeneratorConfig config) {
        for (Invoice invoice : BillingFixtures.invoices(country, config).generateList(INVOICES)) {
            // Calculated here again, without InvoiceTotals, which the fixture's rules use.
            BigDecimal net = BigDecimal.ZERO;
            for (InvoiceLine line : invoice.lines()) {
                assertEquals(2, line.unitPrice().scale(), "a price in whole cents: " + line.unitPrice());
                assertTrue(
                        line.unitPrice().compareTo(BillingFixtures.LOWEST_PRICE) >= 0
                                && line.unitPrice().compareTo(BillingFixtures.HIGHEST_PRICE) <= 0,
                        "a catalogue price: " + line.unitPrice());
                net = net.add(line.unitPrice().multiply(new BigDecimal(line.quantity())));
            }
            BigDecimal tax = net.multiply(country.standardTaxRate()).setScale(2, RoundingMode.HALF_UP);

            assertEquals(net, invoice.netTotal());
            assertEquals(tax, invoice.taxTotal());
            assertEquals(net.add(tax), invoice.grossTotal());
            assertEquals(country.currency(), invoice.currency());
            assertEquals(country, invoice.taxCountry());
            assertEquals(invoice.issueDate().plusDays(BillingFixtures.DAYS_TO_PAY), invoice.dueDate());
        }
    }

    @Test
    void aTestRefinesTheFixtureAndTheTotalsFollow(GeneratorConfig config) {
        // A root rule gives the lines while the invoice is generated; the dependent rules then total them.
        Invoice invoice = BillingFixtures.invoices(Country.DE, config)
                .ruleFor(
                        Invoice::lines,
                        () -> List.of(
                                new InvoiceLine("Beratungstag", 2, new BigDecimal("950.00")),
                                new InvoiceLine("Reisekosten", 1, new BigDecimal("120.50"))))
                .generate();

        assertEquals(new BigDecimal("2020.50"), invoice.netTotal());
        assertEquals(new BigDecimal("383.90"), invoice.taxTotal());
        assertEquals(new BigDecimal("2404.40"), invoice.grossTotal());
        assertEquals(List.of(), BeanValidation.violations(List.of(invoice)));
    }

    @Test
    void theValidatorRefusesAnInvoiceWhoseTotalsDisagree(GeneratorConfig config) {
        Invoice invoice = BillingFixtures.invoices(Country.FR, config).generate();
        Invoice tampered = new Invoice(
                invoice.invoiceNumber(),
                invoice.issueDate(),
                invoice.dueDate(),
                invoice.customer(),
                invoice.lines(),
                invoice.currency(),
                invoice.netTotal(),
                invoice.taxTotal(),
                invoice.grossTotal().add(new BigDecimal("0.01")));

        List<String> violations = BeanValidation.violations(List.of(tampered));

        assertEquals(1, violations.size(), violations::toString);
        assertTrue(violations.get(0).startsWith("grossTotal: "), violations.get(0));
        assertTrue(violations.get(0).endsWith("(ConsistentInvoice)"), violations.get(0));
    }
}
