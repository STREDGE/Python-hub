package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.Color;

/** Samples the original painting, never the zoomed view or its overlaid markers. */
final class Shades {
    static final int[] GOAL = {5, 4, 3, 2, 1};
    final int[] count = new int[GOAL.length];
    private static final String[] NAMES = {"Красный","Оранжевый","Жёлтый","Зелёный","Бирюзовый","Синий","Фиолетовый","Белый"};
    private static final String[] GENITIVE = {"красного","оранжевого","жёлтого","зелёного","бирюзового","синего","фиолетового","белого"};
    private static final int[] TINT = {0xffae3a31,0xffdb712d,0xfff0cc56,0xff43754b,0xff4bbfbb,0xff3f639d,0xff78549a,0xfffdfcf3};
    private final int[] rank = new int[NAMES.length];
    private final int[] families = new int[GOAL.length];
    private final int[] area = new int[NAMES.length];
    String name(int group) { return NAMES[families[group]]; }
    int tint(int group) { return TINT[families[group]]; }
    int coverage(int group) { return area[families[group]]; }
    String task() {
        return "Пять оттенков "+GENITIVE[families[0]]+", четыре "+GENITIVE[families[1]]
            +", три "+GENITIVE[families[2]]+", два "+GENITIVE[families[3]]
            +" и один "+GENITIVE[families[4]]+".";
    }
    int lastColor;

    private final int width, height, minDistance;
    private final int[] pixels;
    private final float[] hsv = new float[3];
    private final int[] pickedX = new int[15], pickedY = new int[15];
    private final int[] pickedColor = new int[15], pickedGroup = new int[15];
    private int used;
    private Grid coarse, fine;

    Shades(Bitmap bmp) {
        // Keep a small software copy for repeated taps and offline hint selection.
        int longest = Math.max(bmp.getWidth(), bmp.getHeight());
        float factor = Math.min(1f, 960f / longest);
        width = Math.max(1, Math.round(bmp.getWidth() * factor));
        height = Math.max(1, Math.round(bmp.getHeight() * factor));
        minDistance = Math.max(1, Math.round(Math.max(width, height) * 18f / 570f));
        Bitmap source = factor < 1 ? Bitmap.createScaledBitmap(bmp, width, height, true) : bmp;
        if (source.getConfig() == Bitmap.Config.HARDWARE) {
            source = source.copy(Bitmap.Config.ARGB_8888, false);
        }
        pixels = new int[width * height];
        source.getPixels(pixels, 0, width, 0, 0, width, height);
        // Rank the painting's own colours using the same brush-sized sample as a tap.
        // Count equally spaced areas rather than repeated shades within a single patch.
        for(int row=0; row<80; row++)for(int col=0; col<100; col++){
            int family=family(sample((2*col+1)*width/200, (2*row+1)*height/160));
            if(family>=0)area[family]++;
        }
        java.util.Arrays.fill(rank,-1);
        for(int g=0; g<GOAL.length; g++){
            int most=-1;
            for(int i=0; i<area.length; i++){
                if(rank[i]<0 && (most<0 || area[i]>area[most]))most=i;
            }
            rank[most]=g;
            families[g]=most;
        }
    }

    int remaining() { return pickedColor.length - used; }

    private int sample(int x, int y) {
        int left = Math.max(0, x - 3), right = Math.min(width - 1, x + 3);
        int top = Math.max(0, y - 3), bottom = Math.min(height - 1, y + 3);
        int r = 0, g = 0, b = 0;
        for (int row = top; row <= bottom; row++) {
            for (int i = row * width + left; i <= row * width + right; i++) {
                int c = pixels[i];
                r += Color.red(c);
                g += Color.green(c);
                b += Color.blue(c);
            }
        }
        int n = (right - left + 1) * (bottom - top + 1);
        return Color.rgb((r+n/2)/n, (g+n/2)/n, (b+n/2)/n);
    }

