package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** One instance per practice. Only the currently visible step owns a running clock. */
final class GroundClock {
    private final MainActivity a;
    private long carriedMs;

    GroundClock(MainActivity a) {
        this.a = a;
    }

    void attach() {
        a.add(new Strip(), -2);
    }

    private final class Strip extends LinearLayout implements Runnable {
        private final TextView label;
        private final View flower;
        private long started = -1;
        private long shown = -1;
        private float phase;

        Strip() {
            super(a);
            setGravity(Gravity.CENTER);
            setPadding(a.dp(6), a.dp(4), a.dp(6), a.dp(4));
            setBackground(a.shape(0xf5e8edd9, 22, 0x33577848));
            setContentDescription("Практика идёт");
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            flower = new View(a) {
                @Override protected void onDraw(Canvas canvas) {
                    daisy(canvas, getWidth()*.5f, getHeight()*.5f, Math.min(getWidth(), getHeight())*.48f, phase);
                }
            };
            flower.setTag("ground-flower");
            flower.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(flower, a.dp(44), a.dp(44));
            label = new TextView(a);
            label.setTag("ground-clock");
            label.setTextSize(17);
            label.setTextColor(0xff34482c);
            label.setGravity(Gravity.CENTER);
            label.setFontFeatureSettings("tnum");
            label.setPadding(a.dp(9), 0, a.dp(4), 0);
            label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            label.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_NONE);
            addView(label, -2, -2);
            display(carriedMs);
        }

        private void display(long millis) {
            long seconds = millis / 1000;
            if (shown != seconds) {
                shown = seconds;
                label.setText(String.format(Locale.ROOT, "Практика идёт  ·  %02d:%02d",
                        seconds / 60, seconds % 60));
            }
        }

        private boolean visible() {
            return isAttachedToWindow() && isShown() && hasWindowFocus() && getWindowVisibility() == VISIBLE;
        }

        private void resumeClock() {
            if (started >= 0 || !visible()) return;
            started = SystemClock.elapsedRealtime();
            run();
        }

        private void stopClock() {
            removeCallbacks(this);
            if (started < 0) return;
            carriedMs += SystemClock.elapsedRealtime() - started;
            started = -1;
        }

        @Override public void run() {
            if (started < 0) return;
            if (!visible()) { stopClock(); return; }
            long elapsed = carriedMs + (SystemClock.elapsedRealtime() - started);
            display(elapsed);
            boolean moving = ValueAnimator.areAnimatorsEnabled() && a.companions.moving();
            float next = moving ? (elapsed % 12000) / 1000f : 0f;
            if (phase != next) {
                phase = next;
                flower.invalidate();
            }
            long untilSecond = 1000 - elapsed % 1000;
            postDelayed(this, moving ? Math.min(40L, untilSecond) : untilSecond);
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            resumeClock();
        }

        @Override protected void onDetachedFromWindow() {
            stopClock();
            super.onDetachedFromWindow();
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (focused) resumeClock(); else stopClock();
        }

        @Override public void onVisibilityAggregated(boolean visible) {
            super.onVisibilityAggregated(visible);
            if (visible) resumeClock(); else stopClock();
        }
    }

    private static final Paint INK = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path PETAL = new Path();
    static {
        INK.setStrokeCap(Paint.Cap.ROUND);
        PETAL.moveTo(-9,-17);
        PETAL.cubicTo(-22,-55,19,-58,9,-18);
        PETAL.close();
    }

    /** Radius encloses the petals. The face stays upright in the original coordinate frame. */
    static synchronized void daisy(Canvas c, float x, float y, float radius, float seconds) {
        int saved = c.save();
        c.translate(x,y);
        c.scale(radius/50f,radius/50f);
        c.save();
        c.rotate((seconds % 12f)*30f);
        for (int i=0; i<10; i++) {
            fill(0xfffffef8);
            c.drawPath(PETAL,INK);
            stroke(0xffa99968,1.9f);
            c.drawPath(PETAL,INK);
            stroke(0xffe6d9ac,1.6f);
            c.drawLine(0,-29,-1,-38,INK);
            c.rotate(36);
        }
        c.restore();
        fill(0xffefac3a);
        c.drawCircle(0,0,27,INK);
        fill(0xffffd663);
        c.drawOval(-26,-26,26,23,INK);
        stroke(0xff93662d,2);
        c.drawCircle(0,0,27,INK);
        for (int side=-1; side<=1; side+=2) {
            float eye = side*10;
            fill(0xfff7935e);
            c.drawOval(side*16-4,3,side*16+4,9,INK);
            stroke(0xff58391f,3.2f);
            c.drawArc(eye-5,-8,eye+5,0,15,150,false,INK);
        }
        stroke(0xff58391f,3);
        c.drawArc(-7,1,7,13,18,144,false,INK);
        c.restoreToCount(saved);
    }

    private static void fill(int color) {
        INK.setStyle(Paint.Style.FILL);
        INK.setColor(color);
    }

    private static void stroke(int color, float width) {
        INK.setStyle(Paint.Style.STROKE);
        INK.setStrokeWidth(width);
        INK.setColor(color);
    }
}
