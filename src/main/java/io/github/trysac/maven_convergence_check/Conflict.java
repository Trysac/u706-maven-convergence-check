package io.github.trysac.maven_convergence_check;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Represents a version conflict for a single {@code groupId:artifactId}. */
public final class Conflict {
  /** Severity of the conflict relative to the newest available version. */
  public enum Severity {
    /** The selected version is the newest available. */
    UPGRADE,
    /** The selected version is older than the newest available. */
    DOWNGRADE
  }

  private final String groupId;
  private final String artifactId;
  private final List<String> versions;
  private final String selectedVersion;
  private final Severity severity;
  private final Map<String, List<String>> pathsByVersion;

  Conflict(
      String groupId,
      String artifactId,
      List<String> versions,
      String selectedVersion,
      Severity severity,
      Map<String, List<String>> pathsByVersion) {
    this.groupId = groupId;
    this.artifactId = artifactId;
    this.versions = new ArrayList<>(versions);
    this.versions.sort(VersionComparator::compare);
    this.selectedVersion = selectedVersion;
    this.severity = severity;
    this.pathsByVersion = new LinkedHashMap<>();
    for (String v : this.versions) {
      List<String> paths = pathsByVersion.get(v);
      this.pathsByVersion.put(v, paths == null ? List.of() : Collections.unmodifiableList(paths));
    }
  }

  /**
   * Group ID of the conflicting artifact.
   *
   * @return the group ID
   */
  public String groupId() {
    return groupId;
  }

  /**
   * Artifact ID of the conflicting artifact.
   *
   * @return the artifact ID
   */
  public String artifactId() {
    return artifactId;
  }

  /**
   * Sorted list of all versions seen for this artifact.
   *
   * @return the sorted versions
   */
  public List<String> versions() {
    return Collections.unmodifiableList(versions);
  }

  /**
   * The version that Maven selected as the winner.
   *
   * @return the selected version
   */
  public String selected() {
    return selectedVersion;
  }

  /**
   * Whether the project was upgraded or downgraded relative to the newest version.
   *
   * @return the conflict severity
   */
  public Severity severity() {
    return severity;
  }

  /**
   * Returns all root-to-node paths for the given version, formatted as {@code artifactId:version}
   * arrows. Paths for the selected version have {@code (selected)} appended.
   *
   * @param version the dependency version to fetch paths for
   * @return the paths leading to that version, or an empty list if unknown
   */
  public List<String> pathsForVersion(String version) {
    List<String> paths = pathsByVersion.get(version);
    if (paths == null) {
      return List.of();
    }
    return Collections.unmodifiableList(paths);
  }

  /**
   * Returns a human-readable report of this conflict.
   *
   * @return the formatted report
   */
  public String describe() {
    StringBuilder sb = new StringBuilder();
    sb.append("Conflict: ").append(groupId).append(':').append(artifactId).append('\n');
    sb.append("  Versions: ").append(String.join(", ", versions)).append('\n');
    sb.append("  Selected: ").append(selectedVersion).append(" (").append(severity).append(")\n");
    sb.append("  Paths:\n");
    for (String version : versions) {
      for (String path : pathsForVersion(version)) {
        sb.append("    - ").append(path).append('\n');
      }
    }
    return sb.toString();
  }
}
