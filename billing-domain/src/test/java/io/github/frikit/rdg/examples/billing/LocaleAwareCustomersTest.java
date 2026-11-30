/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.frikit.rdg.generator.GeneratorConfig;
import io.github.frikit.rdg.junit.RdgExtension;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Customers in the United States, Germany and France, each from their own country's data. */
@ExtendWith(RdgExtension.class)
class LocaleAwareCustomersTest {

    private static final int CUSTOMERS = 200;

    @ParameterizedTest
    @EnumSource(Country.class)
    void customersOfEveryCountryAreValid(Country country, GeneratorConfig config) {
        List<Customer> customers = BillingFixtures.customers(country, config).generateList(CUSTOMERS);

        assertEquals(List.of(), BeanValidation.violations(customers));
        for (Customer customer : customers) {
            assertEquals(country, customer.billingAddress().country());
            // Real given and family names, not the random letters a bare @NotBlank would give.
            assertTrue(customer.firstName().matches("\\p{Lu}[\\p{L}' .-]*"), customer.firstName());
            assertTrue(customer.lastName().matches("\\p{Lu}[\\p{L}' .-]*"), customer.lastName());
        }
    }

    @Test
    void vatIdsFollowTheCountry(GeneratorConfig config) {
        for (Customer customer : BillingFixtures.customers(Country.DE, config).generateList(CUSTOMERS)) {
            assertTrue(customer.vatId().matches("DE[0-9]{9}"), customer.vatId());
        }
        for (Customer customer : BillingFixtures.customers(Country.FR, config).generateList(CUSTOMERS)) {
            assertTrue(customer.vatId().matches("FR[0-9A-Z]{2}[0-9]{9}"), customer.vatId());
        }
        for (Customer customer : BillingFixtures.customers(Country.US, config).generateList(CUSTOMERS)) {
            assertNull(customer.vatId(), "the United States have no VAT ids");
        }
    }

    @Test
    void streetAddressesAreWrittenTheWayEachCountryWritesThem(GeneratorConfig config) {
        // The house number comes after the street in Germany and before it in the United States and France.
        for (Customer customer : BillingFixtures.customers(Country.DE, config).generateList(CUSTOMERS)) {
            String street = customer.billingAddress().streetAddress();
            assertTrue(street.matches("\\D+ [0-9]+\\w*"), street);
        }
        for (Country country : List.of(Country.US, Country.FR)) {
            for (Customer customer : BillingFixtures.customers(country, config).generateList(CUSTOMERS)) {
                String street = customer.billingAddress().streetAddress();
                assertTrue(street.matches("[0-9]+\\w* \\D+"), country + ": " + street);
            }
        }
    }

    @Test
    void eachCountryHasItsOwnCities(GeneratorConfig config) {
        Map<Country, Set<String>> cities = new EnumMap<>(Country.class);
        for (Country country : Country.values()) {
            cities.put(
                    country,
                    BillingFixtures.customers(country, config).generateList(CUSTOMERS).stream()
                            .map(customer -> customer.billingAddress().city())
                            .collect(Collectors.toSet()));
        }

        for (Country country : Country.values()) {
            assertTrue(cities.get(country).size() > 20, country + " has few cities: " + cities.get(country));
            for (Country other : Country.values()) {
                if (other != country) {
                    Set<String> shared = new HashSet<>(cities.get(country));
                    shared.retainAll(cities.get(other));
                    assertEquals(Set.of(), shared, country + " and " + other + " share cities");
                }
            }
        }
    }
}
