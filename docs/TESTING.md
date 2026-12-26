# Testing

## Running

```sh
mvn test
```

The tests are JUnit 5 tests in `src/test/java/io/github/trysac/maven_convergence_check/` and run on the JUnit Platform.

## Policy

- Tests use JUnit 5 and assert returned values, thrown exceptions and, where relevant, exception messages.
- Tree input is inline text in the test classes; no network or external service is used.
- `MainTest` uses `@TempDir` for files and builds a temporary jar from the compiled classes to run `java -jar` as a separate process.
- Each test is deterministic and does not depend on test order.

## Tiers

There are no separate test tiers or tags. All tests run under `mvn test`. Process-level coverage is in `MainTest`; the remaining tests call the parser, checker, comparator and ignore rule directly.

## Layout

- `TreeParserTest.java`: parses trees with and without `[INFO] `, indentation, `omitted for conflict with X`, `omitted for duplicate`, classifier/scope coordinates, and parse errors (`TreeParseException` messages and line numbers, null input).
- `ConvergenceCheckerTest.java`: detects conflicts, ignores duplicates, chooses `UPGRADE`/`DOWNGRADE`, selects the winner from conflict markers or depth, sorts conflicts, produces paths, `describe()` text and empty paths for unknown versions.
- `VersionComparatorTest.java`: numeric segments, `SNAPSHOT` vs release, qualifier order, long numeric segments and distinct unknown qualifiers.
- `IgnoreRuleTest.java`: `*` and `?` wildcards, exact matches, escaped regex characters and invalid rules.
- `MainTest.java`: text and JSON output, `--format text|json`, `--ignore`, stdin/file input, argument errors, read errors, parse errors and process tests that build a jar and run `java -jar`.
