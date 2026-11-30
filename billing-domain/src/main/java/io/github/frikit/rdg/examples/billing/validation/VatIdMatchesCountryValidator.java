/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing.validation;

import io.github.frikit.rdg.examples.billing.Customer;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Checks {@link VatIdMatchesCountry}; a missing address or country is left to the field constraints. */
public final class VatIdMatchesCountryValidator implements ConstraintValidator<VatIdMatchesCountry, Customer> {

    @Override
    public boolean isValid(Customer customer, ConstraintValidatorContext context) {
        if (customer == null
                || customer.vatId() == null
                || customer.billingAddress() == null
                || customer.billingAddress().country() == null) {
            return true;
        }
        boolean valid = customer.billingAddress()
                .country()
                .vatIdPattern()
                .map(pattern -> pattern.matcher(customer.vatId()).matches())
                .orElse(false);
        if (!valid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("vatId")
                    .addConstraintViolation();
        }
        return valid;
    }
}
