package io.github.trysac.maven_convergence_check;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VersionComparatorTest {

  @Test
  void numericComparison() {
    assertTrue(VersionComparator.compare("1.10", "1.9") > 0);
    assertTrue(VersionComparator.compare("1.9", "1.10") < 0);
    assertTrue(VersionComparator.compare("1.0", "1.0") == 0);
  }

  @Test
  void snapshotOlderThanRelease() {
    assertTrue(VersionComparator.compare("1.0-SNAPSHOT", "1.0") < 0);
    assertTrue(VersionComparator.compare("1.0", "1.0-SNAPSHOT") > 0);
  }

  @Test
  void qualifierOrdering() {
    assertTrue(VersionComparator.compare("1.0-alpha", "1.0-beta") < 0);
    assertTrue(VersionComparator.compare("1.0-rc", "1.0") < 0);
  }

  @Test
  void mixedSegments() {
    assertTrue(VersionComparator.compare("2.0.1", "2.0.10") < 0);
    assertTrue(VersionComparator.compare("1.0.0", "1.0") > 0);
  }

  @Test
  void remainingQualifierRanks() {
    assertTrue(VersionComparator.compare("1.0-milestone", "1.0-rc") < 0);
    assertTrue(VersionComparator.compare("1.0-sp", "1.0-final") < 0);
    assertTrue(VersionComparator.compare("1.0-final", "1.0-ga") < 0);
    assertTrue(VersionComparator.compare("1.0-ga", "1.0-release") < 0);
    assertTrue(VersionComparator.compare("1.0-release", "1.0-zzz") < 0);
  }

  @Test
  void numericVersusQualifier() {
    assertTrue(VersionComparator.compare("1.0.1", "1.0-rc") > 0);
    assertTrue(VersionComparator.compare("1.0-rc", "1.0.1") < 0);
  }

  @Test
  void veryLongNumericSegmentsCompareNumerically() {
    assertTrue(VersionComparator.compare("1.0.20240101123456", "1.0.9") > 0);
    assertTrue(VersionComparator.compare("1.0.9", "1.0.20240101123456") < 0);
    assertTrue(VersionComparator.compare("1.0.2147483648", "1.0.2147483648") == 0);
  }

  @Test
  void unknownQualifiersAreDistinct() {
    assertTrue(VersionComparator.compare("31.1-jre", "31.1-android") != 0);
    assertTrue(VersionComparator.compare("31.1-android", "31.1-jre") != 0);
  }
}
