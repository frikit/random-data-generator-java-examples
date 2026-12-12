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
   only places that talk to agents; `llms.txt` is an index of the docs and says nothing else.
2. **Conventional Commits**, one logical change per commit, factual messages with no trailers (`feat(billing-domain):`,
   `fix(api-contracts):`, `build(deps):`, `docs:`, `chore:`). Never change the git identity (`git config user.*`).
3. **Run `scripts/check.sh` before every commit.** It checks the names the docs give, installs the pinned builds, checks that every showcase names
   them, and builds and tests every showcase from clean, formatting included.
4. **Never weaken a test to make it pass.** A showcase's tests are its demonstration: never lower a count, drop a
   validation, skip a check, or assert less than before. When a value the family generates changes, find out why.
5. **jqwik is not used.** No jqwik module, and no library that depends on it.
6. **Java 17 for the code.** Showcases compile for Java 17 (Gradle `options.release`, Maven
   `maven.compiler.release`) and build with JDK 21.
7. **No CI, no GitHub workflow, no Dependabot**, unless the owner asks for one.
8. **Ask before you:** add or remove a showcase, add a dependency or upgrade one, move the pins, or change what a
   showcase demonstrates, or merge a pull request. Stop and report
   instead of guessing.
9. **Work on a branch and open a pull request.** Never push to `main` directly, and never force-push a shared branch.

## Start here

