/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.networknt.schema.Error;
import io.github.frikit.rdg.generator.GeneratorConfig;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The validation bites: a generated payload broken in one place is refused, for the right keyword at the right place.
 * The format breaks show that format assertions are on.
 */
class BrokenPayloadsTest {

    private static final GeneratorConfig CONFIG =
            GeneratorConfig.builder().seed(11L).build();

    static Stream<Arguments> brokenPayloads() {
        return Stream.of(
                broken(Contract.CUSTOMER, "id is no UUID", "format", "/id", c -> c.put("id", "not-a-uuid")),
                broken(Contract.CUSTOMER, "email has no @", "format", "/email", c -> c.put("email", "ada.example.com")),
                broken(
                        Contract.CUSTOMER,
                        "createdAt is no date-time",
                        "format",
                        "/createdAt",
                        c -> c.put("createdAt", "2026-13-01T10:00:00Z")),
                broken(
                        Contract.CUSTOMER,
                        "dateOfBirth is no date",
                        "format",
                        "/dateOfBirth",
                        c -> c.put("dateOfBirth", "1990-02-30")),
                broken(Contract.CUSTOMER, "status is unknown", "enum", "/status", c -> c.put("status", "DELETED")),
                broken(Contract.CUSTOMER, "email is missing", "required", "", c -> c.remove("email")),
                broken(
                        Contract.CUSTOMER,
                        "a property the contract does not name",
                        "additionalProperties",
                        "",
                        c -> c.put("password", "hunter2")),
                broken(
                        Contract.CUSTOMER,
                        "postal code of letters",
                        "pattern",
                        "/address/postalCode",
                        c -> ((ObjectNode) c.get("address")).put("postalCode", "ABCDE")),
                broken(
                        Contract.CUSTOMER,
                        "a repeated tag",
                        "uniqueItems",
                        "/tags",
                        c -> c.putArray("tags").add("vip").add("vip")),
                broken(
                        Contract.ORDER,
                        "a price in tenths of a cent",
                        "multipleOf",
                        "/lines/0/unitPrice",
                        o -> firstLine(o).put("unitPrice", new BigDecimal("12.345"))),
                broken(
                        Contract.ORDER,
                        "a quantity of zero",
                        "minimum",
                        "/lines/0/quantity",
                        o -> firstLine(o).put("quantity", 0)),
                broken(
                        Contract.ORDER,
                        "a quantity as a string",
                        "type",
                        "/lines/0/quantity",
                        o -> firstLine(o).put("quantity", "2")),
                broken(Contract.ORDER, "no lines", "minItems", "/lines", o -> o.putArray("lines")),
                broken(Contract.ORDER, "an unknown currency", "enum", "/currency", o -> o.put("currency", "GBP")),
                broken(
                        Contract.ORDER,
                        "a tracking URL that is no URI",
                        "format",
                        "/shipping/trackingUrl",
                        o -> ((ObjectNode) o.get("shipping")).put("trackingUrl", "not a uri")));
    }

    private static Arguments broken(
            Contract contract, String change, String keyword, String location, Consumer<ObjectNode> mutation) {
        return Arguments.of(contract, change, keyword, location, mutation);
    }

    private static ObjectNode firstLine(ObjectNode order) {
        return (ObjectNode) ((ArrayNode) order.get("lines")).get(0);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("brokenPayloads")
    void aBrokenPayloadIsRefused(
            Contract contract, String change, String keyword, String location, Consumer<ObjectNode> mutation) {
        ObjectNode payload = (ObjectNode) contract.payloads(CONFIG, 1).get(0);
        assertEquals(List.of(), contract.validate(payload), "the payload before it is broken");

        mutation.accept(payload);
        List<Error> errors = contract.validate(payload);

        assertTrue(
                errors.stream()
                        .anyMatch(error -> error.getKeyword().equals(keyword)
                                && error.getInstanceLocation().toString().equals(location)),
                () -> "expected " + keyword + " at '" + location + "', got " + describe(errors));
    }

    @Test
    void formatIsOnlyAnAnnotationUnlessTheValidatorAssertsIt() {
        ObjectNode customer = (ObjectNode) Contract.CUSTOMER.payloads(CONFIG, 1).get(0);
        customer.put("id", "not-a-uuid");
        customer.put("email", "ada.example.com");

        assertEquals(List.of(), Contract.CUSTOMER.withoutFormatAssertions().validate(customer));
        assertEquals(
                2, Contract.CUSTOMER.validate(customer).size(), () -> describe(Contract.CUSTOMER.validate(customer)));
    }

    @Test
    void optionalPropertiesAreAlwaysGeneratedAndTheContractAllowsLeavingThemOut() {
        // SchemaParser gives every record every property, required or not. Payloads without one are written by
        // hand from a generated one, as here.
        for (JsonNode order : Contract.ORDER.payloads(CONFIG, 100)) {
            assertTrue(order.has("couponCode"), order::toString);
            ObjectNode withoutCoupon = ((ObjectNode) order).deepCopy();
            withoutCoupon.remove("couponCode");
            assertEquals(List.of(), Contract.ORDER.validate(withoutCoupon));
        }
    }

    private static String describe(List<Error> errors) {
        return errors.stream()
                .map(error -> error.getKeyword() + " at '" + error.getInstanceLocation() + "': " + error.getMessage())
                .collect(Collectors.joining("; ", "[", "]"));
    }
}
