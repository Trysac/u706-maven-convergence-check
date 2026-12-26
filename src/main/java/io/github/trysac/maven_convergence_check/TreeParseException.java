package io.github.trysac.maven_convergence_check;

/** Thrown when a dependency tree line cannot be parsed. */
public final class TreeParseException extends IllegalArgumentException {
  private static final long serialVersionUID = 1L;

  private final int lineNumber;

  TreeParseException(int lineNumber) {
    super("line " + lineNumber + ": cannot parse dependency");
    this.lineNumber = lineNumber;
  }

  /**
   * Returns the 1-based line number where parsing failed.
   *
   * @return the failing line number
   */
  public int lineNumber() {
    return lineNumber;
  }
}