| You want to | Read |
| --- | --- |
| Know what the showcases are and how to build them | [README.md](README.md) |
| Understand a showcase before changing it | Its README: [billing-domain](billing-domain/README.md) |
| Understand a showcase before changing it | Its README: [api-contracts](api-contracts/README.md) |
| Write a test in an existing showcase | Its README's test table, then [How to work](#how-to-work) |
| Add a showcase, or move the pins | [How to work](#how-to-work) |
| Upgrade a dependency | [How to work](#how-to-work), after the owner agrees (rule on asking) |
| Look up the family's API | The [Java page](https://frikit.github.io/random-data-generator-core/java/) of the documentation site |
| Find any other document | [llms.txt](llms.txt), the index of every document in the repository |

## Before the first command

- **A JDK 21 or later** as `JAVA_HOME` (on macOS, `/usr/libexec/java_home -v 21`); the code targets Java 17.
- **On `PATH`:** `git`, `python3` (the documentation check) and `mvn` (`api-contracts`).
- **Network:** Maven Central and the plugin repositories of the builds; GitHub when a development build is pinned
  and a sibling checkout lacks its commit.
- **The pinned builds:** the pins are the released 0.1.0 of core and java, from Maven Central, and the install scripts
  do nothing. For a development build (`0.2.0-dev.<sha12>` with `coreRevision` or `javaRevision`),
  `scripts/install_core.sh` and `scripts/install_java.sh` build core at `coreRevision` and java at `javaRevision`
  from the sibling checkouts `../random-data-generator-core` and `../random-data-generator-java` (or
  `RDG_CORE_DIR`, `RDG_JAVA_DIR`) when they have those commits, else from GitHub, and never touch the checkouts.
  `RDG_CORE_REINSTALL=1` and `RDG_JAVA_REINSTALL=1` build them again.
- **Outside the repository:** the install scripts write to `~/.m2/repository`, which every checkout and
  worktree of the family shares. Never run two of them, or two copies of `scripts/check.sh`, at once.
- **How long:** `scripts/check.sh` a few minutes once the pinned builds are installed; installing them the first
  time a few more.

## Repository layout

| Path | What it is |
| --- | --- |
| `billing-domain/` | Gradle showcase: a billing model with Jakarta Bean Validation constraints; `BillingFixtures` holds its fixtures |
| `api-contracts/` | Maven showcase: JSON Schema contracts under `src/test/resources/contracts`, generated payloads validated against them |
| `scripts/check.sh` | The gate |
| `scripts/verify_contributor_docs.py`, `scripts/contributor-docs-allowlist.txt` | The docs check that `scripts/check.sh` runs first, and its exceptions |
| `scripts/install_core.sh`, `scripts/install_java.sh` | Build a pinned development build's commits and install them into Maven local; nothing for a release |
| `scripts/verify_pins.sh` | Fails when a showcase's build names other versions than the pins |
| `gradle.properties` | The pins: `coreVersion` and `javaVersion` (with `coreRevision` and `javaRevision` for a development build) |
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

- **Reading the API.** Use the family's documentation and the public API of the pinned versions, not memory. Where the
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
- **Moving the pins:** change `coreVersion` and `javaVersion` in `gradle.properties` and in every showcase's build;
  the java version must be built against the same core. For a development build, set `coreRevision` and
  `coreVersion` (`<X.Y.Z>-dev.<first 12 characters>`, with `X.Y.Z` the next release of core), or `javaRevision` and
  `javaVersion` (the same, with the next release of java), together; the java commit must pin the same core commit,
  and both commits must be on their repository's `main`. Then reread what `AGENTS.md` and the READMEs say about the
  library's behaviour: a new pin can make a sentence untrue.
- **Upgrading a dependency** (after the owner agrees): change its version in the showcase's build
  (`billing-domain/build.gradle.kts`, `api-contracts/pom.xml`) to the latest stable release on Maven Central, run
  `scripts/check.sh`, and say in the showcase's README if what it shows changes.
- **Seeds.** Tests that are not pinned run with a new seed each time. A test must pass for every seed; if it fails,
  replay the printed seed and fix the cause.

## Definition of done

- [ ] `scripts/check.sh` passes and prints `All checks passed.`
- [ ] Every new test exercises the API its showcase's README names, with assertions on generated data.
- [ ] The README of each changed showcase, and the root README, say what changed.
- [ ] No new dependency without the owner's agreement; every version is the latest stable on Maven Central when added.
- [ ] Commit messages and the pull request follow rules 1 and 2.

## The family

Eight repositories under [github.com/frikit](https://github.com/frikit), checked out side by side (`../<name>`) when they work together:

| Repository | What it holds | Builds against |
| --- | --- | --- |
| [random-data-generator-core](https://github.com/frikit/random-data-generator-core) | Generators, configuration, seeding, locale data, object generation, and the documentation site | nothing of the family |
| [random-data-generator-java](https://github.com/frikit/random-data-generator-java) | JUnit extension, Jackson 3 module, Spring Boot starter | core |
| [random-data-generator-kotlin](https://github.com/frikit/random-data-generator-kotlin) | Kotlin DSL, Kotest extensions | core, java |
| [random-data-generator-scala](https://github.com/frikit/random-data-generator-scala) | Scala 3 API, ScalaTest and MUnit integrations | core |
| [random-data-generator-benchmarks](https://github.com/frikit/random-data-generator-benchmarks) | JMH comparison with other libraries, run locally | core |
| [random-data-generator-java-examples](https://github.com/frikit/random-data-generator-java-examples) | Showcase projects in Java | core, java |
| [random-data-generator-kotlin-examples](https://github.com/frikit/random-data-generator-kotlin-examples) | Showcase projects in Kotlin | core, kotlin |
| [random-data-generator-scala-examples](https://github.com/frikit/random-data-generator-scala-examples) | Showcase projects in Scala | core, scala |

Every repository that builds against another one uses a released version of it from Maven Central. When it needs a
merged change that is not released yet, it pins that commit as a development build instead, which the install scripts
build: `<X.Y.Z>-dev.<sha12>`, where `X.Y.Z` is the next release of the pinned repository (its development line without
`-SNAPSHOT`), for example `0.2.0-dev.<sha12>`. A change that crosses repositories lands in this order:
core first, then each repository moves its pin to the merged commit (java before kotlin), the benchmarks and
`-examples` repositories last. The user guides of every module are on the [documentation site](https://frikit.github.io/random-data-generator-core/).

## When you are stuck

- `scripts/check.sh` fails in a showcase after the pins moved: read what the new commits changed (their changelogs)
  before you touch a test; a test that asserts less is never the fix (rule 4).
- A test fails for one seed only: replay it with the seed it printed (`RDG_JUNIT_SEED=<seed>`, as under
  "Commands") and fix the cause. Never pin another seed to make it pass.
- An install script says a pin is not on its repository's main branch, or that the two pins name different core
  commits: the pins must name merged commits, and the language commit must pin the same core as this repository.
- `scripts/verify_pins.sh` says a build names other versions than the pins: set the build's versions to the pins.
- You need a decision (a showcase, a dependency, what to demonstrate): stop, write down the options with evidence,
  and ask. Do not pick one silently.
