package io.github.trysac.maven_convergence_check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ConvergenceCheckerTest {

  private static String conflictTree() {
    return "com.example:app:jar:1.0\n"
        + "+- org.example:lib-a:jar:1.0:compile\n"
        + "|  +- org.example:core:jar:2.0:compile\n"
        + "\\- org.example:core:jar:1.0:compile\n";
  }

  @Test
  void detectsConflictWithCorrectData() {
    TreeParseResult tree = TreeParser.parse(conflictTree());
    ConvergenceChecker checker = new ConvergenceChecker();
    List<Conflict> conflicts = checker.check(tree);
    assertEquals(1, conflicts.size());
    Conflict c = conflicts.get(0);
    assertEquals("org.example", c.groupId());
    assertEquals("core", c.artifactId());
    assertEquals(List.of("1.0", "2.0"), c.versions());
    assertEquals("[1.0, 2.0]", c.versions().toString());
    assertEquals("1.0", c.selected());
    assertEquals(Conflict.Severity.DOWNGRADE, c.severity());
    List<String> paths1 = c.pathsForVersion("1.0");
    assertEquals(1, paths1.size());
    assertEquals("app:1.0 -> core:1.0 (selected)", paths1.get(0));
    List<String> paths2 = c.pathsForVersion("2.0");
    assertEquals(1, paths2.size());
    assertEquals("app:1.0 -> lib-a:1.0 -> core:2.0", paths2.get(0));
  }

  @Test
  void duplicateSameVersionIsNotConflict() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  +- org.example:core:jar:1.0:compile\n"
            + "\\- org.example:core:jar:1.0:compile (omitted for duplicate)\n";
    TreeParseResult tree = TreeParser.parse(text);
    ConvergenceChecker checker = new ConvergenceChecker();
    assertTrue(checker.check(tree).isEmpty());
  }

  @Test
  void upgradeSeverityWhenSelectedIsNewest() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  +- org.example:core:jar:1.0:compile\n"
            + "\\- org.example:core:jar:2.0:compile\n";
    TreeParseResult tree = TreeParser.parse(text);
    ConvergenceChecker checker = new ConvergenceChecker();
    List<Conflict> conflicts = checker.check(tree);
    assertEquals(1, conflicts.size());
    assertEquals("2.0", conflicts.get(0).selected());
    assertEquals(Conflict.Severity.UPGRADE, conflicts.get(0).severity());
  }

  @Test
  void fallbackSelectsShallowestWhenAllOmitted() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  +- org.example:core:jar:1.0:compile (omitted for conflict with 2.0)\n"
            + "\\- org.example:core:jar:2.0:compile (omitted for duplicate)\n";
    TreeParseResult tree = TreeParser.parse(text);
    List<Conflict> conflicts = new ConvergenceChecker().check(tree);
    assertEquals(1, conflicts.size());
    assertEquals("2.0", conflicts.get(0).selected());
    assertEquals(Conflict.Severity.UPGRADE, conflicts.get(0).severity());
  }

  @Test
  void sortsMultipleConflictsByCoordinates() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:zlib:jar:1.0:compile\n"
            + "|  +- org.example:zlib:jar:2.0:compile\n"
            + "+- org.example:alib:jar:1.0:compile\n"
            + "|  +- org.example:alib:jar:2.0:compile\n";
    TreeParseResult tree = TreeParser.parse(text);
    List<Conflict> conflicts = new ConvergenceChecker().check(tree);
    assertEquals(2, conflicts.size());
    assertEquals("alib", conflicts.get(0).artifactId());
    assertEquals("zlib", conflicts.get(1).artifactId());
  }

  @Test
  void distinctUnknownQualifiersAreNotCollapsed() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:guava:jar:31.1-jre:compile\n"
            + "\\- org.example:guava:jar:31.1-android:compile\n";
    TreeParseResult tree = TreeParser.parse(text);
    List<Conflict> conflicts = new ConvergenceChecker().check(tree);
    assertEquals(1, conflicts.size());
    Conflict c = conflicts.get(0);
    assertEquals(2, c.versions().size());
    assertEquals("31.1-jre", c.selected());
    assertEquals(1, c.pathsForVersion("31.1-jre").size());
    assertEquals(1, c.pathsForVersion("31.1-android").size());
  }

  @Test
  void equalDepthWinnerIsFirstDeclared() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  \\- org.example:core:jar:1.0:compile\n"
            + "\\- org.example:lib-b:jar:1.0:compile\n"
            + "   \\- org.example:core:jar:2.0:compile\n";
    TreeParseResult tree = TreeParser.parse(text);
    List<Conflict> conflicts = new ConvergenceChecker().check(tree);
    assertEquals(1, conflicts.size());
    assertEquals("1.0", conflicts.get(0).selected());
  }

  @Test
  void describeAndUnknownVersionPaths() {
    TreeParseResult tree = TreeParser.parse(conflictTree());
    Conflict c = new ConvergenceChecker().check(tree).get(0);
    String described = c.describe();
    assertTrue(described.contains("Conflict: org.example:core"));
    assertTrue(described.contains("Versions: 1.0, 2.0"));
    assertTrue(described.contains("Selected: 1.0 (DOWNGRADE)"));
    assertTrue(c.pathsForVersion("9.9").isEmpty());
  }
}
