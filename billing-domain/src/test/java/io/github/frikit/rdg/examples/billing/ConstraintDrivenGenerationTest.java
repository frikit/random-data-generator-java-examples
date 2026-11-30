/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.frikit.rdg.generator.GeneratorConfig;
import io.github.frikit.rdg.generator.object.ObjectGenerator;
import io.github.frikit.rdg.junit.RdgExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Invoices generated from nothing but the model's Bean Validation constraints: a plain {@code ObjectGenerator} with
 * the seeded configuration that {@code RdgExtension} injects, no override and no rule.
 */
@ExtendWith(RdgExtension.class)
class ConstraintDrivenGenerationTest {

    private static final int INVOICES = 500;

    /**
     * The constraints that object generation cannot meet: the domain's own class-level constraints, whose invariants
     * span fields. {@code @Digits} is not among the constraints it reads either, but a {@code BigDecimal} keeps the
     * scale of its bounds, at least two places, so prices and totals meet it.
     */
    private static final List<String> LEFT_TO_FIXTURES = List.of("ConsistentInvoice", "VatIdMatchesCountry");

    @Test
    void everyConstraintThatObjectGenerationReadsHolds(GeneratorConfig config) {
        List<Invoice> invoices = new ObjectGenerator<>(Invoice.class, config).generateList(INVOICES);

        List<String> violations = BeanValidation.violations(invoices).stream()
                .filter(violation ->
                        LEFT_TO_FIXTURES.stream().noneMatch(constraint -> violation.endsWith("(" + constraint + ")")))
                .collect(Collectors.toList());

        assertEquals(List.of(), violations, "violations of constraints that object generation reads");
    }

    @Test
    void theConstraintsShapeTheValues(GeneratorConfig config) {
        List<Invoice> invoices = new ObjectGenerator<>(Invoice.class, config).generateList(INVOICES);
        LocalDate today = LocalDate.now();

        for (Invoice invoice : invoices) {
            assertTrue(invoice.invoiceNumber().matches("INV-[0-9]{4}-[0-9]{6}"), invoice.invoiceNumber());
            assertTrue(!invoice.issueDate().isAfter(today), "issued in the future: " + invoice.issueDate());
            assertTrue(invoice.lines().size() >= 1 && invoice.lines().size() <= 20, "lines: " + invoice.lines());
            assertTrue(invoice.currency().matches("[A-Z]{3}"), invoice.currency());
            String postalCode = invoice.customer().billingAddress().postalCode();
            assertTrue(postalCode.matches("[0-9]{5}(-[0-9]{4})?"), postalCode);
            assertTrue(
                    invoice.customer().email().contains("@"), invoice.customer().email());
            for (InvoiceLine line : invoice.lines()) {
                assertTrue(line.quantity() >= 1 && line.quantity() <= 100, "quantity " + line.quantity());
                assertTrue(
                        line.unitPrice().compareTo(new BigDecimal("0.01")) >= 0
                                && line.unitPrice().compareTo(new BigDecimal("99999.99")) <= 0,
                        "unit price " + line.unitPrice());
            }
        }
    }

    @Test
    void whatTheConstraintsCannotSayIsLeftToTheFixtures(GeneratorConfig config) {
        List<Invoice> invoices = new ObjectGenerator<>(Invoice.class, config).generateList(INVOICES);

        Map<String, Long> violated = BeanValidation.violations(invoices).stream()
                .map(violation -> violation.substring(violation.lastIndexOf('(') + 1, violation.length() - 1))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        // Without BillingFixtures, totals disagree with their lines, and a VAT id need not belong to the customer's
        // country. If object generation learns one of these, this test fails, and the fixture's rule for it can go.
        for (String constraint : LEFT_TO_FIXTURES) {
            assertTrue(violated.getOrDefault(constraint, 0L) > 0, constraint + " never violated: " + violated);
        }
    }
}
