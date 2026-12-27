package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Random;

final class Digits {
    private static final int SIDE = 9, SIZE = SIDE * SIDE;
    // Each group contains only distractors resembling the corresponding numeral.
    private static final String[] SIMILAR = {
        "", "742", "375", "825", "179", "638", "985", "124", "963", "684"
    };
    private final MainActivity a;
    private final Random random = new Random();
    private final ArrayList<Integer> available = new ArrayList<>();
    private final int[] digits = new int[SIZE];
    private int target, position = -1;
    private boolean found, hinted;
    private Grid grid;
    private TextView status;
    private Button hint, more;

    Digits(MainActivity activity) {
        a = activity;
    }

    int target() { return target; }
    int position() { return position; }
    boolean found() { return found; }

    void open() {
        available.clear();
        position = -1;
        start(7);
    }

    void next() {
        if (!found) return;
        int other = 1 + random.nextInt(8);
        start(other >= target ? other + 1 : other);
    }

    private void start(int value) {
        target = value;
        found = hinted = false;
        if (available.isEmpty()) {
            for (int i = 0; i < SIZE; i++) available.add(i);
        }
        int index = random.nextInt(available.size());
        if (available.get(index) == position) index = (index + 1) % available.size();
        position = available.remove(index);
        String pool = SIMILAR[target];
        for (int i = 0; i < SIZE; i++) {
            digits[i] = i == position ? target : pool.charAt(random.nextInt(pool.length())) - '0';
        }

        a.page("Найди цифру", a::choose);
        TextView title = a.label("Ищем  " + target, 26);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        grid = new Grid();
        a.add(grid, -2);
        status = a.text("Коснись цифры " + target + ". Можно не торопиться.");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint = a.soft("Показать область", this::suggest);
        more = a.soft("Ещё одна сетка", this::next);
        more.setVisibility(View.GONE);
        a.button("Завершить упражнение", a::finishExercise);
        a.say("Найди цифру " + target + " и коснись её. Можно не торопиться.");
    }

    private static int block(int i) {
        return (i / SIDE / 3) * 3 + (i % SIDE / 3);
    }

    private void suggest() {
        if (found) return;
        String note;
        if (!hinted) {
            hinted = true;
            String[] rows = {"вверху", "посередине", "внизу"};
            String[] cols = {"слева", "по центру", "справа"};
            int area = block(position);
            note = "Посмотри на выделенный квадрат " + rows[area / 3] + ", " + cols[area % 3] + ".";
            hint.setText("Показать цифру");
            for (int i = 0; i < SIZE; i++) {
                if (block(i) == area) grid.paint(i, 0xffffe8b3, 0xffc7a355);
            }
        } else {
            grid.paint(position, 0xffffdc85, 0xff8a601e);
            note = "Цифра " + target + ". Ряд " + (position / SIDE + 1)
                + ", столбец " + (position % SIDE + 1) + ".";
        }
        status.setText(note);
        a.say(note);
    }

    void tap(int cell) {
        if (found || cell < 0 || cell >= SIZE) return;
        String note;
        if (cell == position) {
            found = true;
            for (int i = 0; i < SIZE; i++) {
                grid.getChildAt(i).setEnabled(false);
                grid.getChildAt(i).setAlpha(i == position ? 1f : .55f);
            }
            grid.paint(position, 0xffb3dba7, QuietActivity.MOSS);
            grid.getChildAt(position).setSelected(true);
            hint.setVisibility(View.GONE);
            more.setVisibility(View.VISIBLE);
            note = "Вот и " + target + "! Можно закончить или поискать ещё одну цифру.";
        } else {
            note = "Здесь " + digits[cell] + ". Ищем " + target + " в своём темпе.";
        }
        status.setText(note);
        a.say(note);
    }

    private final class Grid extends ViewGroup {
        private int size;

        Grid() {
            super(a);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            for (int i = 0; i < SIZE; i++) {
                int cell = i;
                TextView t = new TextView(a) {
                    @Override public CharSequence getAccessibilityClassName() {
                        return Button.class.getName();
                    }
                };
                t.setText(String.valueOf(digits[i]));
                t.setTextColor(QuietActivity.INK);
                t.setGravity(Gravity.CENTER);
                t.setIncludeFontPadding(false);
                t.setAutoSizeTextTypeUniformWithConfiguration(12, 26, 1, TypedValue.COMPLEX_UNIT_SP);
                t.setContentDescription("Ряд " + (i / SIDE + 1) + ", столбец "
                    + (i % SIDE + 1) + ". Цифра " + digits[i]);
                t.setFocusable(true);
                t.setOnClickListener(v -> tap(cell));
                addView(t, new LayoutParams(1, 1));
                paint(i, block(i) % 2 == 0 ? QuietActivity.PALE : 0xfff5e9d2, 0);
            }
        }

        void paint(int cell, int fill, int border) {
            getChildAt(cell).setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x44617447), a.shape(fill, 6, border), null));
        }

        @Override protected void onMeasure(int ws, int hs) {
            int width = MeasureSpec.getSize(ws);
            size = resolveSize(Math.min(width, a.dp(468)), hs);
            setMeasuredDimension(width, size);
            int side = Math.max(1, (size - a.dp(10)) / SIDE - a.dp(2));
            int spec = MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY);
            for (int i = 0; i < SIZE; i++) getChildAt(i).measure(spec, spec);
        }

        private int offset(int n) {
            return n * (size - a.dp(10)) / SIDE + n / 3 * a.dp(5) + a.dp(1);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < SIZE; i++) {
                View tile = getChildAt(i);
                int x = (getWidth() - size) / 2 + offset(i % SIDE);
                int y = offset(i / SIDE);
                tile.layout(x, y, x + tile.getMeasuredWidth(), y + tile.getMeasuredHeight());
            }
        }
    }
}
