/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import io.github.frikit.rdg.generator.GeneratorConfig;
import io.github.frikit.rdg.junit.RdgExtension;
import io.github.frikit.rdg.junit.RdgSeed;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

/** The same seed gives the same fixtures, and a failing test's seed replays the data it failed with. */
class SeededFixturesTest {

    private static final long PINNED = 20261130L;

    @Test
    @RdgSeed(PINNED)
    void aPinnedSeedGivesTheSameInvoices(GeneratorConfig config) {
        assertEquals(PINNED, config.getSeed().orElseThrow());

        List<Invoice> first = BillingFixtures.invoices(Country.FR, config).generateList(50);
        List<Invoice> second = BillingFixtures.invoices(Country.FR, config).generateList(50);

        assertEquals(first, second);
    }

    @Test
    @RdgSeed(text = "billing-domain")
    void aTextSeedPinsTheDataToo(GeneratorConfig config) {
        assertEquals(
                BillingFixtures.customers(Country.DE, config).generateList(20),
                BillingFixtures.customers(Country.DE, config).generateList(20));
    }

    @Test
    void anotherSeedGivesOtherInvoices() {
        List<Invoice> one = BillingFixtures.invoices(
                        Country.US, GeneratorConfig.builder().seed(1L).build())
                .generateList(20);
        List<Invoice> two = BillingFixtures.invoices(
                        Country.US, GeneratorConfig.builder().seed(2L).build())
                .generateList(20);

        assertNotEquals(one, two);
    }

    @Test
    void aFailingTestReportsItsSeedAndTheSeedReplaysItsInvoice() {
        InvoiceApprovalFixture.SEEN.clear();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        EngineExecutionResults failing = runCapturingStderr(stderr, Map.of());
        failing.testEvents().assertStatistics(stats -> stats.failed(1));
        String seed = reportedSeed(failing);
        assertTrue(
                stderr.toString(StandardCharsets.UTF_8).contains("Annotate it with @RdgSeed(" + seed + "L)"),
                "the extension prints how to pin the failing run: " + stderr);

        // On CI the same value is passed as RDG_JUNIT_SEED, or -Drdg.junit.seed for Maven, without editing the test.
        EngineExecutionResults replayed =
                runCapturingStderr(new ByteArrayOutputStream(), Map.of("rdg.junit.seed", seed));
        replayed.testEvents().assertStatistics(stats -> stats.failed(1));

        assertEquals(seed, reportedSeed(replayed));
        assertEquals(2, InvoiceApprovalFixture.SEEN.size());
        assertEquals(InvoiceApprovalFixture.SEEN.get(0), InvoiceApprovalFixture.SEEN.get(1));
    }

    private static EngineExecutionResults runCapturingStderr(
            ByteArrayOutputStream buffer, Map<String, String> configurationParameters) {
        PrintStream original = System.err;
        System.setErr(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            return EngineTestKit.engine("junit-jupiter")
                    .selectors(selectClass(InvoiceApprovalFixture.class))
                    // Runs the fixture although it is @Disabled, which keeps it out of the build's own test run.
                    .configurationParameter("junit.jupiter.conditions.deactivate", "org.junit.*DisabledCondition")
                    .configurationParameters(configurationParameters)
                    .execute();
        } finally {
            System.setErr(original);
        }
    }

    private static String reportedSeed(EngineExecutionResults results) {
        return results.allEvents().reportingEntryPublished().stream()
                .map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs())
                .filter(entries -> entries.containsKey(RdgExtension.REPORT_ENTRY_KEY))
                .map(entries -> entries.get(RdgExtension.REPORT_ENTRY_KEY))
                .findFirst()
                .orElseThrow();
    }

    /** An unpinned test that fails on its generated invoice, as a real one would on CI. */
    @Disabled("run by SeededFixturesTest through the JUnit Platform test kit")
    @ExtendWith(RdgExtension.class)
    static class InvoiceApprovalFixture {

        static final List<Invoice> SEEN = new CopyOnWriteArrayList<>();

        @Test
        void approvesTheInvoice(GeneratorConfig config) {
            Invoice invoice = BillingFixtures.invoices(Country.DE, config).generate();
            SEEN.add(invoice);
            fail("approval refused invoice " + invoice.invoiceNumber() + " of " + invoice.grossTotal() + " EUR");
        }
    }
}
