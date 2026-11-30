/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import io.github.frikit.rdg.examples.billing.validation.VatIdMatchesCountry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A customer an invoice is written to.
 *
 * @param firstName the given name
 * @param lastName the family name
 * @param email where invoices are sent
 * @param vatId the customer's VAT id, for a business in a country that has them; {@code null} for a consumer
 * @param billingAddress the address printed on the invoice, whose country decides the tax
 */
@VatIdMatchesCountry
public record Customer(
        @NotBlank @Size(max = 40) String firstName,
        @NotBlank @Size(max = 40) String lastName,
        @NotNull @Email @Size(max = 254) String email,

        @Pattern(regexp = "DE[0-9]{9}|FR[0-9A-Z]{2}[0-9]{9}") String vatId,

        @NotNull @Valid Address billingAddress) {}
