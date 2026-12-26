package io.github.trysac.maven_convergence_check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TreeParserTest {

  @Test
  void parsesSimpleTreeWithoutPrefix() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  +- org.example:core:jar:2.0:compile\n"
            + "\\- org.example:core:jar:1.0:compile\n";
    TreeParseResult result = TreeParser.parse(text);
    assertNotNull(result.root());
    assertEquals("com.example", result.root().dependency().groupId());
    assertEquals(2, result.root().children().size());
    assertEquals("lib-a", result.root().children().get(0).dependency().artifactId());
    assertEquals("core", result.root().children().get(1).dependency().artifactId());
  }

  @Test
  void lastChildIndentationKeepsParent() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- com.example:a:jar:1.0:compile\n"
            + "\\- com.example:c:jar:1.0:compile\n"
            + "   \\- com.example:d:jar:1.0:compile\n";
    TreeParseResult result = TreeParser.parse(text);
    DependencyNode c =
        result.allNodes().stream()
            .filter(n -> n.dependency().artifactId().equals("c"))
            .findFirst()
            .orElseThrow();
    DependencyNode d =
        result.allNodes().stream()
            .filter(n -> n.dependency().artifactId().equals("d"))
            .findFirst()
            .orElseThrow();
    assertSame(c, d.parent());
    String path =
        d.pathFromRoot().stream()
            .map(n -> n.dependency().shortName())
            .collect(Collectors.joining(" -> "));
    assertEquals("app:1.0 -> c:1.0 -> d:1.0", path);
  }

  @Test
  void parsesWithInfoPrefix() {
    String text =
        "[INFO] com.example:app:jar:1.0\n"
            + "[INFO] +- org.example:lib-a:jar:1.0:compile\n"
            + "[INFO] \\- org.example:core:jar:1.0:compile\n";
    TreeParseResult result = TreeParser.parse(text);
    assertNotNull(result.root());
    assertEquals(2, result.root().children().size());
  }

  @Test
  void parsesOutputOfMvnDependencyTreeVerbose() {
    String text = "com.example:app:jar:1.0\n" + "\\- org.example:core:jar:1.0:compile\n";
    TreeParseResult result = TreeParser.parse(text);
    assertEquals(
        "app",
        result.root().dependency().artifactId(),
        "parsed output of " + "mvn dependency:tree -Dverbose");
  }

  @Test
  void unreadableLineThrowsWithCorrectMessage() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "this is not a valid line\n";
    TreeParseException ex = assertThrows(TreeParseException.class, () -> TreeParser.parse(text));
    assertEquals("line 3: cannot parse dependency", ex.getMessage());
    assertEquals(3, ex.lineNumber());
  }

  @Test
  void readsOmittedConflictMarker() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  +- org.example:core:jar:2.0:compile (omitted for conflict with 1.0)\n"
            + "\\- org.example:core:jar:1.0:compile\n";
    TreeParseResult result = TreeParser.parse(text);
    DependencyNode omitted =
        result.allNodes().stream()
            .filter(n -> n.dependency().version().equals("2.0"))
            .findFirst()
            .orElseThrow();
    assertTrue(omitted.isOmitted());
    assertEquals("conflict", omitted.omissionType());
    assertEquals("1.0", omitted.winnerVersion());
  }

  @Test
  void readsOmittedDuplicateMarker() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:lib-a:jar:1.0:compile\n"
            + "|  +- org.example:core:jar:1.0:compile (omitted for duplicate)\n"
            + "\\- org.example:core:jar:1.0:compile\n";
    TreeParseResult result = TreeParser.parse(text);
    DependencyNode duplicate =
        result.allNodes().stream().filter(DependencyNode::isOmitted).findFirst().orElseThrow();
    assertEquals("duplicate", duplicate.omissionType());
  }

  @Test
  void parsesClassifierAndScope() {
    String text = "com.example:app:jar:1.0\n" + "+- org.example:lib-a:jar:tests:1.0:test\n";
    TreeParseResult result = TreeParser.parse(text);
    DependencyNode child = result.root().children().get(0);
    Dependency dep = child.dependency();
    assertEquals("org.example", dep.groupId());
    assertEquals("lib-a", dep.artifactId());
    assertEquals("jar", dep.type());
    assertEquals("tests", dep.classifier());
    assertEquals("1.0", dep.version());
    assertEquals("test", dep.scope());
    assertEquals("lib-a:1.0", dep.shortName());
    assertEquals(2, child.lineNumber());
    assertEquals(result.root(), child.parent());
    assertEquals(2, child.pathFromRoot().size());
  }

  @Test
  void omittedConflictWithoutWinnerVersion() {
    String text =
        "com.example:app:jar:1.0\n"
            + "+- org.example:core:jar:2.0:compile (omitted for conflict)\n";
    TreeParseResult result = TreeParser.parse(text);
    DependencyNode node = result.root().children().get(0);
    assertTrue(node.isOmitted());
    assertEquals("conflict", node.omissionType());
    assertNull(node.winnerVersion());
  }

  @Test
  void tooManyCoordinatePartsThrows() {
    String text = "com.example:app:jar:1.0\n+- a:b:c:d:e:f:g\n";
    TreeParseException ex = assertThrows(TreeParseException.class, () -> TreeParser.parse(text));
    assertEquals(2, ex.lineNumber());
  }

  @Test
  void indentationMismatchThrows() {
    String text = "com.example:app:jar:1.0\n|  +- org.example:core:jar:1.0:compile\n";
    TreeParseException ex = assertThrows(TreeParseException.class, () -> TreeParser.parse(text));
    assertEquals(2, ex.lineNumber());
  }

  @Test
  void multipleRootsThrows() {
    String text = "com.example:app:jar:1.0\ncom.example:other:jar:1.0\n";
    TreeParseException ex = assertThrows(TreeParseException.class, () -> TreeParser.parse(text));
    assertEquals(2, ex.lineNumber());
  }

  @Test
  void blankInputThrows() {
    TreeParseException ex = assertThrows(TreeParseException.class, () -> TreeParser.parse(""));
    assertEquals(1, ex.lineNumber());
  }

  @Test
  void nullInputThrows() {
    assertThrows(NullPointerException.class, () -> TreeParser.parse(null));
  }
}
