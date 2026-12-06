package org.reactnative.maskedview;

import java.nio.ByteBuffer;

final class OpaqueRows {
  interface RowSource {
    boolean isOpaque(int row);
  }

  static final OpaqueRows NONE = new OpaqueRows(0, 0);

  final int top;
  final int bottom;

  private OpaqueRows(int top, int bottom) {
    this.top = top;
    this.bottom = bottom;
  }

  boolean isEmpty() {
    return bottom <= top;
  }

  OpaqueRows clampTo(int height) {
    int clampedTop = Math.max(0, Math.min(top, height));
    int clampedBottom = Math.max(clampedTop, Math.min(bottom, height));
    if (clampedBottom <= clampedTop) {
      return NONE;
    }
    return new OpaqueRows(clampedTop, clampedBottom);
  }

  static OpaqueRows longestRun(int height, RowSource source) {
    int bestTop = 0;
    int bestBottom = 0;
    int runTop = -1;
    for (int row = 0; row <= height; row++) {
      if (runTop < 0 && bestBottom - bestTop >= height - row) {
        break;
      }
      boolean opaque = row < height && source.isOpaque(row);
      if (opaque && runTop < 0) {
        runTop = row;
      } else if (!opaque && runTop >= 0) {
        if (row - runTop > bestBottom - bestTop) {
          bestTop = runTop;
          bestBottom = row;
        }
        runTop = -1;
      }
    }
    if (bestBottom <= bestTop) {
      return NONE;
    }
    return new OpaqueRows(bestTop, bestBottom);
  }

  static long[] words(long[] reusable, ByteBuffer bytes) {
    int count = bytes.capacity() / Long.BYTES;
    long[] words = reusable != null && reusable.length >= count ? reusable : new long[count];
    ByteBuffer source = bytes.duplicate();
    source.clear();
    source.asLongBuffer().get(words, 0, count);
    return words;
  }

  static boolean isOpaque(long[] words, ByteBuffer bytes, int offset, int width) {
    if (width <= 0) {
      return false;
    }
    int end = offset + width;
    int x = offset;
    while (x < end && x % Long.BYTES != 0) {
      if (bytes.get(x) != (byte) 0xFF) {
        return false;
      }
      x++;
    }
    while (x + Long.BYTES <= end) {
      if (words[x / Long.BYTES] != -1L) {
        return false;
      }
      x += Long.BYTES;
    }
    while (x < end) {
      if (bytes.get(x) != (byte) 0xFF) {
        return false;
      }
      x++;
    }
    return true;
  }
}
