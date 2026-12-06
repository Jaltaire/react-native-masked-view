package org.reactnative.maskedview;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;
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
  public void eachRowIsAskedAtMostOnce() {
    final int[] asked = new int[6];
    OpaqueRows.longestRun(6, new OpaqueRows.RowSource() {
      @Override
      public boolean isOpaque(int row) {
        asked[row]++;
        return row != 2;
      }
    });
    for (int count : asked) {
      assertTrue(count <= 1);
    }
  }

  @Test
  public void rowsThatCannotBeatTheLongestRunAreNotRead() {
    final int[] asked = new int[6];
    OpaqueRows rows = OpaqueRows.longestRun(6, new OpaqueRows.RowSource() {
      @Override
      public boolean isOpaque(int row) {
        asked[row]++;
        return row < 4;
      }
    });
    assertRows(rows, 0, 4);
    assertEquals(1, asked[4]);
    assertEquals(0, asked[5]);
  }

  @Test
  public void aLaterRunThatCouldStillWinIsRead() {
    assertRows(OpaqueRows.longestRun(7, rows(true, false, false, true, true, true, false)), 3, 6);
  }

  @Test
  public void aLaterRunThatCouldOnlyTieIsNotRead() {
    final int[] asked = new int[5];
    OpaqueRows rows = OpaqueRows.longestRun(5, new OpaqueRows.RowSource() {
      @Override
      public boolean isOpaque(int row) {
        asked[row]++;
        return row != 2;
      }
    });
    assertRows(rows, 0, 2);
    assertEquals(0, asked[3]);
    assertEquals(0, asked[4]);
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

  private static ByteBuffer alpha(int... values) {
    ByteBuffer buffer = ByteBuffer.allocate(values.length);
    for (int value : values) {
      buffer.put((byte) value);
    }
    return buffer;
  }

  private static int[] filled(int count, int value) {
    int[] values = new int[count];
    java.util.Arrays.fill(values, value);
    return values;
  }

  private static boolean isOpaque(ByteBuffer alpha, int offset, int width) {
    return OpaqueRows.isOpaque(OpaqueRows.words(null, alpha), alpha, offset, width);
  }

  @Test
  public void wordsHoldEveryWholeGroupOfEightBytes() {
    assertEquals(2, OpaqueRows.words(null, alpha(filled(19, 0xFF))).length);
    assertEquals(-1L, OpaqueRows.words(null, alpha(filled(16, 0xFF)))[1]);
  }

  @Test
  public void wordsLongEnoughAreReused() {
    long[] words = OpaqueRows.words(null, alpha(filled(16, 0xFF)));
    assertSame(words, OpaqueRows.words(words, alpha(filled(16, 0x00))));
    assertEquals(0L, words[0]);
  }

  @Test
  public void wordsTooShortAreReplaced() {
    long[] words = OpaqueRows.words(null, alpha(filled(8, 0xFF)));
    assertEquals(3, OpaqueRows.words(words, alpha(filled(24, 0xFF))).length);
  }

  @Test
  public void wordsAreReadFromTheWholeBufferWhereverItsPositionIs() {
    ByteBuffer bytes = alpha(filled(16, 0xFF));
    bytes.position(9);
    assertEquals(-1L, OpaqueRows.words(null, bytes)[0]);
    assertEquals(9, bytes.position());
  }

  @Test
  public void aRowStartingInsideAWordIsReadByteByByteUntilTheWordEnds() {
    int[] values = filled(24, 0xFF);
    values[2] = 0x00;
    ByteBuffer buffer = alpha(values);
    assertTrue(isOpaque(buffer, 3, 13));
    assertFalse(isOpaque(buffer, 1, 13));
  }

  @Test
  public void aTranslucentPixelBeforeTheFirstWholeWordIsFound() {
    int[] values = filled(24, 0xFF);
    values[6] = 0xFE;
    assertFalse(isOpaque(alpha(values), 5, 12));
  }

  @Test
  public void aTranslucentPixelAfterTheLastWholeWordIsFound() {
    int[] values = filled(24, 0xFF);
    values[18] = 0xFE;
    assertFalse(isOpaque(alpha(values), 5, 14));
    assertTrue(isOpaque(alpha(values), 5, 13));
  }

  @Test
  public void aRowOfFullAlphaIsOpaque() {
    assertTrue(isOpaque(alpha(filled(19, 0xFF)), 0, 19));
  }

  @Test
  public void aRowWithOneTranslucentPixelIsNotOpaque() {
    int[] values = filled(16, 0xFF);
    values[5] = 0xFE;
    assertFalse(isOpaque(alpha(values), 0, 16));
  }

  @Test
  public void aRowWithATranslucentLastPixelIsNotOpaque() {
    int[] values = filled(19, 0xFF);
    values[18] = 0xFE;
    assertFalse(isOpaque(alpha(values), 0, 19));
  }

  @Test
  public void aRowWithATransparentPixelIsNotOpaque() {
    int[] values = filled(9, 0xFF);
    values[0] = 0x00;
    assertFalse(isOpaque(alpha(values), 0, 9));
  }

  @Test
  public void onlyThePixelsWithinTheWidthAreRead() {
    assertTrue(isOpaque(alpha(0xFF, 0xFF, 0x00), 0, 2));
  }

  @Test
  public void aRowIsReadFromItsOffset() {
    int[] values = filled(20, 0xFF);
    values[3] = 0x00;
    ByteBuffer buffer = alpha(values);
    assertFalse(isOpaque(buffer, 0, 10));
    assertTrue(isOpaque(buffer, 10, 10));
  }

  @Test
  public void rowsCanBeReadInAnyOrderFromOneBuffer() {
    int[] values = filled(24, 0xFF);
    values[1] = 0x00;
    ByteBuffer buffer = alpha(values);
    long[] words = OpaqueRows.words(null, buffer);
    assertTrue(OpaqueRows.isOpaque(words, buffer, 16, 8));
    assertFalse(OpaqueRows.isOpaque(words, buffer, 0, 8));
    assertTrue(OpaqueRows.isOpaque(words, buffer, 8, 8));
  }

  @Test
  public void aRowWithNoPixelsIsNotOpaque() {
    assertFalse(isOpaque(alpha(), 0, 0));
  }
}
