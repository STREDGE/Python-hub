package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import java.util.Locale;

/** Portrait wallpaper, rendered at the same resolution regardless of display density. */
final class WallpaperArt {
    private static final int WIDTH = 1080, HEIGHT = 2340;
    private static final int MEASURE = 844, MAX_HEIGHT = 508;
    private static final float CENTER_Y = 874f;
    private static final Locale RU = new Locale("ru");
    private static final String SHORT_WORDS =
            " а без в во для до за и из к ко на над не но о об от по под с со у я ";

    private WallpaperArt() {}

    static Bitmap render(MainActivity a, String phrase, int background) {
        int resource = switch (background) {
            case 0 -> R.drawable.morning;
            case 1 -> R.drawable.botanical;
            default -> throw new IllegalArgumentException("Выбери один из двух фонов.");
        };
        // Validate before allocating either full-size bitmap.
        StaticLayout text = fit(phrase);
        Bitmap photo = decode(a, resource);
        Bitmap result;
        try {
            result = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
            result.setDensity(Bitmap.DENSITY_NONE);
            Canvas canvas = new Canvas(result);
            canvas.drawColor(0xfffaf3e5);
            float scale = Math.max((float)WIDTH / photo.getWidth(), (float)HEIGHT / photo.getHeight());
            float x = (WIDTH - photo.getWidth()*scale)/2;
            float y = (HEIGHT - photo.getHeight()*scale)/2;
            canvas.drawBitmap(photo, null, new RectF(x,y,WIDTH-x,HEIGHT-y),
                    new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
        } finally {
            photo.recycle();
        }

        Canvas c = new Canvas(result);
        c.translate(WIDTH/2f, CENTER_Y);
        veil(c, text.getHeight(), background == 0);
        c.save();
        c.translate(-text.getWidth()/2f, -text.getHeight()/2f);
        text.draw(c);
        c.restore();
        c.translate(0, text.getHeight()/2f + 48f);
        flourish(c);
        return result;
    }

    private static Bitmap decode(MainActivity a, int resource) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inScaled = false;
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(a.getResources(), resource, opts);
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = 1;
        while (opts.outWidth / opts.inSampleSize >= WIDTH*2 &&
                opts.outHeight / opts.inSampleSize >= HEIGHT*2) {
            opts.inSampleSize *= 2;
        }
        Bitmap b = BitmapFactory.decodeResource(a.getResources(), resource, opts);
        if (b == null) throw new IllegalStateException("Не удалось открыть выбранный фон.");
        return b;
    }

    private static StaticLayout fit(String phrase) {
        String text = phrase == null ? "" : phrase.replace("\r\n","\n").replace('\r','\n')
                .replaceAll("[\\p{Zs}\\t]+"," ").replaceAll(" *\\n *","\n").trim();
        if (text.isEmpty()) throw new IllegalArgumentException("Выбери или напиши фразу.");
        if (text.codePointCount(0, text.length()) > 280)
            throw new IllegalArgumentException("Попробуй фразу до 280 знаков.");

        TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        ink.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        ink.setTextLocale(RU);
        ink.setColor(0xff363b21);
        ink.setShadowLayer(7f,0f,1f,0x9ffff9e6);
        String[] paragraphs = text.split("\n",-1);
        for (int size=86; size>=44; size-=2) {
            ink.setTextSize(size);
            String block = balance(paragraphs, ink);
            if (block == null) continue;
            StaticLayout layout = StaticLayout.Builder.obtain(block,0,block.length(),ink,MEASURE+20)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
                    .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                    .setIncludePad(true)
                    .setLineSpacing(0f,1.05f)
                    .build();
            if (layout.getHeight() > MAX_HEIGHT) continue;
            boolean fits = true;
            for (int i=0; i<layout.getLineCount(); i++) {
                int start = layout.getLineStart(i);
                if (layout.getLineWidth(i) > layout.getWidth() ||
                        (start > 0 && block.charAt(start-1) != '\n')) {
                    fits = false;
                    break;
                }
            }
            if (fits) return layout;
        }
        throw new IllegalArgumentException("Фраза не помещается на обоях. Попробуй немного сократить её.");
    }

