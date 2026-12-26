package io.github.trysac.maven_convergence_check;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compares version strings following Maven's numeric and qualifier ordering. */
final class VersionComparator {
  private VersionComparator() {}

  /**
   * Compares two version strings.
   *
   * @return negative if {@code a < b}, zero if equal, positive if {@code a > b}
   */
  static int compare(String a, String b) {
    List<Token> tokensA = tokenize(a);
    List<Token> tokensB = tokenize(b);
    int maxLen = Math.max(tokensA.size(), tokensB.size());
    for (int i = 0; i < maxLen; i++) {
      Token ta = i < tokensA.size() ? tokensA.get(i) : Token.missing();
      Token tb = i < tokensB.size() ? tokensB.get(i) : Token.missing();
      int cmp = ta.compareTo(tb);
      if (cmp != 0) {
        return cmp;
      }
    }
    return 0;
  }

  private static List<Token> tokenize(String version) {
    List<Token> tokens = new ArrayList<>();
    int i = 0;
    while (i < version.length()) {
      char c = version.charAt(i);
      if (c == '.' || c == '-' || c == '_') {
        i++;
        continue;
      }
      if (Character.isDigit(c)) {
        int start = i;
        while (i < version.length() && Character.isDigit(version.charAt(i))) {
          i++;
        }
        tokens.add(Token.numeric(normalizeNumeric(version.substring(start, i))));
      } else {
        int start = i;
        while (i < version.length()
            && !Character.isDigit(version.charAt(i))
            && version.charAt(i) != '.'
            && version.charAt(i) != '-'
            && version.charAt(i) != '_') {
          i++;
        }
        tokens.add(Token.qualifier(version.substring(start, i).toLowerCase(Locale.ROOT)));
      }
    }
    return tokens;
  }

  private static String normalizeNumeric(String digits) {
    int firstNonZero = 0;
    while (firstNonZero < digits.length() && digits.charAt(firstNonZero) == '0') {
      firstNonZero++;
    }
    return firstNonZero == digits.length() ? "0" : digits.substring(firstNonZero);
  }

  private record Token(String numeric, String qualifier) {
    static Token numeric(String value) {
      return new Token(value, null);
    }

    static Token qualifier(String value) {
      return new Token(null, value);
    }

    static Token missing() {
      return new Token(null, "");
    }

    int compareTo(Token other) {
      if (numeric != null && other.numeric != null) {
        return compareNumeric(numeric, other.numeric);
      }
      if (numeric != null) {
        // numeric vs qualifier: numeric is greater than any qualifier.
        return 1;
      }
      if (other.numeric != null) {
        return -1;
      }
      int rankA = qualifierRank(qualifier);
      int rankB = qualifierRank(other.qualifier);
      if (rankA != rankB) {
        return Integer.compare(rankA, rankB);
      }
      if (rankA == 10) {
        return qualifier.compareTo(other.qualifier);
      }
      return 0;
    }

    private static int compareNumeric(String a, String b) {
      if (a.length() != b.length()) {
        return Integer.compare(a.length(), b.length());
      }
      return a.compareTo(b);
    }

    private static int qualifierRank(String q) {
      return switch (q) {
        case "alpha" -> 0;
        case "beta" -> 1;
        case "milestone" -> 2;
        case "rc" -> 3;
        case "snapshot" -> 4;
        case "" -> 5;
        case "sp" -> 6;
        case "final" -> 7;
        case "ga" -> 8;
        case "release" -> 9;
        default -> 10;
      };
    }
  }
}
