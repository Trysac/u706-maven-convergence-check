# Stack

## Used

| Tool | Why |
|---|---|
| Java | Source uses records, switch expressions and standard-library collections; no external runtime dependencies are declared. |
| Maven | README build and test commands are `mvn package` and `mvn test`; tests run through Maven. |
| JUnit 5 | Tests import `org.junit.jupiter.api.Test` and `org.junit.jupiter.api.Assertions`. |
| `java -jar` process test | `MainTest` builds a temporary jar from compiled classes and runs it with `ProcessBuilder` to check the command-line exit code and output. |

## Discarded

| Tool | Why not |
|---|---|
| External runtime dependencies | The code uses only the Java standard library (`allowed_dependencies` is empty). |
| Separate test tiers/tags | All tests are in `src/test/java` and run with `mvn test`; no tagged conformance tier is present. |
