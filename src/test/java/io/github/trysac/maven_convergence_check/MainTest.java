package io.github.trysac.maven_convergence_check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

  @TempDir Path tempDir;

  private static final String FIXTURE =
      "[INFO] com.example:app:jar:1.0\n"
          + "[INFO] +- org.example:lib-a:jar:1.0:compile\n"
          + "[INFO] |  +- org.example:core:jar:2.0:compile\n"
          + "[INFO] \\- org.example:core:jar:1.0:compile\n";

  @Test
  void cliProcessWithTextOutput() throws Exception {
    Path jar = buildJar();
    Path input = tempDir.resolve("tree.txt");
    Files.writeString(input, FIXTURE, StandardCharsets.UTF_8);
    Process process =
        new ProcessBuilder("java", "-jar", jar.toString(), input.toString())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exitCode = process.waitFor();
    assertEquals(1, exitCode, "java -jar exits with 1 on conflicts");
    assertTrue(output.contains("Conflict: org.example:core"));
    assertTrue(output.contains("app:1.0 -> core:1.0 (selected)"));
    assertTrue(output.contains("app:1.0 -> lib-a:1.0 -> core:2.0"));
  }

  @Test
  void cliProcessWithJsonOutput() throws Exception {
    Path jar = buildJar();
    Path input = tempDir.resolve("tree.txt");
    Files.writeString(input, FIXTURE, StandardCharsets.UTF_8);
    Process process =
        new ProcessBuilder("java", "-jar", jar.toString(), "--format", "json", input.toString())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exitCode = process.waitFor();
    assertEquals(1, exitCode);
    assertTrue(output.contains("\"conflicts\""), "--format json writes conflicts");
    assertTrue(output.contains("\"groupId\":\"org.example\""));
    assertTrue(output.contains("\"versions\":[\"1.0\",\"2.0\"]"));
    assertTrue(output.contains("\"selected\":\"1.0\""));
    assertTrue(output.contains("\"severity\":\"DOWNGRADE\""));
  }

  @Test
  void ignoreRuleSuppressesConflict() throws Exception {
    Path jar = buildJar();
    Path input = tempDir.resolve("tree.txt");
    Files.writeString(input, FIXTURE, StandardCharsets.UTF_8);
    Process process =
        new ProcessBuilder(
                "java", "-jar", jar.toString(), "--ignore", "org.example:*", input.toString())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exitCode = process.waitFor();
    assertEquals(0, exitCode);
    assertTrue(output.isBlank());
  }

  @Test
  void unreadableTreeExits2() throws Exception {
    Path jar = buildJar();
    Path input = tempDir.resolve("bad.txt");
    Files.writeString(input, "not a valid line\n", StandardCharsets.UTF_8);
    Process process =
        new ProcessBuilder("java", "-jar", jar.toString(), input.toString())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exitCode = process.waitFor();
    assertEquals(2, exitCode);
    assertTrue(output.contains("line 1: cannot parse dependency"));
  }

  @Test
  void readsFromStdin() throws Exception {
    Path jar = buildJar();
    Process process =
        new ProcessBuilder("java", "-jar", jar.toString()).redirectErrorStream(true).start();
    process.getOutputStream().write(FIXTURE.getBytes(StandardCharsets.UTF_8));
    process.getOutputStream().close();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exitCode = process.waitFor();
    assertEquals(1, exitCode);
    assertTrue(output.contains("Conflict: org.example:core"));
  }

  @Test
  void inProcessTextOutput() {
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    PrintStream out = utf8(outBytes);
    int code = Main.run(new String[] {}, stdin(FIXTURE), out, utf8(new ByteArrayOutputStream()));
    out.flush();
    assertEquals(1, code);
    String text = outBytes.toString(StandardCharsets.UTF_8);
    assertTrue(text.contains("Conflict: org.example:core"));
    assertTrue(text.contains("Versions: 1.0, 2.0"));
    assertTrue(text.contains("Selected: 1.0 (DOWNGRADE)"));
    assertTrue(text.contains("app:1.0 -> core:1.0 (selected)"));
    assertTrue(text.contains("app:1.0 -> lib-a:1.0 -> core:2.0"));
  }

  @Test
  void inProcessJsonOutput() {
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    PrintStream out = utf8(outBytes);
    int code =
        Main.run(
            new String[] {"--format", "json"},
            stdin(FIXTURE),
            out,
            utf8(new ByteArrayOutputStream()));
    out.flush();
    assertEquals(1, code);
    String expected =
        "{\"conflicts\":[{\"groupId\":\"org.example\",\"artifactId\":\"core\","
            + "\"versions\":[\"1.0\",\"2.0\"],\"selected\":\"1.0\","
            + "\"severity\":\"DOWNGRADE\",\"paths\":{\"1.0\":[\"app:1.0 -> core:1.0 (selected)\"],"
            + "\"2.0\":[\"app:1.0 -> lib-a:1.0 -> core:2.0\"]}}]}";
    assertEquals(expected, outBytes.toString(StandardCharsets.UTF_8).trim());
  }

  @Test
  void inProcessExplicitTextFormat() {
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    PrintStream out = utf8(outBytes);
    int code =
        Main.run(
            new String[] {"--format", "text"},
            stdin(FIXTURE),
            out,
            utf8(new ByteArrayOutputStream()));
    out.flush();
    assertEquals(1, code);
    assertTrue(outBytes.toString(StandardCharsets.UTF_8).contains("Conflict: org.example:core"));
  }

  @Test
  void inProcessNoConflictsExitsZero() {
    String clean = "com.example:app:jar:1.0\n+- org.example:core:jar:1.0:compile\n";
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    PrintStream out = utf8(outBytes);
    int code = Main.run(new String[] {}, stdin(clean), out, utf8(new ByteArrayOutputStream()));
    out.flush();
    assertEquals(0, code);
    assertEquals("", outBytes.toString(StandardCharsets.UTF_8));
  }

  @Test
  void inProcessIgnoreRuleSuppresses() {
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    PrintStream out = utf8(outBytes);
    int code =
        Main.run(
            new String[] {"--ignore", "org.example:*"},
            stdin(FIXTURE),
            out,
            utf8(new ByteArrayOutputStream()));
    out.flush();
    assertEquals(0, code);
    assertEquals("", outBytes.toString(StandardCharsets.UTF_8));
  }

  @Test
  void inProcessArgumentErrorsExitTwo() {
    assertCliError(new String[] {"--format"}, "Missing value for --format");
    assertCliError(new String[] {"--format", "xml"}, "Unknown format: xml");
    assertCliError(new String[] {"--ignore"}, "Missing value for --ignore");
    assertCliError(new String[] {"--ignore", "badrule"}, "Invalid ignore rule: badrule");
    assertCliError(new String[] {"a.txt", "b.txt"}, "Only one input file allowed");
  }

  @Test
  void inProcessUnreadableTreeReturns2() {
    ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    PrintStream err = utf8(errBytes);
    int code =
        Main.run(
            new String[] {}, stdin("not a valid line\n"), utf8(new ByteArrayOutputStream()), err);
    err.flush();
    assertEquals(2, code);
    assertTrue(
        errBytes.toString(StandardCharsets.UTF_8).contains("line 1: cannot parse dependency"));
  }

  @Test
  void inProcessFileInput() throws IOException {
    Path input = tempDir.resolve("tree.txt");
    Files.writeString(input, FIXTURE, StandardCharsets.UTF_8);
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    PrintStream out = utf8(outBytes);
    int code =
        Main.run(
            new String[] {input.toString()}, stdin(""), out, utf8(new ByteArrayOutputStream()));
    out.flush();
    assertEquals(1, code);
    assertTrue(outBytes.toString(StandardCharsets.UTF_8).contains("Conflict: org.example:core"));
  }

  @Test
  void inProcessMissingFileReturns2() {
    ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    PrintStream err = utf8(errBytes);
    int code =
        Main.run(
            new String[] {tempDir.resolve("missing.txt").toString()},
            stdin(""),
            utf8(new ByteArrayOutputStream()),
            err);
    err.flush();
    assertEquals(2, code);
    assertTrue(errBytes.toString(StandardCharsets.UTF_8).contains("Error reading input"));
  }

  private static void assertCliError(String[] args, String expectedError) {
    ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    PrintStream err = utf8(errBytes);
    int code = Main.run(args, stdin(""), utf8(new ByteArrayOutputStream()), err);
    err.flush();
    assertEquals(2, code);
    assertTrue(
        errBytes.toString(StandardCharsets.UTF_8).contains(expectedError),
        () -> "stderr was: " + errBytes.toString(StandardCharsets.UTF_8));
  }

  private static PrintStream utf8(ByteArrayOutputStream sink) {
    return new PrintStream(sink, true, StandardCharsets.UTF_8);
  }

  private static ByteArrayInputStream stdin(String text) {
    return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
  }

  private Path buildJar() throws IOException, URISyntaxException {
    Path classesRoot =
        Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Path jarPath = tempDir.resolve("convergence-check-test.jar");
    Manifest manifest = new Manifest();
    manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
    manifest.getMainAttributes().putValue("Main-Class", Main.class.getName());
    try (JarOutputStream jar =
        new JarOutputStream(new FileOutputStream(jarPath.toFile()), manifest)) {
      String prefix = "io/github/trysac/maven_convergence_check/";
      File dir = classesRoot.resolve(prefix).toFile();
      File[] classFiles = dir.listFiles((d, name) -> name.endsWith(".class"));
      if (classFiles != null) {
        for (File classFile : classFiles) {
          JarEntry entry = new JarEntry(prefix + classFile.getName());
          jar.putNextEntry(entry);
          jar.write(Files.readAllBytes(classFile.toPath()));
          jar.closeEntry();
        }
      }
    }
    return jarPath;
  }
}
