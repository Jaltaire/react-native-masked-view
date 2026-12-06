package org.reactnative.maskedview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.view.View;

import com.facebook.react.views.view.ReactViewGroup;

public class RNCMaskedView extends ReactViewGroup {
  private static final String TAG = "RNCMaskedView";

  private Bitmap mBitmapMask = null;
  private boolean mBitmapMaskInvalidated = false;
  private Paint mPaint;
  private PorterDuffXfermode mPorterDuffXferMode;
  private int mRenderingMode = View.LAYER_TYPE_HARDWARE;
  private OpaqueRows mOpaqueRows = OpaqueRows.NONE;

  public RNCMaskedView(Context context) {
    super(context);

    mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    mPorterDuffXferMode = new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
  }

  @Override
  protected void dispatchDraw(Canvas canvas) {
    if (mBitmapMaskInvalidated) {
      // redraw mask element to support animated elements
      updateBitmapMask();

      mBitmapMaskInvalidated = false;
    }

    OpaqueRows opaqueRows = mOpaqueRows.clampTo(getHeight());
    if (mBitmapMask != null && mRenderingMode == View.LAYER_TYPE_HARDWARE && !opaqueRows.isEmpty()) {
      setLayerType(View.LAYER_TYPE_NONE, null);
      drawMaskedRows(canvas, 0, opaqueRows.top);
      drawRows(canvas, opaqueRows.top, opaqueRows.bottom);
      drawMaskedRows(canvas, opaqueRows.bottom, getHeight());
      return;
    }

    super.dispatchDraw(canvas);

    // draw the mask
    if (mBitmapMask != null) {
      setLayerType(mRenderingMode, mPaint);
      drawMask(canvas);
    }
  }

  private void drawRows(Canvas canvas, int top, int bottom) {
    int saveCount = canvas.save();
    canvas.clipRect(0, top, getWidth(), bottom);
    super.dispatchDraw(canvas);
    canvas.restoreToCount(saveCount);
  }

  private void drawMaskedRows(Canvas canvas, int top, int bottom) {
    if (bottom <= top) {
      return;
    }
    int saveCount = canvas.saveLayer(0, top, getWidth(), bottom, null);
    canvas.clipRect(0, top, getWidth(), bottom);
    super.dispatchDraw(canvas);
    drawMask(canvas);
    canvas.restoreToCount(saveCount);
  }

  private void drawMask(Canvas canvas) {
    mPaint.setXfermode(mPorterDuffXferMode);
    canvas.drawBitmap(mBitmapMask, 0, 0, mPaint);
    mPaint.setXfermode(null);
  }

  @Override
  public void onDescendantInvalidated(View child, View target) {
    super.onDescendantInvalidated(child, target);

    if (!mBitmapMaskInvalidated) {
      View maskView = getChildAt(0);
      if (maskView != null) {
        if (maskView.equals(child)) {
          mBitmapMaskInvalidated = true;
        }
      }
    }

    invalidate();
  }

  @Override
  protected void onLayout(boolean changed, int l, int t, int r, int b) {
    super.onLayout(changed, l, t, r, b);

    if (changed) {
      mBitmapMaskInvalidated = true;
    }
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    mBitmapMaskInvalidated = true;
  }

  private void updateBitmapMask() {
    View maskView = getChildAt(0);
    if (maskView != null) {
      maskView.setVisibility(View.VISIBLE);
      if (this.mBitmapMask != null) {
        this.mBitmapMask.recycle();
      }
      this.mBitmapMask = getBitmapFromView(maskView);
      maskView.setVisibility(View.INVISIBLE);
      mOpaqueRows = findOpaqueRows(this.mBitmapMask);
    }
  }

  private static OpaqueRows findOpaqueRows(final Bitmap mask) {
    if (mask == null) {
      return OpaqueRows.NONE;
    }
    final int width = mask.getWidth();
    final int[] pixels = new int[width];
    return OpaqueRows.longestRun(mask.getHeight(), new OpaqueRows.RowSource() {
      @Override
      public boolean isOpaque(int row) {
        mask.getPixels(pixels, 0, width, 0, row, width, 1);
        return OpaqueRows.isOpaque(pixels, width);
      }
    });
  }

  public static Bitmap getBitmapFromView(final View view) {
    view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());

    if (view.getMeasuredWidth() <= 0 || view.getMeasuredHeight() <= 0) {
      return null;
    }

    final Bitmap bitmap = Bitmap.createBitmap(view.getMeasuredWidth(),
            view.getMeasuredHeight(), Bitmap.Config.ARGB_8888);

    final Canvas canvas = new Canvas(bitmap);

    view.draw(canvas);

    return bitmap;
  }

  public void setRenderingMode(String renderingMode) {
    mRenderingMode = renderingMode.equals("software") ? View.LAYER_TYPE_SOFTWARE : View.LAYER_TYPE_HARDWARE;
  }
}
