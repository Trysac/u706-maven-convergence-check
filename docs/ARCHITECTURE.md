# Architecture

`maven-convergence-check` is a Java library and command-line tool that parses the verbose output of `mvn dependency:tree` and reports version conflicts.

## Components

- **TreeParser** – Public static parser for the text output. It accepts lines with or without `[INFO] `, computes depth from `|`, `+` and `\` connectors, and reads `omitted for conflict with X` and `omitted for duplicate`. It returns a package-private `TreeParseResult` containing the root and all `DependencyNode`s.
- **DependencyNode / Dependency** – Package-private tree node and immutable coordinate (`groupId`, `artifactId`, `version`, `type`, `classifier`, `scope`). A node stores its line number, omitted flag/type, conflict winner version and parent/children.
- **ConvergenceChecker** – Public checker. It groups nodes by `groupId:artifactId`, skips groups with one distinct version, selects the winner, computes severity and formats paths.
- **Conflict** – Public immutable conflict: sorted versions, selected version, `UPGRADE`/`DOWNGRADE`, and paths by version. `pathsForVersion(String)` returns an empty list for an unknown version.
- **VersionComparator** – Package-private comparator. Numeric segments compare by value after leading-zero normalization; known qualifiers rank `alpha`, `beta`, `milestone`, `rc`, `snapshot`, empty, `sp`, `final`, `ga`, `release`; numeric segments rank above qualifiers; unknown qualifiers compare lexicographically.
- **IgnoreRule** – Package-private glob matcher for `groupId:artifactId`, translating `*` to `.*`, `?` to `.` and escaping other regex characters.
- **Main** – Public command-line entry point. It reads one file or stdin, supports `--format text|json` and repeatable `--ignore`, writes to stdout/stderr, and returns exit code 0/1/2.

## Parsing

- Lines are split on line terminators; blank lines are skipped.
- The optional `[INFO] ` prefix is stripped.
- Indentation depth is `connectorPosition / 3 + 1`; the coordinate starts after `-` and spaces following the connector.
- A parenthesized reason is interpreted for omission metadata.
- A line with 4, 5 or 6 colon-separated coordinate parts is accepted; otherwise `TreeParseException` is thrown with `line N: cannot parse dependency`.
- The tree must have exactly one root; indentation must match the current stack.

## Conflict detection

For each `groupId:artifactId`, all distinct versions are collected. If more than one version exists:
- The selected version is the first node's `winnerVersion` from an `omitted for conflict with X` marker, if any; otherwise the shallowest non-omitted node; otherwise the shallowest node; otherwise the first version.
- The newest version is found with `VersionComparator`.
- If the selected version equals the newest, severity is `UPGRADE`; otherwise `DOWNGRADE`.
- Paths are generated for each version by walking from each node to the root and joining `artifactId:version` with ` -> `; the selected version gets ` (selected)`.
- Conflicts are sorted by `groupId:artifactId`.

## Design decisions

- No external dependencies; parsing and JSON generation are hand-written.
- Public types are `TreeParser`, `ConvergenceChecker`, `Conflict`, `TreeParseException` and `Main`; `TreeParseResult`, `Dependency`, `DependencyNode`, `VersionComparator` and `IgnoreRule` are package-private. Because `TreeParseResult` is package-private, external library callers cannot use the declared `TreeParser.parse`/`ConvergenceChecker.check` signatures directly; the command-line jar is the supported external entry point.
