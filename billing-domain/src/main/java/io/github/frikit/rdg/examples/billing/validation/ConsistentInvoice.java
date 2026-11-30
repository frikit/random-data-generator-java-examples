/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The invariants of an invoice that span its fields: the currency is the customer country's, the totals agree with
 * the lines and that country's tax, and payment is not due before the invoice was issued. Each broken invariant is
 * reported on the property that breaks it.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ConsistentInvoiceValidator.class)
public @interface ConsistentInvoice {

    /** The message of a violation. */
    String message() default "is inconsistent with the rest of the invoice";

    /** The validation groups. */
    Class<?>[] groups() default {};

    /** The payload. */
    Class<? extends Payload>[] payload() default {};
}
