package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;

import java.util.ArrayList;

/** A single image rectangle maps touches, markers and hints to the original painting. */
final class ArtView extends View {
    interface Hit { void at(float x, float y); }

    private static final class Mark {
        final float x, y;
        final int color;
        Mark(float x, float y, int color) { this.x = x; this.y = y; this.color = color; }
    }

    private final Bitmap art;
    private final Hit hit;
    private final ArrayList<Mark> marks = new ArrayList<>();
    private final RectF image = new RectF(), visible = new RectF();
    private final Path clip = new Path();
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final int maxHeight, slop, doubleTapSlop;
    private final float dp;
    private final ScaleGestureDetector pinch;

    private float scale = 1, offsetX, offsetY;
    private float downX, downY, lastX, lastY;
    private boolean tap, multi, secondTap;
    private Runnable pendingTap;
    private float firstX, firstY;
    private long firstUp;
    private float hintX = -1, hintY = -1;
    private float cursorX = .5f, cursorY = .5f;
    private boolean cursor;

    ArtView(MainActivity a, Bitmap art, Hit hit) {
        super(a);
        this.art = art;
        this.hit = hit;
        maxHeight = a.dp(art.getHeight() > art.getWidth() ? 385 : 330);
        dp = getResources().getDisplayMetrics().density;
        ViewConfiguration config = ViewConfiguration.get(a);
        slop = config.getScaledTouchSlop();
        doubleTapSlop = Math.min(config.getScaledDoubleTapSlop(), a.dp(36));
        setClickable(true);
        setFocusable(true);
        setContentDescription("Картина. Выбери участок касанием. Двойное касание меняет масштаб. Можно раздвинуть пальцы.");
        pinch = new ScaleGestureDetector(a, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                scaleAt(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
        pinch.setStylusScaleEnabled(false);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = resolveSize(art.getWidth(), widthSpec);
        int h = Math.round(w * (float) art.getHeight() / art.getWidth());
        setMeasuredDimension(w, resolveSize(Math.min(maxHeight, h), heightSpec));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        // The instruction may reflow as the target changes in full-screen mode.
        // Preserve the same centre in artwork coordinates across viewport changes.
        float cx = image.isEmpty() ? .5f : (oldW*.5f-image.left)/image.width();
        float cy = image.isEmpty() ? .5f : (oldH*.5f-image.top)/image.height();
        if (hintX >= 0 && hintY >= 0) { cx = hintX; cy = hintY; }
        float fit = Math.min((float) w/art.getWidth(), (float) h/art.getHeight());
        offsetX = (.5f-cx)*art.getWidth()*fit*scale;
        offsetY = (.5f-cy)*art.getHeight()*fit*scale;
        layoutImage();
    }

    private static float bound(float value, float limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    private void layoutImage() {
        float fit = Math.min((float) getWidth()/art.getWidth(), (float) getHeight()/art.getHeight());
        float w = art.getWidth()*fit*scale, h = art.getHeight()*fit*scale;
        float left = (getWidth()-w)/2, top = (getHeight()-h)/2;
        offsetX = bound(offsetX, Math.max(0, -left));
        offsetY = bound(offsetY, Math.max(0, -top));
        image.set(left+offsetX, top+offsetY, left+offsetX+w, top+offsetY+h);
        visible.set(image);
        visible.intersect(0, 0, getWidth(), getHeight());
        clip.rewind();
        clip.addRoundRect(visible, 16*dp, 16*dp, Path.Direction.CW);
        invalidate();
    }

    float screenX(float x) { return image.left + image.width()*x; }
    float screenY(float y) { return image.top + image.height()*y; }

    private void scaleAt(float factor, float x, float y) {
        float next = Math.max(1, Math.min(4, scale*factor));
        float ratio = next/scale;
        offsetX = x - getWidth()/2f + (image.centerX()-x)*ratio;
        offsetY = y - getHeight()/2f + (image.centerY()-y)*ratio;
        scale = next;
        layoutImage();
    }

    float zoomLevel() { return scale; }

    void zoom(float factor) {
        cancelTap();
        if (factor == 1) {
            scale = 1;
            offsetX = offsetY = 0;
            layoutImage();
        } else {
            scaleAt(factor, getWidth()/2f, getHeight()/2f);
        }
        cursor = false;
    }

    void mark(float x, float y, int color) {
        marks.add(new Mark(x, y, color));
        invalidate();
    }

    void hint(float x, float y) {
        hintX = x;
        hintY = y;
        cursor = false;
        if (x >= 0 && y >= 0) {
            cursorX = x;
            cursorY = y;
            if (scale > 1) {
                offsetX += getWidth()/2f - screenX(x);
                offsetY += getHeight()/2f - screenY(y);
                layoutImage();
            }
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (image.isEmpty()) return;
        canvas.save();
        canvas.clipPath(clip);
        brush.setColor(0xffffffff);
        brush.setStyle(Paint.Style.FILL);
        canvas.drawBitmap(art, null, image, brush);
        for (Mark m : marks) {
            float x = screenX(m.x), y = screenY(m.y);
            brush.setColor(0xdd21352a);
            canvas.drawCircle(x,y,7*dp,brush);
            brush.setColor(0xffffffff);
            canvas.drawCircle(x,y,6*dp,brush);
            brush.setColor(m.color);
            canvas.drawCircle(x,y,4*dp,brush);
        }
        if (hintX >= 0 && hintY >= 0) ring(canvas, hintX, hintY, 20);
        if (cursor) ring(canvas, cursorX, cursorY, 11);
        canvas.restore();
    }

    private void ring(Canvas c, float x, float y, int radius) {
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(5*dp);
        brush.setColor(0xe021352a);
        c.drawCircle(screenX(x),screenY(y),radius*dp,brush);
        brush.setStrokeWidth(2.5f*dp);
        brush.setColor(0xffffffff);
        c.drawCircle(screenX(x),screenY(y),radius*dp,brush);
    }

    private void intercept(boolean disallow) {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(disallow);
    }

    private void cancelTap() {
        if (pendingTap != null) {
            removeCallbacks(pendingTap);
            pendingTap = null;
        }
    }

    private void startTap(MotionEvent e) {
        secondTap = pendingTap != null
                && e.getEventTime() - firstUp <= ViewConfiguration.getDoubleTapTimeout()
                && Math.hypot(e.getX() - firstX, e.getY() - firstY) <= doubleTapSlop;
        if (pendingTap != null) {
            Runnable previous = pendingTap;
            cancelTap();
            // Two quick taps on distant objects are independent selections.
            if (!secondTap) previous.run();
        }
    }

    private void finishTap(MotionEvent e) {
        firstX = e.getX();
        firstY = e.getY();
        firstUp = e.getEventTime();
        if (secondTap) {
            if (scale > 1) zoom(1);
            else scaleAt(2, firstX, firstY);
            return;
        }
        // Keep image coordinates stable until the double-tap window closes.
        float x = (firstX-image.left)/image.width(), y = (firstY-image.top)/image.height();
        pendingTap = () -> {
            pendingTap = null;
            if (!isAttachedToWindow() || !isEnabled() || !isShown()) return;
            cursorX = x;
            cursorY = y;
            performClick();
        };
        postDelayed(pendingTap, ViewConfiguration.getDoubleTapTimeout());
    }

    @Override protected void onDetachedFromWindow() {
        cancelTap();
        super.onDetachedFromWindow();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        float x = event.getX(), y = event.getY();
        if (action == MotionEvent.ACTION_DOWN) {
            if (!isEnabled() || !visible.contains(x,y)) return false;
            startTap(event);
            lastX = downX = x;
            lastY = downY = y;
            cursor = multi = false;
            tap = true;
            // Keep the first pointer while the second finger is landing.
            intercept(true);
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            tap = false;
            multi = true;
            intercept(true);
        }
        pinch.onTouchEvent(event);
        if (action == MotionEvent.ACTION_POINTER_UP && event.getPointerCount() == 2) {
            int remaining = 1 - event.getActionIndex();
            lastX = event.getX(remaining);
            lastY = event.getY(remaining);
        }
        if (action == MotionEvent.ACTION_MOVE && event.getPointerCount() == 1) {
            if (Math.hypot(x-downX,y-downY) > slop) tap = false;
            if (!tap && !multi && scale <= 1) intercept(false);
            if (!tap && scale > 1) {
                float dx = x-lastX, dy = y-lastY;
                float oldY = offsetY;
                offsetX += dx;
                offsetY += dy;
                layoutImage();
                // Hand vertical swipes back to the page when the painting reaches an edge.
                if (!multi && oldY == offsetY && Math.abs(dy) > Math.abs(dx)) intercept(false);
            }
            lastX = x;
            lastY = y;
        }
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            intercept(false);
            if (action == MotionEvent.ACTION_UP && tap && visible.contains(x,y)
                    && Math.hypot(x-downX,y-downY) <= slop) {
                finishTap(event);
            }
            tap = false;
        }
        return true;
    }

    @Override public boolean performClick() {
        cancelTap();
        super.performClick();
        hit.at(cursorX,cursorY);
        return true;
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        int dx = code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : code == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
        int dy = code == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 0;
        if ((dx == 0 && dy == 0) || image.isEmpty()) return super.onKeyDown(code,event);
        float x = cursorX + dx*14*dp/image.width(), y = cursorY + dy*14*dp/image.height();
        if (x < 0 || x > 1 || y < 0 || y > 1) return super.onKeyDown(code,event);
        cursor = true;
        cursorX = x;
        cursorY = y;
        if (!visible.contains(screenX(x),screenY(y))) {
            offsetX += getWidth()/2f - screenX(x);
            offsetY += getHeight()/2f - screenY(y);
            layoutImage();
        }
        invalidate();
        return true;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(ImageView.class.getName());
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                AccessibilityNodeInfo.ACTION_CLICK, hintX >= 0 ? "Выбрать подсказанный участок" : "Выбрать точку"));
        if (scale < 4) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, "Увеличить картину"));
        if (scale > 1) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, "Показать картину целиком"));
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) { zoom(2); return true; }
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { zoom(1); return true; }
        if (action == AccessibilityNodeInfo.ACTION_CLICK && hintX >= 0) {
            cursorX = hintX;
            cursorY = hintY;
        }
        return super.performAccessibilityAction(action, args);
    }
}
