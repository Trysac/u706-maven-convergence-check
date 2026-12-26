package io.github.trysac.maven_convergence_check;

/** Immutable representation of a Maven dependency coordinate. */
final class Dependency {
  private final String groupId;
  private final String artifactId;
  private final String version;
  private final String type;
  private final String classifier;
  private final String scope;

  Dependency(
      String groupId,
      String artifactId,
      String version,
      String type,
      String classifier,
      String scope) {
    this.groupId = groupId;
    this.artifactId = artifactId;
    this.version = version;
    this.type = type;
    this.classifier = classifier;
    this.scope = scope;
  }

  String groupId() {
    return groupId;
  }

  String artifactId() {
    return artifactId;
  }

  String version() {
    return version;
  }

  String type() {
    return type;
  }

  String classifier() {
    return classifier;
  }

  String scope() {
    return scope;
  }

  /** Returns a short display form: {@code artifactId:version}. */
  String shortName() {
    return artifactId + ":" + version;
  }
}
