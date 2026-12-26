package io.github.trysac.maven_convergence_check;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Command-line entry point. */
public final class Main {
  private Main() {}

  /**
   * Runs the convergence checker.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    int exitCode = run(args, System.in, System.out, System.err);
    System.exit(exitCode);
  }

  static int run(
      String[] args, java.io.InputStream in, java.io.PrintStream out, java.io.PrintStream err) {
    boolean json = false;
    List<IgnoreRule> ignoreRules = new ArrayList<>();
    String inputFile = null;

    for (int i = 0; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "--format" -> {
          if (i + 1 >= args.length) {
            err.println("Missing value for --format");
            return 2;
          }
          String format = args[++i];
          if (format.equals("json")) {
            json = true;
          } else if (format.equals("text")) {
            json = false;
          } else {
            err.println("Unknown format: " + format);
            return 2;
          }
        }
        case "--ignore" -> {
          if (i + 1 >= args.length) {
            err.println("Missing value for --ignore");
            return 2;
          }
          String rule = args[++i];
          try {
            ignoreRules.add(new IgnoreRule(rule));
          } catch (IllegalArgumentException e) {
            err.println(e.getMessage());
            return 2;
          }
        }
        default -> {
          if (inputFile != null) {
            err.println("Only one input file allowed");
            return 2;
          }
          inputFile = arg;
        }
      }
    }

    String text;
    try {
      if (inputFile != null) {
        text = Files.readString(Path.of(inputFile), StandardCharsets.UTF_8);
      } else {
        text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      }
    } catch (IOException | InvalidPathException e) {
      err.println("Error reading input: " + e.getMessage());
      return 2;
    }

    TreeParseResult tree;
    try {
      tree = TreeParser.parse(text);
    } catch (TreeParseException e) {
      err.println(e.getMessage());
      return 2;
    }

    ConvergenceChecker checker = new ConvergenceChecker();
    List<Conflict> conflicts = checker.check(tree);
    List<Conflict> filtered = new ArrayList<>();
    for (Conflict conflict : conflicts) {
      boolean ignored = false;
      for (IgnoreRule rule : ignoreRules) {
        if (rule.matches(conflict.groupId(), conflict.artifactId())) {
          ignored = true;
          break;
        }
      }
      if (!ignored) {
        filtered.add(conflict);
      }
    }

    if (filtered.isEmpty()) {
      return 0;
    }

    if (json) {
      out.println(JsonFormatter.toJson(filtered));
    } else {
      for (int i = 0; i < filtered.size(); i++) {
        if (i > 0) {
          out.println();
        }
        out.print(filtered.get(i).describe());
      }
    }
    return 1;
  }

  private static final class JsonFormatter {
    static String toJson(List<Conflict> conflicts) {
      StringBuilder sb = new StringBuilder();
      sb.append("{\"conflicts\":[");
      for (int i = 0; i < conflicts.size(); i++) {
        if (i > 0) {
          sb.append(',');
        }
        sb.append(toConflictJson(conflicts.get(i)));
      }
      sb.append("]}");
      return sb.toString();
    }

    private static String toConflictJson(Conflict c) {
      StringBuilder sb = new StringBuilder();
      sb.append("{\"groupId\":\"").append(escape(c.groupId())).append("\",");
      sb.append("\"artifactId\":\"").append(escape(c.artifactId())).append("\",");
      sb.append("\"versions\":[");
      List<String> versions = c.versions();
      for (int i = 0; i < versions.size(); i++) {
        if (i > 0) {
          sb.append(',');
        }
        sb.append('"').append(escape(versions.get(i))).append('"');
      }
      sb.append("],");
      sb.append("\"selected\":\"").append(escape(c.selected())).append("\",");
      sb.append("\"severity\":\"").append(c.severity().name()).append("\",");
      sb.append("\"paths\":{");
      boolean firstVersion = true;
      for (String version : versions) {
        if (!firstVersion) {
          sb.append(',');
        }
        firstVersion = false;
        sb.append('"').append(escape(version)).append("\":[");
        List<String> paths = c.pathsForVersion(version);
        for (int i = 0; i < paths.size(); i++) {
          if (i > 0) {
            sb.append(',');
          }
          sb.append('"').append(escape(paths.get(i))).append('"');
        }
        sb.append(']');
      }
      sb.append("}}");
      return sb.toString();
    }

    private static String escape(String s) {
      StringBuilder sb = new StringBuilder(s.length());
      for (int i = 0; i < s.length(); i++) {
        char c = s.charAt(i);
        if (c == '"' || c == '\\') {
          sb.append('\\').append(c);
        } else if (c < 0x20) {
          sb.append(String.format("\\u%04x", (int) c));
        } else {
          sb.append(c);
        }
      }
      return sb.toString();
    }
  }
}
