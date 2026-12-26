package io.github.trysac.maven_convergence_check;

import java.util.regex.Pattern;

/** Matches a {@code groupId:artifactId} pattern with wildcards. */
final class IgnoreRule {
  private final Pattern pattern;

  IgnoreRule(String rule) {
    String[] parts = rule.split(":", 2);
    if (parts.length != 2) {
      throw new IllegalArgumentException("Invalid ignore rule: " + rule);
    }
    String groupPattern = globToRegex(parts[0]);
    String artifactPattern = globToRegex(parts[1]);
    this.pattern = Pattern.compile(groupPattern + ":" + artifactPattern);
  }

  boolean matches(String groupId, String artifactId) {
    return pattern.matcher(groupId + ":" + artifactId).matches();
  }

  private static String globToRegex(String glob) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < glob.length(); i++) {
      char c = glob.charAt(i);
      switch (c) {
        case '*' -> sb.append(".*");
        case '?' -> sb.append('.');
        case '.', '(', ')', '[', ']', '{', '}', '+', '^', '$', '|', '\\' ->
            sb.append('\\').append(c);
        default -> sb.append(c);
      }
    }
    return sb.toString();
  }
}
