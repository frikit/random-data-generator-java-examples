/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * The totals of an invoice, calculated from its lines and the tax of its country.
 *
 * @param net the sum of the lines' net amounts
 * @param tax the tax on the net total at the country's standard rate, rounded half up to the cent
 * @param gross the net total plus the tax
 */
public record InvoiceTotals(BigDecimal net, BigDecimal tax, BigDecimal gross) {

    /**
     * Calculates the totals of invoice lines billed to a country.
     *
     * @param lines the invoice lines
     * @param country the country whose standard tax rate applies
     * @return the totals, each with two decimal places
     */
    public static InvoiceTotals of(List<InvoiceLine> lines, Country country) {
        BigDecimal net = lines.stream()
                .map(InvoiceLine::netAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = net.multiply(country.standardTaxRate()).setScale(2, RoundingMode.HALF_UP);
        return new InvoiceTotals(net, tax, net.add(tax));
    }
}
