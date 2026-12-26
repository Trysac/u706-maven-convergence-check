package io.github.trysac.maven_convergence_check;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Result of parsing a dependency tree; pass it to {@link ConvergenceChecker#check}. */
public final class TreeParseResult {
  private final DependencyNode root;
  private final List<DependencyNode> allNodes;

  TreeParseResult(DependencyNode root, List<DependencyNode> allNodes) {
    this.root = root;
    this.allNodes = new ArrayList<>(allNodes);
  }

  DependencyNode root() {
    return root;
  }

  List<DependencyNode> allNodes() {
    return Collections.unmodifiableList(allNodes);
  }
}
