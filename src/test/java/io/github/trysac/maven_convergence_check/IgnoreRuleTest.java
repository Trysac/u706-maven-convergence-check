package io.github.trysac.maven_convergence_check;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IgnoreRuleTest {

  @Test
  void matchesWildcards() {
    IgnoreRule rule = new IgnoreRule("org.*:core");
    assertTrue(rule.matches("org.example", "core"));
    assertFalse(rule.matches("com.example", "core"));
  }

  @Test
  void questionMarkMatchesSingleChar() {
    IgnoreRule rule = new IgnoreRule("a?c:lib");
    assertTrue(rule.matches("abc", "lib"));
    assertFalse(rule.matches("ac", "lib"));
  }

  @Test
  void matchesExactGroupAndArtifact() {
    // --ignore group:artifact ignores exactly that group and artifact.
    IgnoreRule rule = new IgnoreRule("group:artifact");
    assertTrue(rule.matches("group", "artifact"), "--ignore group:artifact matches exactly");
  }

  @Test
  void escapesRegexSpecialChars() {
    IgnoreRule rule = new IgnoreRule("a.b:x(y)");
    assertTrue(rule.matches("a.b", "x(y)"));
  }

  @Test
  void invalidRuleThrows() {
    assertThrows(IllegalArgumentException.class, () -> new IgnoreRule("noColon"));
  }
}
