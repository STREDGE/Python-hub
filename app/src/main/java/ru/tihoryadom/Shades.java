package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.Color;

/** Samples the original painting, never the zoomed view or its overlaid markers. */
final class Shades {
    static final int[] GOAL = {5, 4, 3, 2, 1};
    final int[] count = new int[GOAL.length];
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
        minDistance = Math.max(1, Math.round(Math.max(width, height) * 10f / 570f));
        Bitmap source = factor < 1 ? Bitmap.createScaledBitmap(bmp, width, height, true) : bmp;
        if (source.getConfig() == Bitmap.Config.HARDWARE) {
            source = source.copy(Bitmap.Config.ARGB_8888, false);
        }
        pixels = new int[width * height];
        source.getPixels(pixels, 0, width, 0, 0, width, height);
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

    private int group(int color) {
        Color.colorToHSV(color, hsv);
        float h = hsv[0], s = hsv[1];
        if (s < .14f && hsv[2] > .79f) return 4;
        if ((h >= 340 || h < 20) && s > .10f) return 0;
        if (h >= 183 && h < 258 && s > .10f) return 1;
        if (h >= 70 && h < 181 && s > .09f) return 2;
        if (h >= 34 && h < 70 && s > .25f) return 3;
        return -1;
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
            if (pickedGroup[i] == index && distance(color, pickedColor[i]) < 25) return true;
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
