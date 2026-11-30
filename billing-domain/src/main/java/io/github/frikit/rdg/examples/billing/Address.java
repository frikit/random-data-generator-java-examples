/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A postal address.
 *
 * @param streetAddress the street and house number, in the country's order
 * @param city the town or city
 * @param postalCode a five-digit postal code, which all three countries use, or a US ZIP+4 code
 * @param country the country
 */
public record Address(
        @NotBlank @Size(max = 100) String streetAddress,
        @NotBlank @Size(max = 60) String city,
        @NotBlank @Pattern(regexp = "[0-9]{5}(-[0-9]{4})?") String postalCode,
        @NotNull Country country) {}
