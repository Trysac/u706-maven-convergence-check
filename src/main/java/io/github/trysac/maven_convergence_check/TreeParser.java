package io.github.trysac.maven_convergence_check;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/** Parses the text output of {@code mvn dependency:tree -Dverbose}. */
public final class TreeParser {

  private TreeParser() {}

  /**
   * Parses a dependency tree text.
   *
   * @param text the raw output, with or without the {@code [INFO] } prefix
   * @return the parsed tree
   * @throws TreeParseException if any line cannot be parsed
   */
  public static TreeParseResult parse(String text) {
    if (text == null) {
      throw new NullPointerException("text");
    }
    String[] lines = text.split("\\R", -1);
    List<DependencyNode> allNodes = new ArrayList<>();
    Deque<DependencyNode> stack = new ArrayDeque<>();
    DependencyNode root = null;

    for (int i = 0; i < lines.length; i++) {
      String rawLine = lines[i];
      if (rawLine.isBlank()) {
        continue;
      }
      int lineNumber = i + 1;
      ParsedLine parsed = parseLine(rawLine, lineNumber);
      DependencyNode node =
          new DependencyNode(
              parsed.dependency(),
              lineNumber,
              parsed.omitted(),
              parsed.omissionType(),
              parsed.winnerVersion());
      allNodes.add(node);

      int depth = parsed.depth();
      if (depth == 0) {
        if (root != null) {
          throw new TreeParseException(lineNumber);
        }
        root = node;
        stack.clear();
        stack.push(node);
      } else {
        while (stack.size() > depth) {
          stack.pop();
        }
        if (stack.isEmpty() || stack.size() != depth) {
          throw new TreeParseException(lineNumber);
        }
        DependencyNode parent = stack.peek();
        parent.addChild(node);
        stack.push(node);
      }
    }
    if (root == null) {
      throw new TreeParseException(1);
    }
    return new TreeParseResult(root, allNodes);
  }

  private record ParsedLine(
      int depth,
      Dependency dependency,
      boolean omitted,
      String omissionType,
      String winnerVersion) {}

  private static ParsedLine parseLine(String line, int lineNumber) {
    String stripped = line;
    if (stripped.startsWith("[INFO] ")) {
      stripped = stripped.substring(7);
    }
    stripped = stripped.stripTrailing();

    int connectorPos = -1;
    int scan = 0;
    while (scan < stripped.length()) {
      char c = stripped.charAt(scan);
      if (c == '|' || c == ' ') {
        scan++;
      } else if (c == '+' || c == '\\') {
        connectorPos = scan;
        break;
      } else {
        break;
      }
    }

    int depth;
    int coordinateStart;
    if (connectorPos < 0) {
      depth = 0;
      coordinateStart = 0;
    } else {
      depth = connectorPos / 3 + 1;
      int cursor = connectorPos + 1;
      while (cursor < stripped.length()
          && (stripped.charAt(cursor) == '-' || stripped.charAt(cursor) == ' ')) {
        cursor++;
      }
      coordinateStart = cursor;
    }
    String coordinateAndReason = stripped.substring(coordinateStart).trim();

    int parenIdx = coordinateAndReason.indexOf('(');
    String coordinatePart;
    String reasonPart = null;
    if (parenIdx >= 0) {
      coordinatePart = coordinateAndReason.substring(0, parenIdx).trim();
      reasonPart = coordinateAndReason.substring(parenIdx).trim();
    } else {
      coordinatePart = coordinateAndReason;
    }

    Dependency dep;
    try {
      dep = parseDependency(coordinatePart);
    } catch (IllegalArgumentException e) {
      throw new TreeParseException(lineNumber);
    }

    boolean omitted = false;
    String omissionType = null;
    String winnerVersion = null;
    if (reasonPart != null) {
      String reasonLower = reasonPart.toLowerCase(Locale.ROOT);
      if (reasonLower.contains("omitted for conflict")) {
        omitted = true;
        omissionType = "conflict";
        int withIdx = reasonLower.indexOf("with");
        if (withIdx >= 0) {
          String version = reasonPart.substring(withIdx + "with".length()).trim();
          // remove trailing parentheses
          if (version.endsWith(")")) {
            version = version.substring(0, version.length() - 1);
          }
          winnerVersion = version;
        }
      } else if (reasonLower.contains("omitted for duplicate")) {
        omitted = true;
        omissionType = "duplicate";
      }
    }
    return new ParsedLine(depth, dep, omitted, omissionType, winnerVersion);
  }

  private static Dependency parseDependency(String coordinate) {
    String[] parts = coordinate.split(":", -1);
    if (parts.length < 4 || parts.length > 6) {
      throw new IllegalArgumentException("Invalid coordinate: " + coordinate);
    }
    String groupId = parts[0];
    String artifactId = parts[1];
    String type = parts[2];
    String classifier = null;
    String version;
    String scope;
    if (parts.length == 4) {
      version = parts[3];
      scope = null;
    } else if (parts.length == 5) {
      version = parts[3];
      scope = parts[4];
    } else {
      classifier = parts[3];
      version = parts[4];
      scope = parts[5];
    }
    return new Dependency(groupId, artifactId, version, type, classifier, scope);
  }
}
