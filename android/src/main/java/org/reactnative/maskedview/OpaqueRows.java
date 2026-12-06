package org.reactnative.maskedview;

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

  static boolean isOpaque(int[] pixels, int width) {
    if (width <= 0) {
      return false;
    }
    for (int x = 0; x < width; x++) {
      if ((pixels[x] >>> 24) != 0xFF) {
        return false;
      }
    }
    return true;
  }
}
