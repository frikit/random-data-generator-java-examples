#!/usr/bin/env bash
# The gate: run it before every commit. It checks the names the docs give (scripts/verify_contributor_docs.py),
# installs the pinned random-data-generator builds, checks that every showcase names them, and builds every showcase
# from clean: formatting (Spotless with palantir-java-format), compilation and tests. Any failure stops it.
#
# Usage: scripts/check.sh
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_root"

step() {
  echo
  echo "==> $*"
}
fail() {
  echo "check failed: $*" >&2
  exit 1
}

scripts/require_java21.sh
# Every name the docs give (paths, classes, commands, links) still exists, and llms.txt indexes every
# document. It takes a moment, so it runs before the builds.
python3 -I scripts/verify_contributor_docs.py . || fail "the docs name something that does not exist"
command -v mvn >/dev/null 2>&1 || fail "Maven (mvn) is not on PATH; api-contracts builds with it."

step "Install the pinned random-data-generator builds"
scripts/install_core.sh
scripts/install_java.sh
scripts/verify_pins.sh || fail "a showcase names other versions than gradle.properties"

step "billing-domain (Gradle)"
./gradlew --console=plain -p billing-domain clean check || fail "billing-domain (see above)"

step "api-contracts (Maven)"
mvn -B -ntp -f api-contracts/pom.xml clean verify || fail "api-contracts (see above)"

echo
echo "All checks passed."
