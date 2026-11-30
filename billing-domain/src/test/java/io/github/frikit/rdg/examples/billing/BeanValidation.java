/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.hibernate.validator.HibernateValidator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;

/** Hibernate Validator, the reference implementation, as the independent judge of generated objects. */
final class BeanValidation {

    // The parameter interpolator needs no Jakarta Expression Language implementation on the class path.
    private static final ValidatorFactory FACTORY = Validation.byProvider(HibernateValidator.class)
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory();

    private BeanValidation() {}

    static Validator validator() {
        return FACTORY.getValidator();
    }

    /** Every violation of every object, each as {@code path: message (constraint)}. */
    static <T> List<String> violations(Collection<T> objects) {
        Validator validator = validator();
        return objects.stream()
                .flatMap(object -> validator.validate(object).stream())
                .map(BeanValidation::describe)
                .collect(Collectors.toList());
    }

    static String describe(ConstraintViolation<?> violation) {
        return violation.getPropertyPath() + ": " + violation.getMessage() + " ("
                + violation
                        .getConstraintDescriptor()
                        .getAnnotation()
                        .annotationType()
                        .getSimpleName() + ")";
    }
}
