# api-contracts

Contract-first tests of an API's JSON payloads. The API's two payloads, a customer and an order, are described by
hand-written JSON Schema files, the contract that the API and its clients agree on. The tests generate payloads from
those same files with random-data-generator and check every one against them with an independent JSON Schema
validator, so the test data can never drift from the contract.

Maven, Java 17, standalone POM. It takes random-data-generator-core from Maven local (the pinned development
version, until core is on Maven Central) and everything else from Maven Central:

```bash
../scripts/install_core.sh   # the pinned development build of core, once
mvn verify                   # or, from the repository root: mvn -f api-contracts/pom.xml verify
```

## The contracts

| File | Payload |
| --- | --- |
| [`customer.schema.json`](src/test/resources/contracts/customer.schema.json) | A customer: UUID, email, names, E.164 phone, date of birth, `date-time` of creation, status enum, a nullable company, a nested address, unique tags |
| [`order.schema.json`](src/test/resources/contracts/order.schema.json) | An order: UUIDs, order number pattern, `date-time`, status and currency enums, an optional coupon code, 1 to 10 lines with whole-cent prices (`multipleOf: 0.01`), a total, and shipping with a tracking URI and an address |

Both are Draft 2020-12 and self-contained: the order inlines its address rather than referring to the customer's,
because `SchemaParser` reads no `$ref`.

## What the tests show

| Test | Shows | API |
| --- | --- | --- |
| `GeneratedPayloadsTest` | 300 payloads per contract and seed, for three seeds, all accepted by the validator with format assertions on; the formats, enums, ranges and whole cents checked again without the validator; the same seed gives the same payloads | `SchemaParser.fromJsonSchema`, `Schema.toJsonLines`, `GeneratorConfig.seed` |
| `BrokenPayloadsTest` | A generated payload broken in one place is refused, each for the right keyword at the right place: format (uuid, email, date-time, date, uri), enum, required, additionalProperties, pattern, uniqueItems, multipleOf, minimum, type, minItems; format is only an annotation unless the validator asserts it; optional properties may be left out | `com.networknt:json-schema-validator` 3.0.9 |

## What to know about generating from a JSON Schema

- `SchemaParser.fromJsonSchema` reads a deliberately small subset: no `$ref`, `allOf`, `anyOf`, `oneOf`, `if`, or
  `prefixItems`. An unsupported keyword fails while the schema is parsed, with its path, so a contract that uses one
  fails the tests at once rather than generating loose data.
- Every record holds every property, required or not. A payload without an optional property, such as an order
  without `couponCode`, is written from a generated one, as `BrokenPayloadsTest` does.
- A plain `{"type": "string"}` whose name the generator knows, such as `firstName`, `city` or `street`, gets a
  realistic value. Give it a length bound, even a generous `maxLength: 40`, and it gets random letters instead, as
  `firstName`, `city` and `street` do in these contracts. A `format` or a `pattern` gives values of that shape.
- A `format: date` is any date, so a `dateOfBirth` can lie in the future and a `createdAt` far ahead; the contract
  does not say otherwise, and neither does the generated data.
- A contract cannot say that the total is the sum of the lines, so neither can the generated data; the
  `billing-domain` showcase shows rules for such invariants.