    private int family(int color) {
        Color.colorToHSV(color, hsv);
        float h=hsv[0], s=hsv[1], v=hsv[2];
        if(s<.16f) return v>.77f ? 7 : -1;
        if(v<.23f)return -1;
        if(h<17 || h>=326)return 0;
        if(h<39)return 1;
        if(h<68)return 2;
        if(h<170)return 3;
        if(h<196)return 4;
        if(h<253)return 5;
        return 6;
    }

    private int group(int color) {
        int f=family(color);
        return f<0 ? -1 : rank[f];
    }

    private static int square(int n) { return n * n; }

    private static int distance(int a, int b) {
        return square(Color.red(a) - Color.red(b))
             + square(Color.green(a) - Color.green(b))
             + square(Color.blue(a) - Color.blue(b));
    }

    private boolean duplicate(int x, int y, int color, int index) {
        for (int i = 0; i < used; i++) {
            if (square(x - pickedX[i]) + square(y - pickedY[i]) < square(minDistance)) return true;
            if (pickedGroup[i] == index && distance(color, pickedColor[i]) < 90) return true;
        }
        return false;
    }

    int pick(float x, float y) {
        if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1)) return -1;
        int px = Math.round(x * (width - 1)), py = Math.round(y * (height - 1));
        int color = sample(px, py);
        int index = group(color);
        if (index < 0) return -1;
        if (duplicate(px, py, color, index)) return -2;
        if (count[index] >= GOAL[index]) return -3;
        pickedX[used] = px;
        pickedY[used] = py;
        pickedGroup[used] = index;
        pickedColor[used++] = color;
        lastColor = color;
        count[index]++;
        return index;
    }

    float[] hint(int index) {
        if (index < 0 || index >= GOAL.length || count[index] >= GOAL[index]) return null;
        if (coarse == null) coarse = new Grid(67);
        float[] point = coarse.best(index);
        if (point != null) return point;
        // Look between the coarse samples if only a small patch remains.
        if (fine == null) fine = new Grid(201);
        return fine.best(index);
    }

    private final class Grid {
        final int side;
        final int[] colors;
        final byte[] groups;

        Grid(int side) {
            this.side = side;
            colors = new int[side * side];
            groups = new byte[colors.length];
            for (int i = 0; i < colors.length; i++) {
                int x = coordinate(i % side, width), y = coordinate(i / side, height);
                colors[i] = sample(x, y);
                groups[i] = (byte) group(colors[i]);
            }
        }

        private int coordinate(int p, int size) {
            return Math.round((p + .5f) * (size - 1) / side);
        }

        float[] best(int index) {
            int best = -1, high = -1;
            for (int i = 0; i < colors.length; i++) {
                if (groups[i] != index) continue;
                int col = i % side, row = i / side;
                int x = coordinate(col, width), y = coordinate(row, height);
                if (duplicate(x, y, colors[i], index)) continue;
                // Prefer the interior of broad, similar regions to isolated edge pixels.
                int score = 0;
                for (int r = Math.max(0, row-1); r <= Math.min(side-1, row+1); r++) {
                    for (int c = Math.max(0, col-1); c <= Math.min(side-1, col+1); c++) {
                        int j = r * side + c;
                        if (groups[j] == index) score += 12 - Math.min(8, distance(colors[i], colors[j]) / 256);
                    }
                }
                int clearance = 9 * square(minDistance);
                for (int j = 0; j < used; j++) {
                    clearance = Math.min(clearance, square(x-pickedX[j]) + square(y-pickedY[j]));
                }
                score += clearance / square(minDistance);
                if (score > high) { high = score; best = i; }
            }
            if (best < 0) return null;
            int x = coordinate(best % side, width), y = coordinate(best / side, height);
            return new float[]{x / (float) Math.max(1, width - 1), y / (float) Math.max(1, height - 1)};
        }
    }
}
