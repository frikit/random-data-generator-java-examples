/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.contracts;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.frikit.rdg.generator.GeneratorConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

/** Payloads generated from each contract meet that contract, as an independent validator judges it. */
class GeneratedPayloadsTest {

    private static final int PAYLOADS = 300;

    static Stream<Arguments> contractsAndSeeds() {
        return Stream.of(Contract.CUSTOMER, Contract.ORDER)
                .flatMap(contract -> Stream.of(1L, 42L, 20261130L).map(seed -> Arguments.of(contract, seed)));
    }

    private static GeneratorConfig seeded(long seed) {
        return GeneratorConfig.builder().seed(seed).locale(Locale.US).build();
    }

    @ParameterizedTest(name = "{0} contract, seed {1}")
    @MethodSource("contractsAndSeeds")
    void everyGeneratedPayloadMeetsItsContract(Contract contract, long seed) {
        List<JsonNode> payloads = contract.payloads(seeded(seed), PAYLOADS);

        assertEquals(PAYLOADS, payloads.size());
        List<String> refused = new ArrayList<>();
        for (JsonNode payload : payloads) {
            if (!contract.validate(payload).isEmpty()) {
                refused.add(contract.validate(payload) + " in " + payload);
            }
        }
        assertEquals(List.of(), refused);
    }

    @Test
    void customerValuesHaveTheirFormatsWithoutTakingTheValidatorsWord() {
        for (JsonNode customer : Contract.CUSTOMER.payloads(seeded(7L), PAYLOADS)) {
            assertDoesNotThrow(() -> UUID.fromString(customer.get("id").asString()));
            assertDoesNotThrow(
                    () -> OffsetDateTime.parse(customer.get("createdAt").asString()));
            assertDoesNotThrow(() -> LocalDate.parse(customer.get("dateOfBirth").asString()));
            assertTrue(customer.get("email").asString().matches("[^@\\s]+@[^@\\s]+\\.[a-z]+"), customer::toString);
            assertTrue(customer.get("phone").asString().matches("\\+[1-9][0-9]{7,14}"), customer::toString);
            assertTrue(List.of("ACTIVE", "SUSPENDED", "CLOSED")
                    .contains(customer.get("status").asString()));
            assertTrue(customer.get("marketingOptIn").isBoolean());
            assertTrue(
                    customer.get("company").isNull() || customer.get("company").isString(), customer::toString);
            Set<String> tags = new HashSet<>();
            customer.get("tags").forEach(tag -> tags.add(tag.asString()));
            assertEquals(customer.get("tags").size(), tags.size(), "unique tags: " + customer.get("tags"));
        }
    }

    @Test
    void orderAmountsAreWholeCentsWithoutTakingTheValidatorsWord() {
        for (JsonNode order : Contract.ORDER.payloads(seeded(7L), PAYLOADS)) {
            JsonNode lines = order.get("lines");
            assertTrue(lines.size() >= 1 && lines.size() <= 10, order::toString);
            for (JsonNode line : lines) {
                BigDecimal unitPrice = line.get("unitPrice").decimalValue();
                assertTrue(unitPrice.signum() > 0, order::toString);
                assertTrue(unitPrice.compareTo(new BigDecimal("10000")) <= 0, order::toString);
                assertTrue(unitPrice.stripTrailingZeros().scale() <= 2, "whole cents: " + unitPrice);
                int quantity = line.get("quantity").intValue();
                assertTrue(line.get("quantity").isIntegralNumber() && quantity >= 1 && quantity <= 99);
            }
            assertTrue(order.get("total").decimalValue().stripTrailingZeros().scale() <= 2, order::toString);
            assertTrue(order.get("orderNumber").asString().matches("ORD-[0-9]{8}"), order::toString);
        }
    }

    @Test
    void theSameSeedGivesTheSamePayloads() {
        assertEquals(
                Contract.ORDER.generator(seeded(99L)).toJsonLines(50),
                Contract.ORDER.generator(seeded(99L)).toJsonLines(50));
        assertNotEquals(
                Contract.ORDER.generator(seeded(99L)).toJsonLines(50),
                Contract.ORDER.generator(seeded(100L)).toJsonLines(50));
    }
}
