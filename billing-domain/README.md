# billing-domain

A plain Java library, the kind a billing team keeps beside its services: invoices with lines, written to customers in
the United States, Germany and France, each country with its own currency, standard tax rate and VAT id format. The
model carries its rules as Jakarta Bean Validation constraints, and its tests need hundreds of valid invoices.

Gradle (Kotlin DSL), compiled for Java 17, built with JDK 21. It builds on its own:

```bash
../scripts/install_core.sh && ../scripts/install_java.sh   # the pinned development builds, once
../gradlew check                                           # or, from the repository root: ./gradlew -p billing-domain check
```

## The model

| Type | Constraints |
| --- | --- |
| `Invoice` | `@NotBlank @Pattern` number, `@PastOrPresent` issue date, `@Valid` customer, `@NotEmpty @Size(max = 20)` lines of `@NotNull @Valid` elements, `@Pattern` currency, `@PositiveOrZero @Digits(integer = 10, fraction = 2)` totals; class-level `@ConsistentInvoice` |
| `InvoiceLine` | `@NotBlank @Size` description, `@Positive @Max(100)` quantity, `@DecimalMin @DecimalMax @Digits(integer = 5, fraction = 2)` unit price |
| `Customer` | `@NotBlank @Size` names, `@Email @Size` email, `@Pattern` VAT id, `@Valid` billing address; class-level `@VatIdMatchesCountry` |
| `Address` | `@NotBlank @Size` street and city, `@Pattern` postal code, `@NotNull` country |
| `Country` | `US`, `DE`, `FR`: locale, currency, standard tax rate (0 %, 19 %, 20 %) and VAT id format |

`@ConsistentInvoice` and `@VatIdMatchesCountry` are the domain's own constraints: the totals are the sum of the
lines plus the tax of the customer's country, the currency is that country's, payment is not due before the invoice
is issued, and a VAT id has the format of the customer's country.

## What the tests show

| Test | Shows | API |
| --- | --- | --- |
| `ConstraintDrivenGenerationTest` | 500 invoices from the constraints alone break none of the constraints that object generation reads, checked by Hibernate Validator; what is left over is `@Digits` and the two class-level constraints | `ObjectGenerator`, `RdgExtension`, an injected `GeneratorConfig` |
| `InvoiceFixturesTest` | 500 invoices per country with no violation at all, totals recalculated independently, a test that refines the fixture with its own lines, and a tampered total that the validator refuses | `ObjectFaker` dependent and root rules, `GeneratorConfig` field overrides, `@ParameterizedTest` with an injected configuration |
| `LocaleAwareCustomersTest` | Customers of three countries: real names, VAT ids of their country, street addresses with the house number where the country puts it, and cities no other country shares | `GeneratorConfig.locale`, `ObjectGenerationSemanticMode.STRICT`, `Generators.ofFirstName`, `ofLastName`, `ofRegex`, `ofCommerce` |
| `SeededFixturesTest` | A pinned seed gives the same invoices; another seed gives others; a failing test prints its seed, and running it again with that seed regenerates the invoice it failed on | `@RdgSeed`, `rdg.junit.seed`, `RdgExtension.REPORT_ENTRY_KEY` |

The fixtures live in one place, `BillingFixtures`, and every generator they add is seeded from a named stream of the
test's configuration (`RandomDataGenerator.streamConfig`), so the same seed gives the same customers and invoices.

## What the constraints do not give

Object generation reads 21 Bean Validation constraints and lets them win over a field's name. Three things follow,
and `BillingFixtures` handles each:

- **A constraint replaces a field's realistic value.** `@NotBlank` on `firstName` gives random letters, where an
  unconstrained `firstName` gets a name of the locale. The fixtures override the names and the line descriptions
  with the locale's generators. `STRICT` semantic mode brings back the address: its coherence pass writes one real
  place of the locale (street, city, postal code) into the constrained fields where the constraints allow it.
- **`@Digits` is not read.** A `BigDecimal` bounded by `@DecimalMin` and `@DecimalMax` can have many decimal places,
  so the fixtures give unit prices with two (`BigDecimalGenerator` with a scale).
- **Invariants that span fields are the domain's.** The totals, the due date, the currency and the VAT id come from
  rules and overrides that follow the other fields. Rules and overrides are not checked against the constraints,
  so every test validates what they produce too.

Two more things about this data, so that no test relies on them:

- **Every invoice has the same issue date**, yesterday: the `@PastOrPresent` date is one fixed day in this core
  version, so the fixtures' invoices differ in everything but that date.
- **Emails drop accented letters** rather than transliterate them: a customer named Jérôme Dufour gets
  `jrme.dufour@…`, and Petra Groß gets `petra.gro@…`. Street names and product names come from the locale's word
  lists, not from its grammar (`8411 Prairie voie`, `Robust Holz Stuhl`).

## Running one test with a seed

A failing test prints its seed and replay commands. To run it again with the same data:

```bash
RDG_JUNIT_SEED=<the printed seed> ../gradlew test --tests 'io.github.frikit.rdg.examples.billing.InvoiceFixturesTest' --rerun
```