    // Find complete lines of similar width, preferring punctuation to a dangling preposition.
    private static String balance(String[] paragraphs, TextPaint ink) {
        StringBuilder out = new StringBuilder();
        float space = ink.measureText(" ");
        for (int section=0; section<paragraphs.length; section++) {
            if (section>0) out.append('\n');
            String[] words = paragraphs[section].split(" ");
            int n = words.length;
            float[] widths = new float[n];
            for (int i=0; i<n; i++) {
                widths[i] = ink.measureText(words[i]);
                if (widths[i] > MEASURE) return null;
            }
            double[] cost = new double[n+1];
            int[] next = new int[n];
            for (int i=n-1; i>=0; i--) {
                cost[i] = Double.POSITIVE_INFINITY;
                float width = 0;
                for (int j=i; j<n; j++) {
                    width += widths[j] + (i==j ? 0 : space);
                    if (width > MEASURE) break;
                    double slack = 1 - width / MEASURE;
                    double score = cost[j+1] + 1 + slack*slack;
                    if (j+1<n) {
                        String end = words[j].toLowerCase(RU);
                        if (SHORT_WORDS.contains(" "+end+" ")) score += .52;
                        if (end.endsWith(".") || end.endsWith("!") || end.endsWith("?")) score -= .25;
                        else if (end.endsWith(",")) score -= .12;
                        if ("—".equals(words[j+1]) || "–".equals(words[j+1])) score += .38;
                    }
                    if (score < cost[i]) {
                        cost[i] = score;
                        next[i] = j+1;
                    }
                }
            }
            for (int i=0; i<n; i=next[i]) {
                if (i>0) out.append('\n');
                for (int k=i; k<next[i]; k++) {
                    if (k>i) out.append(' ');
                    out.append(words[k]);
                }
            }
        }
        return out.toString();
    }

    private static void veil(Canvas c, int height, boolean morning) {
        Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] tones = morning
                ? new int[]{0x82fffae9,0x6cfff9e7,0x25fff8e2,0x00fff8e2}
                : new int[]{0x55fffaee,0x40fffaed,0x18fffaed,0x00fffaed};
        light.setShader(new RadialGradient(0,0,720,tones,
                new float[]{0f,.52f,.82f,1f},Shader.TileMode.CLAMP));
        c.save();
        c.scale(1,(height*.65f + 156)/720f);
        c.drawCircle(0,0,720,light);
        c.restore();
    }

    private static void flourish(Canvas c) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        Path path = new Path();
        for (int side : new int[]{-1,1}) {
            c.save();
            c.scale(side,1);
            path.rewind();
            path.moveTo(24,2);
            path.cubicTo(59,12,95,-13,143,-3);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xd76b713e);
            p.setStrokeWidth(2.4f);
            c.drawPath(path,p);
            p.setStyle(Paint.Style.FILL);
            leaf(c,p,40,4,-35,27,0xe4727941);
            leaf(c,p,65,2,23,25,0xdd85874b);
            leaf(c,p,84,-2,-37,25,0xe4666b37);
            leaf(c,p,108,-5,26,22,0xdd96914e);
            p.setColor(0xffae884d);
            c.drawCircle(155,-1,3.8f,p);
            c.restore();
        }
        path.rewind();
        path.moveTo(0,14);
        path.cubicTo(-32,-7,-9,-22,0,-8);
        path.cubicTo(9,-22,32,-7,0,14);
        path.close();
        p.setColor(0xffa66c43);
        c.drawPath(path,p);
    }

    private static void leaf(Canvas c, Paint p, float x, float y, float tilt, float length, int color) {
        c.save();
        c.translate(x,y);
        c.rotate(tilt);
        Path leaf = new Path();
        leaf.moveTo(0,0);
        leaf.cubicTo(length*.26f,-7,length*.64f,-7,length,0);
        leaf.cubicTo(length*.52f,5,length*.25f,7,0,0);
        p.setColor(color);
        c.drawPath(leaf,p);
        c.restore();
    }
}
