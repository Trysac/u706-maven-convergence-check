# Security notes

## Threat model

`io.github.trysac:maven-convergence-check` is a command-line and library tool that parses dependency-tree text. It performs no network access, does not resolve or download artifacts, does not edit POMs, does not start a shell, and does not deserialize bytes.

**Defended**
- Malformed lines, bad indentation, multiple roots, empty input and coordinates with 4-6 parts are rejected with `TreeParseException`; the CLI prints the message and exits 2.
- `IgnoreRule` escapes regex metacharacters and only translates `*` to `.*` and `?` to `.`; a rule without `:` throws `IllegalArgumentException`.
- JSON output escapes backslash, quote, backspace, form feed, newline, carriage return and tab.
- No external runtime dependencies are declared; all code uses the Java standard library.

**Not defended**
- Input size, memory use and running time are unbounded: the whole file or stdin is read into a string, split into lines, and retained as parsed nodes.
- The tool does not verify that a dependency tree came from Maven; any text in the accepted format is parsed.
- Ignore patterns are simple glob-to-regex conversions with no complexity limit; a caller controls the rules.
- The CLI reads a caller-supplied path and writes to standard output/error only; it does not sandbox the path.
- No authentication, authorization, encryption or secret handling exists in the code.

## Publishing

The code does not contain publishing credentials or perform uploads. Registry publishing is prepared as metadata and dry runs only, never uploaded.
