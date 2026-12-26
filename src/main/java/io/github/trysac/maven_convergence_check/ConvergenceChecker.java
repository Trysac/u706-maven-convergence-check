package io.github.trysac.maven_convergence_check;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Detects version conflicts in a parsed dependency tree. */
public final class ConvergenceChecker {

  /** Creates a checker. */
  public ConvergenceChecker() {}

  /**
   * Finds all convergence conflicts in the given tree.
   *
   * @param tree parsed dependency tree
   * @return list of conflicts, sorted by {@code groupId:artifactId}
   */
  public List<Conflict> check(TreeParseResult tree) {
    Map<String, GroupInfo> groups = new HashMap<>();
    for (DependencyNode node : tree.allNodes()) {
      Dependency dep = node.dependency();
      String key = dep.groupId() + ":" + dep.artifactId();
      groups.computeIfAbsent(key, k -> new GroupInfo(dep.groupId(), dep.artifactId())).add(node);
    }
    List<Conflict> conflicts = new ArrayList<>();
    for (GroupInfo info : groups.values()) {
      if (info.versions.size() <= 1) {
        continue;
      }
      String selected = info.determineSelected();
      String newest = info.newestVersion();
      Conflict.Severity severity =
          VersionComparator.compare(selected, newest) == 0
              ? Conflict.Severity.UPGRADE
              : Conflict.Severity.DOWNGRADE;
      Map<String, List<String>> pathsByVersion = new LinkedHashMap<>();
      for (String version : info.versions) {
        List<String> paths = new ArrayList<>();
        for (DependencyNode node : info.nodesByVersion.get(version)) {
          paths.add(formatPath(node, version.equals(selected)));
        }
        pathsByVersion.put(version, paths);
      }
      conflicts.add(
          new Conflict(
              info.groupId,
              info.artifactId,
              new ArrayList<>(info.versions),
              selected,
              severity,
              pathsByVersion));
    }
    conflicts.sort(
        (a, b) ->
            (a.groupId() + ":" + a.artifactId()).compareTo(b.groupId() + ":" + b.artifactId()));
    return conflicts;
  }

  private static String formatPath(DependencyNode node, boolean selected) {
    List<DependencyNode> pathNodes = node.pathFromRoot();
    List<String> parts = new ArrayList<>();
    for (DependencyNode p : pathNodes) {
      parts.add(p.dependency().shortName());
    }
    String path = String.join(" -> ", parts);
    if (selected) {
      path += " (selected)";
    }
    return path;
  }

  private static final class GroupInfo {
    final String groupId;
    final String artifactId;
    final Set<String> versions = new LinkedHashSet<>();
    final List<DependencyNode> nodes = new ArrayList<>();
    final Map<String, List<DependencyNode>> nodesByVersion = new HashMap<>();

    GroupInfo(String groupId, String artifactId) {
      this.groupId = groupId;
      this.artifactId = artifactId;
    }

    void add(DependencyNode node) {
      String version = node.dependency().version();
      versions.add(version);
      nodes.add(node);
      nodesByVersion.computeIfAbsent(version, v -> new ArrayList<>()).add(node);
    }

    String newestVersion() {
      return versions.stream().max(VersionComparator::compare).orElseThrow();
    }

    String determineSelected() {
      // A conflict marker names what Maven actually selected.
      for (DependencyNode node : nodes) {
        if (node.winnerVersion() != null) {
          return node.winnerVersion();
        }
      }
      // Otherwise prefer the shallowest non-omitted node in document order.
      DependencyNode selectedNode = null;
      int minDepth = Integer.MAX_VALUE;
      for (DependencyNode node : nodes) {
        if (node.isOmitted()) {
          continue;
        }
        int depth = node.pathFromRoot().size();
        if (depth < minDepth) {
          selectedNode = node;
          minDepth = depth;
        }
      }
      if (selectedNode != null) {
        return selectedNode.dependency().version();
      }
      // fallback: shallowest among all nodes
      for (DependencyNode node : nodes) {
        int depth = node.pathFromRoot().size();
        if (depth < minDepth) {
          selectedNode = node;
          minDepth = depth;
        }
      }
      return selectedNode != null
          ? selectedNode.dependency().version()
          : versions.iterator().next();
    }
  }
}
