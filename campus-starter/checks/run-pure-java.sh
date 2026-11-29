#!/usr/bin/env bash
# Runs the JDK-only checks (input rules and password hashing). No server needed.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p target/pure-java
javac -d target/pure-java \
  src/main/java/edu/example/campus/rules/InputProblem.java \
  src/main/java/edu/example/campus/rules/InputRules.java \
  src/main/java/edu/example/campus/security/PasswordHasher.java \
  checks/PureJavaRulesCheck.java
java -cp target/pure-java PureJavaRulesCheck
