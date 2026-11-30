#!/usr/bin/env bash
# Fails when a showcase's build names other random-data-generator versions than the pins in gradle.properties.
# Each showcase names its versions in its own build, as a consumer project does; this keeps them on the pins that the
# install scripts build.
#
# Usage: scripts/verify_pins.sh
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
property() {
  sed -n "s/^$1=//p" "$2"
}
core_version="$(property coreVersion "$repo_root/gradle.properties")"
java_version="$(property javaVersion "$repo_root/gradle.properties")"
failures=0

expect() {
  local where="$1" name="$2" actual="$3" expected="$4"
  if [[ "$actual" != "$expected" ]]; then
    echo "$where: $name is '$actual', but gradle.properties pins $expected." >&2
    failures=$((failures + 1))
  fi
}

# Gradle showcases: billing-domain/gradle.properties
expect billing-domain/gradle.properties rdgCoreVersion \
  "$(property rdgCoreVersion "$repo_root/billing-domain/gradle.properties")" "$core_version"
expect billing-domain/gradle.properties rdgJavaVersion \
  "$(property rdgJavaVersion "$repo_root/billing-domain/gradle.properties")" "$java_version"

# Maven showcases: the rdg.core.version property of the POM
pom_core_version="$(python3 -I - "$repo_root/api-contracts/pom.xml" <<'EOF'
import sys
import xml.etree.ElementTree as ElementTree

namespace = {"m": "http://maven.apache.org/POM/4.0.0"}
value = ElementTree.parse(sys.argv[1]).getroot().find("m:properties/m:rdg.core.version", namespace)
print("" if value is None else value.text.strip())
EOF
)"
expect api-contracts/pom.xml rdg.core.version "$pom_core_version" "$core_version"

if [[ $failures -gt 0 ]]; then
  exit 1
fi
echo "Every showcase names core $core_version and java $java_version."
