# random-data-generator-java-examples

Showcases of the Java side of the random-data-generator family: small but real projects that use
[random-data-generator-core](https://github.com/frikit/random-data-generator-core) and the JUnit extension of
[random-data-generator-java](https://github.com/frikit/random-data-generator-java) the way a team would. Each
showcase is a directory with its own build and a README that says what it shows and which API it uses; its tests are
the demonstration.

- **Documentation of the Java API:** [frikit.github.io/random-data-generator-core/java/](https://frikit.github.io/random-data-generator-core/java/)
- **Status:** nothing of the family is on Maven Central yet; the first release will be 0.1.0. Until then, the
  showcases build against pinned development builds (`0.1.0-dev.<commit>`) that the scripts below build from source
  and install into Maven local. Once the family is on Maven Central, the builds name the released versions and the
  install scripts go.

## Showcases

| Showcase | Build | What it shows | API |
| --- | --- | --- | --- |
| [billing-domain](billing-domain/) | Gradle (Kotlin DSL), Java 17 | A billing library whose model carries Jakarta Bean Validation constraints: 500 invoices generated from the constraints, checked by Hibernate Validator; customers of the United States, Germany and France; seeded fixtures and the replay of a failing test's data; rules for the invariants that span fields | `ObjectGenerator`, `ObjectFaker`, `GeneratorConfig`, `Generators`, `RdgExtension`, `@RdgSeed` |
| [api-contracts](api-contracts/) | Maven, Java 17 | Contract-first API payloads: hand-written JSON Schema files for a customer and an order, 300 generated payloads per schema and seed validated against the same files with format assertions on, and broken payloads that the validation refuses | `SchemaParser.fromJsonSchema`, `Schema.toJsonLines` |

## Running

Needs JDK 21 or later (the showcases compile for Java 17), Maven on `PATH`, and the sibling checkouts
`../random-data-generator-core` and `../random-data-generator-java`, or network access to clone them from GitHub.

```bash
export JAVA_HOME=/path/to/jdk-21
scripts/check.sh          # installs the pins, then builds and tests every showcase from clean
```

One showcase at a time, once the pins are installed:

```bash
scripts/install_core.sh && scripts/install_java.sh
./gradlew -p billing-domain check
mvn -f api-contracts/pom.xml verify
```

## The pins

[`gradle.properties`](gradle.properties) pins the development builds every showcase uses:

| Property | What it is |
| --- | --- |
| `coreRevision`, `coreVersion` | The commit of random-data-generator-core, and its version `0.1.0-dev.<first 12 characters>` |
| `javaRevision`, `javaVersion` | The commit of random-data-generator-java (its `jackson`, `junit` and `spring-boot-starter` modules), and its version |

- `scripts/install_core.sh` and `scripts/install_java.sh` build those commits from a fresh clone and install them into
  Maven local, recording the commit and each jar's SHA-256 beside the jar. They do nothing when the recorded jars are
  already there.
- The java commit must pin the same core commit, because a showcase cannot take two versions of core: the pins move
  core first, then java, then this repository.
- Each showcase names the versions in its own build, as a consumer project does. `scripts/verify_pins.sh` fails when
  one differs from the pins.
- A Gradle showcase takes only the family's modules from Maven local, and refuses a jar that the scripts did not
  install.

## Repository layout

| Path | What it is |
| --- | --- |
| `billing-domain/` | The Bean Validation showcase (Gradle) |
| `api-contracts/` | The JSON Schema contract showcase (Maven) |
| `scripts/` | `check.sh` (the gate), `install_core.sh`, `install_java.sh`, `verify_pins.sh`, `require_java21.sh` |
| `gradle.properties` | The pins |
| `gradlew`, `gradle/wrapper/` | The Gradle wrapper the Gradle showcases share |

## License

MIT; see [LICENSE](LICENSE).
