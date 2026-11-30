/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import io.github.frikit.rdg.generator.Generator;
import io.github.frikit.rdg.generator.GeneratorConfig;
import io.github.frikit.rdg.generator.Generators;
import io.github.frikit.rdg.generator.RandomDataGenerator;
import io.github.frikit.rdg.generator.base.BigDecimalGenerator;
import io.github.frikit.rdg.generator.object.ObjectFaker;
import io.github.frikit.rdg.generator.object.ObjectGenerationSemanticMode;
import java.math.BigDecimal;

/**
 * The fixtures of the billing domain: customers and invoices of one country, from a seeded configuration.
 *
 * <p>The Bean Validation constraints on the model give most values. What they cannot say is added here:
 *
 * <ul>
 *   <li>Realistic names and product descriptions in the country's language. A constraint such as {@code @NotBlank}
 *       on {@code firstName} wins over the field's name, so without an override it gets random letters.
 *   <li>Unit prices in a shop's range, narrower than the constraints allow. They have two decimal places, as the
 *       constraints' bounds do.
 *   <li>The invariants of {@code @ConsistentInvoice} and {@code @VatIdMatchesCountry}, which span fields.
 * </ul>
 *
 * <p>Every generator added here is seeded from a stream of the configuration, so the same seed gives the same
 * fixtures.
 */
final class BillingFixtures {

    /** The fixtures' unit prices: a narrower range than {@code InvoiceLine} allows, as a shop's catalogue has. */
    static final BigDecimal LOWEST_PRICE = new BigDecimal("1.00");

    static final BigDecimal HIGHEST_PRICE = new BigDecimal("2500.00");
    static final int DAYS_TO_PAY = 30;

    private BillingFixtures() {}

    /**
     * The configuration of a country's fixtures: the country's locale, the address fields of one real place
     * ({@code STRICT} semantic mode lets the address of the locale fill constrained fields), and an override for
     * each value the constraints cannot give.
     */
    static GeneratorConfig billingConfig(Country country, GeneratorConfig seeded) {
        GeneratorConfig local = seeded.toBuilder().locale(country.locale()).build();
        RandomDataGenerator streams = RandomDataGenerator.of(local);
        Generator<String> vatIds = country.vatIdPattern()
                .<Generator<String>>map(
                        pattern -> Generators.ofRegex(pattern.pattern(), streams.streamConfig("billing.vat-id")))
                .orElse(() -> null);
        var products = Generators.ofCommerce(streams.streamConfig("billing.product"));
        return local.toBuilder()
                .objectSemanticMode(ObjectGenerationSemanticMode.STRICT)
                .objectOverride(
                        Customer.class, "firstName", Generators.ofFirstName(streams.streamConfig("billing.first-name")))
                .objectOverride(
                        Customer.class, "lastName", Generators.ofLastName(streams.streamConfig("billing.last-name")))
                .objectOverride(Customer.class, "vatId", vatIds)
                .objectOverride(Address.class, "country", () -> country)
                .objectOverride(InvoiceLine.class, "description", products::generateProductName)
                .objectOverride(
                        InvoiceLine.class,
                        "unitPrice",
                        new BigDecimalGenerator(
                                LOWEST_PRICE, HIGHEST_PRICE, 2, streams.streamConfig("billing.unit-price")))
                .objectOverride(Invoice.class, "currency", country::currency)
                .build();
    }

    /** Customers of a country. */
    static ObjectFaker<Customer> customers(Country country, GeneratorConfig seeded) {
        return new ObjectFaker<>(Customer.class, billingConfig(country, seeded));
    }

    /**
     * Invoices to customers of a country, whose totals and due date follow from the rest of the invoice. These are
     * dependent rules: they run on the generated invoice, in the order they are registered.
     */
    static ObjectFaker<Invoice> invoices(Country country, GeneratorConfig seeded) {
        return new ObjectFaker<>(Invoice.class, billingConfig(country, seeded))
                .ruleFor(Invoice::dueDate, invoice -> invoice.issueDate().plusDays(DAYS_TO_PAY))
                .ruleFor(
                        Invoice::netTotal,
                        invoice -> InvoiceTotals.of(invoice.lines(), country).net())
                .ruleFor(
                        Invoice::taxTotal,
                        invoice -> InvoiceTotals.of(invoice.lines(), country).tax())
                .ruleFor(
                        Invoice::grossTotal,
                        invoice -> InvoiceTotals.of(invoice.lines(), country).gross());
    }
}
