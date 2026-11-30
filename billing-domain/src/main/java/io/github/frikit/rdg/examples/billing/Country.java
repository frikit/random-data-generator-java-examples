/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** The countries this billing domain sells to, with the tax and identifier rules that differ between them. */
public enum Country {
    /** The United States have no federal VAT; state sales tax is outside this domain, so no tax is charged. */
    US(Locale.US, "USD", new BigDecimal("0.00"), null),
    /** Germany: 19 % standard VAT; a VAT id (USt-IdNr.) is {@code DE} and nine digits. */
    DE(Locale.GERMANY, "EUR", new BigDecimal("0.19"), "DE[0-9]{9}"),
    /** France: 20 % standard VAT; a VAT id is {@code FR}, a two-character key and the nine-digit SIREN. */
    FR(Locale.FRANCE, "EUR", new BigDecimal("0.20"), "FR[0-9A-Z]{2}[0-9]{9}");

    private final Locale locale;
    private final String currency;
    private final BigDecimal standardTaxRate;
    private final Pattern vatIdPattern;

    Country(Locale locale, String currency, BigDecimal standardTaxRate, String vatIdPattern) {
        this.locale = locale;
        this.currency = currency;
        this.standardTaxRate = standardTaxRate;
        this.vatIdPattern = vatIdPattern == null ? null : Pattern.compile(vatIdPattern);
    }

    /** The locale of the country's customers. */
    public Locale locale() {
        return locale;
    }

    /** The ISO 4217 code of the currency invoices to this country are written in. */
    public String currency() {
        return currency;
    }

    /** The standard tax rate as a fraction, such as {@code 0.19} for 19 %. */
    public BigDecimal standardTaxRate() {
        return standardTaxRate;
    }

    /** The format of a VAT id in this country, or empty where the country has no VAT ids. */
    public Optional<Pattern> vatIdPattern() {
        return Optional.ofNullable(vatIdPattern);
    }
}
