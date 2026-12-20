package com.bkggds.denimg;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.widget.ImageView;

/** ImageView with pinch / double-tap zoom, one-finger pan while zoomed and a reset. */
public class ZoomImageView extends ImageView {

    public interface OnZoomChangedListener {
        void onZoomChanged(boolean zoomed);
    }

    private static final float MIN_SCALE = 1f;
    private static final float MAX_SCALE = 6f;
    private static final float DOUBLE_TAP_SCALE = 2.5f;

    private final Matrix baseMatrix = new Matrix();
    private final Matrix suppMatrix = new Matrix();
    private final Matrix drawMatrix = new Matrix();
    private final float[] values = new float[9];
    private final RectF baseRect = new RectF();
    private final RectF mappedRect = new RectF();

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;
    private OnZoomChangedListener zoomListener;
    private boolean lastZoomed = false;
    private boolean configured = false;

    private float lastTouchX, lastTouchY;
    private boolean dragging = false;
    private final int touchSlop;

    public ZoomImageView(Context context) {
        this(context, null);
    }

    public ZoomImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                float current = getScale();
                float target = current * factor;
                if (target > MAX_SCALE) factor = MAX_SCALE / current;
                else if (target < MIN_SCALE) factor = MIN_SCALE / current;
                if (factor != 1f) {
                    suppMatrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
                    clampAndApply();
                }
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (getScale() > 1.05f) {
                    resetZoom();
                } else {
                    float factor = DOUBLE_TAP_SCALE / getScale();
                    suppMatrix.postScale(factor, factor, e.getX(), e.getY());
                    clampAndApply();
                }
                return true;
            }

            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }
        });
        gestureDetector.setIsLongpressEnabled(false);
    }

    public void setOnZoomChangedListener(OnZoomChangedListener l) {
        zoomListener = l;
        lastZoomed = isZoomed();
        if (zoomListener != null) zoomListener.onZoomChanged(lastZoomed);
    }

    @Override
    public void setImageBitmap(Bitmap bm) {
        super.setImageBitmap(bm);
        resetZoom();
        configureBaseMatrix();
    }

    @Override
    public void setImageDrawable(Drawable drawable) {
        super.setImageDrawable(drawable);
        resetZoom();
        configureBaseMatrix();
    }

    /**
     * Swaps the bitmap while keeping the current zoom and pan. Used for before/after comparison so
     * toggling Original / Result never jumps back to the unzoomed view. A first image resets as usual.
     */
    public void setImageBitmapKeepState(Bitmap bm) {
        boolean hadImage = hasRealImage() && configured;
        Matrix keep = new Matrix(suppMatrix);
        super.setImageBitmap(bm);
        if (bm == null || !hasRealImage()) {
            // Don't leave an empty bitmap drawable behind that would swallow taps when no image is shown.
            super.setImageDrawable(null);
            resetZoom();
            configureBaseMatrix();
            return;
        }
        if (hadImage && configured) {
            suppMatrix.set(keep);
            clampAndApply();
        }
    }

    /** True only when a real, measurable image is shown. */
    private boolean hasRealImage() {
        Drawable d = getDrawable();
        return d != null && d.getIntrinsicWidth() > 0 && d.getIntrinsicHeight() > 0;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        configureBaseMatrix();
    }

    private void configureBaseMatrix() {
        Drawable d = getDrawable();
        int vw = getWidth() - getPaddingLeft() - getPaddingRight();
        int vh = getHeight() - getPaddingTop() - getPaddingBottom();
        int dw = d == null ? 0 : d.getIntrinsicWidth();
        int dh = d == null ? 0 : d.getIntrinsicHeight();
        if (d == null || dw <= 0 || dh <= 0 || vw <= 0 || vh <= 0) {
            configured = false;
            suppMatrix.reset();
            return;
        }
        baseRect.set(0, 0, dw, dh);
        float scale = Math.min(vw / (float) dw, vh / (float) dh);
        float dx = (vw - dw * scale) / 2f + getPaddingLeft();
        float dy = (vh - dh * scale) / 2f + getPaddingTop();
        baseMatrix.reset();
        baseMatrix.postScale(scale, scale);
        baseMatrix.postTranslate(dx, dy);
        suppMatrix.reset();
        configured = true;
        applyMatrix();
    }

    private float getScale() {
        suppMatrix.getValues(values);
        return values[Matrix.MSCALE_X];
    }

    public boolean isZoomed() {
        return hasRealImage() && getScale() > 1.01f;
    }

    public void resetZoom() {
        suppMatrix.reset();
        if (configured) applyMatrix();
        else notifyZoom();
    }

    /** Zooms to 2.5x around the centre of the view (used by the on-screen zoom button). */
    public void zoomToCenter() {
        if (!configured) return;
        float factor = DOUBLE_TAP_SCALE / getScale();
        if (factor == 1f) return;
        suppMatrix.postScale(factor, factor, getWidth() / 2f, getHeight() / 2f);
        clampAndApply();
    }

    private void clampAndApply() {
        if (!configured) return;
        drawMatrix.set(baseMatrix);
        drawMatrix.postConcat(suppMatrix);
        drawMatrix.mapRect(mappedRect, baseRect);
        float vw = getWidth() - getPaddingLeft() - getPaddingRight();
        float vh = getHeight() - getPaddingTop() - getPaddingBottom();
        float offX = getPaddingLeft();
        float offY = getPaddingTop();
        float dx = 0, dy = 0;
        if (mappedRect.width() <= vw) {
            dx = offX + vw / 2f - mappedRect.centerX();
        } else {
            if (mappedRect.left > offX) dx = offX - mappedRect.left;
            else if (mappedRect.right < offX + vw) dx = offX + vw - mappedRect.right;
        }
        if (mappedRect.height() <= vh) {
            dy = offY + vh / 2f - mappedRect.centerY();
        } else {
            if (mappedRect.top > offY) dy = offY - mappedRect.top;
            else if (mappedRect.bottom < offY + vh) dy = offY + vh - mappedRect.bottom;
        }
        if (dx != 0f || dy != 0f) suppMatrix.postTranslate(dx, dy);
        applyMatrix();
    }

    private void applyMatrix() {
        drawMatrix.set(baseMatrix);
        drawMatrix.postConcat(suppMatrix);
        setImageMatrix(drawMatrix);
        invalidate();
        notifyZoom();
    }

    private void notifyZoom() {
        boolean z = isZoomed();
        if (z != lastZoomed) {
            lastZoomed = z;
            if (zoomListener != null) zoomListener.onZoomChanged(z);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!hasRealImage() || !configured) return false;
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);

        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                dragging = false;
                disallowIntercept(isZoomed());
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                dragging = false;
                disallowIntercept(true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress() && event.getPointerCount() == 1 && getScale() > 1.01f) {
                    float x = event.getX();
                    float y = event.getY();
                    if (!dragging) {
                        if (Math.abs(x - lastTouchX) > touchSlop || Math.abs(y - lastTouchY) > touchSlop) {
                            dragging = true;
                            disallowIntercept(true);
                        } else {
                            break;
                        }
                    }
                    float dx = x - lastTouchX;
                    float dy = y - lastTouchY;
                    lastTouchX = x;
                    lastTouchY = y;
                    suppMatrix.postTranslate(dx, dy);
                    clampAndApply();
                }
                break;
            case MotionEvent.ACTION_POINTER_UP:
                dragging = false;
                disallowIntercept(true);
                break;
            case MotionEvent.ACTION_UP:
                dragging = false;
                disallowIntercept(isZoomed());
                performClick();
                break;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                disallowIntercept(false);
                break;
            default:
                break;
        }
        return true;
    }

    private void disallowIntercept(boolean disallow) {
        ViewParent p = getParent();
        if (p != null) p.requestDisallowInterceptTouchEvent(disallow);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
