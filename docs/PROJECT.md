# Project record

## Objective

Checks Maven dependency convergence from the dependency tree and explains each conflict with every path that leads to it.

## Scope

- Parse the text output of `mvn dependency:tree -Dverbose`, with or without the `[INFO] ` prefix.
- Read `omitted for conflict with X` and `omitted for duplicate` markers; treat a duplicate of the same version as not a conflict.
- Report each `groupId:artifactId` with more than one version, the selected version, severity (`UPGRADE`/`DOWNGRADE`), and root-to-node paths.
- Compare versions numerically (`1.10` > `1.9`, `1.0-SNAPSHOT` < `1.0`) with Maven qualifier ordering.
- Provide `--format text|json` and repeatable `--ignore group:artifact` rules with `*` and `?` wildcards.
- Read one input file or standard input; exit 0 without conflicts, 1 with conflicts, 2 for invalid arguments, read errors or parse errors.
- Expose `TreeParser`, `ConvergenceChecker`, `Conflict` and `TreeParseException` in package `io.github.trysac.maven_convergence_check`, and the command-line jar.

## Out of scope

- Resolving, downloading or inspecting artifacts.
- Editing a POM, changing a build, or providing a Maven plugin.
- Network access or remote services.
- Any dependency outside the Java standard library.

## Timeline

| Date | Event                                                 |
| ---- | ----------------------------------------------------- |
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric                  | Value               |
| ----------------------- | ------------------- |
| Tokens (input / output) | 1187967 / 105006    |
| Hours (human)           | pending measurement |
| Cost (USD)              | 0.1361              |
