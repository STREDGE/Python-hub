package ru.tihoryadom;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import java.util.Random;

/** A dry olive brush mark. Its ragged edges stay within the surrounding 22 dp inset. */
final class OliveStroke extends Drawable {
    private final Paint image = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Bitmap texture;

    @Override protected void onBoundsChange(Rect bounds) {
        texture = null;
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty() || image.getAlpha() == 0) return;
        if (texture == null) {
            float density = Resources.getSystem().getDisplayMetrics().density;
            float w = bounds.width() / density, h = bounds.height() / density;
            // Keep the brush grain stable across redraws and cap the raster on large displays.
            float scale = Math.min(density, Math.min(1320f / w, 960f / h));
            texture = Bitmap.createBitmap(Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(h * scale)), Bitmap.Config.ARGB_8888);
            Canvas layer = new Canvas(texture);
            layer.scale(texture.getWidth() / w, texture.getHeight() / h);
            new Brush(layer, w, h).paint();
        }
        canvas.drawBitmap(texture, null, bounds, image);
    }

    @Override public void setAlpha(int alpha) {
        image.setAlpha(alpha);
        invalidateSelf();
    }

    @Override public int getAlpha() { return image.getAlpha(); }

    @Override public void setColorFilter(ColorFilter filter) {
        image.setColorFilter(filter);
        invalidateSelf();
    }

    @Override public ColorFilter getColorFilter() { return image.getColorFilter(); }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    private static final class Brush {
        private final Canvas c;
        private final float w, h, edge;
        private final Random grain = new Random(7341);
        private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mark = new Path();
        private final Path strand = new Path();

        Brush(Canvas canvas, float width, float height) {
            c = canvas;
            w = width;
            h = height;
            edge = Math.min(16f, Math.min(w * .13f, h * .17f));
            ink.setStrokeCap(Paint.Cap.ROUND);
            ink.setStrokeJoin(Paint.Join.ROUND);
        }

        private float rand() { return grain.nextFloat(); }
        private float wave(double t) { return (float) Math.sin(t); }

        // A slightly ascending sweep with different pressure along the two long edges.
        private float top(float u) {
            return edge * (.87f - .54f*u + .084f*wave(7*u+1.3) + .033f*wave(26*u));
        }

        private float bottom(float u) {
            return h - edge * (.32f + .50f*u + .095f*wave(8*u+.3) + .04f*wave(32*u));
        }

        private float side(float v, boolean right) {
            float inset = right
                    ? .36f + .32f*v + .13f*wave(13*v+1) + .085f*wave(32*v)
                    : .64f - .23f*v + .19f*wave(9*v+.5) + .075f*wave(38*v);
            return right ? w-edge*inset : edge*inset;
        }

        private float track(float x, float v) {
            float u = x/w;
            return top(u)*(1-v) + bottom(u)*v;
        }

        private void contour() {
            int across = Math.max(24, Math.round(w / 1.65f));
            int down = Math.max(12, Math.round(h / 1.05f));
            for (int k = 0; k < 2; k++) {
                float a = side(k,k==1), b = side(k,k==0);
                for (int j = 0; j <= across; j++) {
                    float x = a+(b-a)*j/across;
                    float y = track(x,k) + (rand()-.5f)*edge*.12f;
                    if (k==0 && j==0) mark.moveTo(x,y);
                    else mark.lineTo(x,y);
                }
                for (int j = 1; j <= down; j++) {
                    float v = k==0 ? (float)j/down : 1f-(float)j/down;
                    float x = side(v,k==0) + (rand()-.5f)*edge*.22f;
                    mark.lineTo(x,track(x,v));
                }
            }
            mark.close();
            ink.setStyle(Paint.Style.FILL);
            ink.setShader(new LinearGradient(0,0,w,h*.4f,
                    new int[]{0xff5d6432,0xff525a2c,0xff51572a,0xff59612d,0xff4b552b},
                    null, Shader.TileMode.CLAMP));
            c.drawPath(mark,ink);
            ink.setShader(null);
            ink.setStyle(Paint.Style.STROKE);
        }

        // Fibres follow the sweep. Small changes of direction keep parallel threads separate.
        private void fibre(float a,float b,float v,float offset,float width,int color) {
            int segments = Math.max(3, Math.round(Math.abs(b-a)/9));
            float drift = (rand()-.5f)*1.3f;
            float angle = rand()*6;
            strand.rewind();
            for (int j=0; j<=segments; j++) {
                float f=(float)j/segments;
                float x=a+(b-a)*f;
                float y=track(x,v)+offset+drift*f+.23f*wave(angle+f*7)+.15f*rand();
                if (j==0) strand.moveTo(x,y);
                else strand.lineTo(x,y);
            }
            ink.setStrokeWidth(width);
            ink.setColor(color);
            c.drawPath(strand,ink);
        }

        void paint() {
            contour();
            c.save();
            c.clipPath(mark);
            for (int j=0; j<38; j++) {
                float x=rand()*w*.65f;
                fibre(x, x+w*(.19f+.62f*rand()), rand(), 0, 1+rand()*5,
                        j%2==0 ? 0x0d15240e : 0x09ecda86);
            }
            for (int j=0; j<h*3; j++) {
                float x=rand()*w;
                fibre(x, x+3+rand()*w*.43f, rand(), 0, .28f+.47f*rand(),
                        j%3==0 ? 0x21cec076 : 0x2014210e);
            }
            // Small flecks where the tooth of the paper shows through the pigment.
            ink.setStyle(Paint.Style.FILL);
            for (int j=0; j<w*h*.034f; j++) {
                float x=rand()*w, y=rand()*h;
                ink.setColor(j%3==0 ? 0x2797954c : 0x24202f12);
                c.drawOval(x,y,x+.35f+rand()*1.25f,y+.22f+rand()*.41f,ink);
            }
            c.restore();
            ink.setStyle(Paint.Style.STROKE);
            for (int k=0; k<2; k++) {
                float outward = k==0 ? -1 : 1;
                // Uneven wisps along both edges, interrupted by bare strips of paper.
                for (int j=0; j<112; j++) {
                    float x=side(k,false)+rand()*.91f*w;
                    float end=Math.min(side(k,true),x+4+rand()*.22f*w);
                    if (end<=x) continue;
                    float offset=outward*(rand()-.15f)*edge*.30f;
                    fibre(x,end,k,offset,.28f+rand()*.95f,
                            j%3==0 ? 0xb44e5828 : 0x8e687036);
                }
                // Groups of individual bristles at the beginning and end of the stroke.
                for (int j=0; j<h*1.35f; j++) {
                    float v=rand(), base=side(v,k==1);
                    float length=rand()*edge*.58f;
                    float tip=Math.max(.65f,Math.min(w-.65f,base+outward*length));
                    fibre(base-outward*rand()*edge*.65f,tip,v,0,.32f+rand()*1.5f,
                            j%4==0 ? 0xbf687136 : 0xb94c5526);
                }
            }
        }
    }
}
