# Guide for AI coding agents

This file is for AI coding agents that change random-data-generator-java-examples. Read it before your first edit.

This repository holds showcases of the Java side of the random-data-generator family: small but real projects, each
in its own directory with its own build, whose tests show how a team uses
[random-data-generator-core](https://github.com/frikit/random-data-generator-core) and the modules of
[random-data-generator-java](https://github.com/frikit/random-data-generator-java). The owner runs it by hand; there
is no CI. Its readers rely on one promise above all: **every showcase builds and its tests really exercise the API
its README names**, so what a reader copies from it works.

## Rules that are never negotiable

1. **No AI attribution, anywhere.** No `Co-Authored-By` trailer, no "Generated with" line, and no mention of Claude,
   Codex, Copilot, ChatGPT or any other AI tool, or of an AI having written or reviewed the change, in commit
   messages, branch names, pull request titles or bodies, code, comments or docs. This file and `CLAUDE.md` are the
   only places that talk to agents.
2. **Conventional Commits**, one logical change per commit, factual messages with no trailers (`feat(billing-domain):`,
   `fix(api-contracts):`, `build(deps):`, `docs:`, `chore:`). Never change the git identity (`git config user.*`).
3. **Run `scripts/check.sh` before every commit.** It installs the pinned builds, checks that every showcase names
   them, and builds and tests every showcase from clean, formatting included.
4. **Never weaken a test to make it pass.** A showcase's tests are its demonstration: never lower a count, drop a
   validation, skip a check, or assert less than before. When a value the family generates changes, find out why.
5. **jqwik is not used.** No jqwik module, and no library that depends on it.
6. **Java 17 for the code.** Showcases compile for Java 17 (Gradle `options.release`, Maven
   `maven.compiler.release`) and build with JDK 21.
7. **No CI, no GitHub workflow, no Dependabot**, unless the owner asks for one.
8. **Ask before you:** add or remove a showcase, add a dependency or upgrade one, move the pins, or change what a
   showcase demonstrates. Stop and report instead of guessing.
9. **Work on a branch and open a pull request.** Never push to `main` directly, and never force-push a shared branch.

## Repository layout

| Path | What it is |
| --- | --- |
| `billing-domain/` | Gradle showcase: a billing model with Jakarta Bean Validation constraints; `BillingFixtures` holds its fixtures |
| `api-contracts/` | Maven showcase: JSON Schema contracts under `src/test/resources/contracts`, generated payloads validated against them |
| `scripts/check.sh` | The gate |
| `scripts/install_core.sh`, `scripts/install_java.sh` | Build the pinned commits and install them into Maven local |
| `scripts/verify_pins.sh` | Fails when a showcase's build names other versions than the pins |
| `gradle.properties` | The pins: `coreRevision`, `coreVersion`, `javaRevision`, `javaVersion` |
| `gradlew`, `gradle/wrapper/` | The wrapper every Gradle showcase runs with (`./gradlew -p <showcase>`) |

## Commands

```bash
export JAVA_HOME=/path/to/jdk-21
scripts/check.sh                                   # the gate; required before every commit
./gradlew -p billing-domain check                  # one Gradle showcase
./gradlew -p billing-domain spotlessApply          # format it
mvn -f api-contracts/pom.xml verify                # one Maven showcase
mvn -f api-contracts/pom.xml spotless:apply        # format it
# replay a failing test with the seed it printed (the override also replaces @RdgSeed, so name the class)
RDG_JUNIT_SEED=<seed> ./gradlew -p billing-domain test --tests '<the failing test class>' --rerun
```

## How to work

- **Reading the API.** Use the family's documentation and the public API of the pinned commits, not memory. Where the
  library does not do what a showcase needs, say so in the showcase's README and handle it in the open (an override,
  a rule), never by hiding it.
- **Adding a showcase** (after the owner agrees):
  1. A new directory with its own build that works on its own: `settings.gradle.kts`, `build.gradle.kts` and
     `gradle.properties` copied from `billing-domain` for Gradle (keep the settings guard and the `exclusiveContent`
     filter, listing only the family's modules it uses), or a POM like `api-contracts`' for Maven.
  2. The family's versions in the build, equal to the pins; add a line for the showcase to `scripts/verify_pins.sh`.
  3. A `README.md`: what the project is, what each test shows, which API it uses, and what the library does not do
     for it.
  4. Tests that generate many objects and judge them with something independent of the library (a validator, a
     parser, a recalculation), plus at least one that shows the check refuses bad data.
  5. A step in `scripts/check.sh`, a row in the README's showcase table and in the layout tables here.
- **Moving the pins:** change `coreRevision` and `coreVersion` (`1.0.0-dev.<first 12 characters>`), or `javaRevision`
  and `javaVersion`, together, in `gradle.properties` and in every showcase's build; the java commit must pin the same
  core commit. Both commits must be on their repository's `main`.
- **Seeds.** Tests that are not pinned run with a new seed each time. A test must pass for every seed; if it fails,
  replay the printed seed and fix the cause.

## Definition of done

- [ ] `scripts/check.sh` passes and prints `All checks passed.`
- [ ] Every new test exercises the API its showcase's README names, with assertions on generated data.
- [ ] The README of each changed showcase, and the root README, say what changed.
- [ ] No new dependency without the owner's agreement; every version is the latest stable on Maven Central when added.
- [ ] Commit messages and the pull request follow rules 1 and 2.
