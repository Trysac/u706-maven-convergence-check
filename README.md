# maven-convergence-check

Checks Maven dependency convergence from the dependency tree and explains each conflict with every path that leads to it.

[![CI](https://github.com/Trysac/u706-maven-convergence-check/actions/workflows/ci.yml/badge.svg)](https://github.com/Trysac/u706-maven-convergence-check/actions/workflows/ci.yml)

## Overview

Maven selects the nearest dependency version, but the verbose tree is needed to see which paths requested other versions. `maven-convergence-check` parses the text output of `mvn dependency:tree -Dverbose` and reports each `groupId:artifactId` that appears with more than one version. It shows the selected version, whether that selection is `UPGRADE` or `DOWNGRADE` relative to the newest version, and every root-to-node path for each version.

## Installation

The package is not published. Build from the repository:

```bash
git clone https://github.com/Trysac/u706-maven-convergence-check.git
cd u706-maven-convergence-check
mvn package
```

This produces `target/maven-convergence-check-0.1.0.jar`.

## Usage

```bash
# Build and run against a saved verbose tree
mvn -q package
mvn -q dependency:tree -Dverbose -DoutputFile=tree.txt
java -jar target/maven-convergence-check-0.1.0.jar tree.txt

# JSON output
java -jar target/maven-convergence-check-0.1.0.jar --format json tree.txt

# Ignore a group with a wildcard
java -jar target/maven-convergence-check-0.1.0.jar --ignore 'org.example:*' tree.txt
```

**Command-line options**
- `inputFile` (positional): file to read as UTF-8. If omitted, reads standard input. At most one input file.
- `--format text|json`: output format, default `text`. JSON key order is `conflicts`, then `groupId`, `artifactId`, `versions`, `selected`, `severity`, `paths`.
- `--ignore group:artifact`: repeatable. `*` matches any sequence and `?` matches one character; the rule must contain one `:`.

**Exit status**
- `0`: no conflicts, or every conflict was ignored.
- `1`: at least one conflict was reported.
- `2`: invalid arguments, input read error, or tree parse error.

**Public API**
- `io.github.trysac.maven_convergence_check.TreeParser.parse(String)` returns a package-private `TreeParseResult`; null input throws `NullPointerException`; an unreadable line throws `TreeParseException` with message `line N: cannot parse dependency`.
- `io.github.trysac.maven_convergence_check.ConvergenceChecker.check(TreeParseResult)` returns `List<Conflict>` sorted by `groupId:artifactId`. Because `TreeParseResult` is package-private, external code cannot call these two methods with their declared types; the packaged command-line `Main` is the useful external entry point.
- `Conflict` exposes `groupId()`, `artifactId()`, `versions()`, `selected()`, `severity()`, `pathsForVersion(String)` and `describe()`. `Severity` is `UPGRADE` when the selected version is the newest, otherwise `DOWNGRADE`; `pathsForVersion` returns an empty list for an unknown version.
- `TreeParseException` extends `IllegalArgumentException` and exposes `lineNumber()`.

**Errors and limits**
- Empty or blank input is a parse error (`line 1`). A second root, mismatched indentation, or a coordinate with fewer than 4 or more than 6 colon-separated parts is a parse error.
- The parser reads only `mvn dependency:tree -Dverbose` text, with or without the `[INFO] ` prefix. It does not resolve artifacts, download dependencies, edit a POM, or run as a Maven plugin.
- The whole input is read into memory; there is no size limit or timeout.
- A duplicate of the same version is not a conflict.
- The parser reads `omitted for conflict with X` and `omitted for duplicate` markers.

### Example report

For a tree with both `core:1.0` and `core:2.0` requested, the text report is:

```
Conflict: org.example:core
  Versions: 1.0, 2.0
  Selected: 1.0 (DOWNGRADE)
  Paths:
    - app:1.0 -> core:1.0 (selected)
    - app:1.0 -> lib-a:1.0 -> core:2.0
```

## How to verify

Run the JUnit 5 tests:

```bash
mvn test
```

Build the command-line jar:

```bash
mvn package
```

The `MainTest` process tests build a temporary jar from the compiled classes and run it with `java -jar` to check output and exit code.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Project](docs/PROJECT.md)
- [Security](docs/SECURITY.md)
- [Stack](docs/STACK.md)
- [Testing](docs/TESTING.md)
