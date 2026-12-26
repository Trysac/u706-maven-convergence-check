# Use hand-written parser and comparator

Status: accepted (generated, pending human review)

## Context

The tool must parse Maven dependency tree output and compare versions without any external dependencies. The spec requires exact handling of markers and numeric/snapshot version ordering.

## Decision

Implement a custom tree parser and a version comparator that follows Maven's rules for numeric segments and qualifiers. JSON output is also generated manually to guarantee a fixed key order.

## Consequences

No runtime dependencies are needed, keeping the jar small and the build simple. The parser is tailored to Maven's known output format but may need adjustment for unconventional indentation styles.
