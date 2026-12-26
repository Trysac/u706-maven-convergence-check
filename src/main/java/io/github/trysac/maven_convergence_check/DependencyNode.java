package io.github.trysac.maven_convergence_check;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A node in the dependency tree, augmented with parsing metadata. */
final class DependencyNode {
  private final Dependency dependency;
  private final int lineNumber;
  private final boolean omitted;
  private final String omissionType; // "conflict", "duplicate", "cycle", or null
  private final String winnerVersion; // from "omitted for conflict with X"
  private final List<DependencyNode> children = new ArrayList<>();
  private DependencyNode parent;

  DependencyNode(
      Dependency dependency,
      int lineNumber,
      boolean omitted,
      String omissionType,
      String winnerVersion) {
    this.dependency = dependency;
    this.lineNumber = lineNumber;
    this.omitted = omitted;
    this.omissionType = omissionType;
    this.winnerVersion = winnerVersion;
  }

  Dependency dependency() {
    return dependency;
  }

  int lineNumber() {
    return lineNumber;
  }

  boolean isOmitted() {
    return omitted;
  }

  String omissionType() {
    return omissionType;
  }

  String winnerVersion() {
    return winnerVersion;
  }

  List<DependencyNode> children() {
    return Collections.unmodifiableList(children);
  }

  void addChild(DependencyNode child) {
    children.add(child);
    child.parent = this;
  }

  DependencyNode parent() {
    return parent;
  }

  /** Returns the path from this node up to the root (exclusive of root). */
  List<DependencyNode> pathFromRoot() {
    List<DependencyNode> path = new ArrayList<>();
    DependencyNode current = this;
    while (current != null && current.parent() != null) {
      path.add(current);
      current = current.parent();
    }
    if (current != null) {
      path.add(current); // root
    }
    Collections.reverse(path);
    return path;
  }
}
