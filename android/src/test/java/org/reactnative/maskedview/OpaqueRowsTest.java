package org.reactnative.maskedview;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OpaqueRowsTest {
  private static OpaqueRows.RowSource rows(final boolean... opaque) {
    return new OpaqueRows.RowSource() {
      @Override
      public boolean isOpaque(int row) {
        return opaque[row];
      }
    };
  }

  private static void assertRows(OpaqueRows rows, int top, int bottom) {
    assertEquals(top, rows.top);
    assertEquals(bottom, rows.bottom);
    assertFalse(rows.isEmpty());
  }

  @Test
  public void aMaskWithNoRowsHasNoOpaqueRows() {
    assertSame(OpaqueRows.NONE, OpaqueRows.longestRun(0, rows()));
  }

  @Test
  public void aMaskWithNoOpaqueRowHasNoOpaqueRows() {
    assertSame(OpaqueRows.NONE, OpaqueRows.longestRun(3, rows(false, false, false)));
  }

  @Test
  public void aFullyOpaqueMaskIsOpaqueEverywhere() {
    assertRows(OpaqueRows.longestRun(3, rows(true, true, true)), 0, 3);
  }

  @Test
  public void aMaskFadingAtBothEdgesIsOpaqueBetweenTheFades() {
    assertRows(OpaqueRows.longestRun(6, rows(false, false, true, true, true, false)), 2, 5);
  }

  @Test
  public void aRunReachingTheTopStartsAtTheFirstRow() {
    assertRows(OpaqueRows.longestRun(4, rows(true, true, false, false)), 0, 2);
  }

  @Test
  public void aRunReachingTheBottomEndsAtTheLastRow() {
    assertRows(OpaqueRows.longestRun(4, rows(false, false, true, true)), 2, 4);
  }

  @Test
  public void theLongestOfSeveralRunsIsChosen() {
    assertRows(OpaqueRows.longestRun(8, rows(true, false, true, true, true, false, true, true)), 2, 5);
  }

  @Test
  public void theFirstOfTwoEqualRunsIsChosen() {
    assertRows(OpaqueRows.longestRun(5, rows(true, true, false, true, true)), 0, 2);
  }

  @Test
  public void aSingleOpaqueRowIsARun() {
    assertRows(OpaqueRows.longestRun(3, rows(false, true, false)), 1, 2);
  }

  @Test
  public void eachRowIsAskedOnce() {
    final int[] asked = new int[4];
    OpaqueRows.longestRun(4, new OpaqueRows.RowSource() {
      @Override
      public boolean isOpaque(int row) {
        asked[row]++;
        return row != 2;
      }
    });
    for (int count : asked) {
      assertEquals(1, count);
    }
  }

  @Test
  public void noRowIsEmpty() {
    assertTrue(OpaqueRows.NONE.isEmpty());
  }

  @Test
  public void clampingToATallerViewKeepsTheRows() {
    assertRows(OpaqueRows.longestRun(4, rows(false, true, true, false)).clampTo(10), 1, 3);
  }

  @Test
  public void clampingToAShorterViewCutsTheRowsAtItsBottom() {
    assertRows(OpaqueRows.longestRun(4, rows(false, true, true, true)).clampTo(3), 1, 3);
  }

  @Test
  public void clampingToAViewEndingAboveTheRowsLeavesNone() {
    assertSame(OpaqueRows.NONE, OpaqueRows.longestRun(4, rows(false, false, true, true)).clampTo(2));
  }

  @Test
  public void clampingToAnEmptyViewLeavesNone() {
    assertSame(OpaqueRows.NONE, OpaqueRows.longestRun(2, rows(true, true)).clampTo(0));
  }

  @Test
  public void clampingNoRowsLeavesNone() {
    assertSame(OpaqueRows.NONE, OpaqueRows.NONE.clampTo(5));
  }

  @Test
  public void aRowOfFullAlphaIsOpaque() {
    assertTrue(OpaqueRows.isOpaque(new int[] {0xFF000000, 0xFFFFFFFF, 0xFF123456}, 3));
  }

  @Test
  public void aRowWithOneTranslucentPixelIsNotOpaque() {
    assertFalse(OpaqueRows.isOpaque(new int[] {0xFF000000, 0xFE000000, 0xFF000000}, 3));
  }

  @Test
  public void aRowWithATransparentPixelIsNotOpaque() {
    assertFalse(OpaqueRows.isOpaque(new int[] {0x00FFFFFF, 0xFF000000}, 2));
  }

  @Test
  public void onlyThePixelsWithinTheWidthAreRead() {
    assertTrue(OpaqueRows.isOpaque(new int[] {0xFF000000, 0xFF000000, 0x00000000}, 2));
  }

  @Test
  public void aRowWithNoPixelsIsNotOpaque() {
    assertFalse(OpaqueRows.isOpaque(new int[0], 0));
  }
}
