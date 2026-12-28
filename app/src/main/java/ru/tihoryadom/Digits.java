package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

final class Digits {
    private static final String[] NUMBER = {"","единица","двойка","тройка","четвёрка","пятёрка","шестёрка","семёрка","восьмёрка","девятка"};
    private static final int GOAL = 5;
    private static final int SIDE = 9, SIZE = SIDE * SIDE;
    // Each group contains only distractors resembling the corresponding numeral.
    private static final String[] SIMILAR = {
        "", "742", "375", "825", "179", "638", "985", "124", "963", "684"
    };
    private final MainActivity a;
    private final Random random = new Random();
    private final ArrayList<Integer> available = new ArrayList<>();
    private final int[] digits = new int[SIZE];
    private int completed, target, position = -1;
    private boolean found, hinted;
    private Grid grid;
    private TextView status, progress;
    private Button hint, more;

    Digits(MainActivity activity) {
        a = activity;
    }

    int target() { return target; }
    int position() { return position; }
    boolean found() { return found; }

    void open() {
        completed = 0;
        available.clear();
        target = 0;
        position = -1;
        String last = a.read("digitsLast");
        if (last != null && last.matches("[1-9]:([0-9]|[1-7][0-9]|80)")) {
            target = last.charAt(0) - '0';
            position = Integer.parseInt(last.substring(2));
        }
        start();
    }

    void next() {
        if (!found || completed >= GOAL) return;
        start();
    }

    private int drawTarget() {
        // Keep the remaining order across both navigation and app restarts.
        String remaining = a.read("digitsBag");
        ArrayList<Integer> bag = new ArrayList<>(9);
        if (target != 0 && remaining != null && remaining.length() < 9) {
            for (int i = 0; i < remaining.length(); i++) {
                int digit = remaining.charAt(i) - '0';
                if (digit < 1 || digit > 9 || digit == target || bag.contains(digit)) {
                    bag.clear();
                    break;
                }
                bag.add(digit);
            }
        }
        if (bag.isEmpty()) {
            for (int i = 1; i <= 9; i++) bag.add(i);
            Collections.shuffle(bag, random);
            if (bag.get(0) == target) Collections.swap(bag, 0, 1 + random.nextInt(8));
        }
        StringBuilder rest = new StringBuilder(8);
        for (int i = 1; i < bag.size(); i++) rest.append(bag.get(i));
        a.save("digitsBag", rest.toString());
        return bag.get(0);
    }

    private void start() {
        target = drawTarget();
        found = hinted = false;
        if (available.isEmpty()) {
            for (int i = 0; i < SIZE; i++) available.add(i);
        }
        int previous = available.indexOf(position);
        int index = random.nextInt(available.size() - (previous < 0 ? 0 : 1));
        if (previous >= 0 && index >= previous) index++;
        position = available.remove(index);
        a.save("digitsLast", target + ":" + position);

        // Only the target occurs once, so changing it always changes the layout.
        String pool = SIMILAR[target];
        ArrayList<Integer> others = new ArrayList<>(SIZE - 1);
        for (int i = 0; i < SIZE - 1; i++) {
            int k = i < 2 * pool.length() ? i % pool.length() : random.nextInt(pool.length());
            others.add(pool.charAt(k) - '0');
        }
        Collections.shuffle(others, random);
        for (int i = 0, j = 0; i < SIZE; i++) {
            digits[i] = i == position ? target : others.get(j++);
        }

        a.practicePage("Найди цифру", a::choose,"look");
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        a.add(row, -2);
        TextView title = new TextView(a);
        title.setText("Ищем  " + target);
        title.setTextColor(QuietActivity.INK);
        title.setTextSize(25);
        row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        progress = new TextView(a);
        progress.setTextSize(16);
        progress.setTextColor(0xff3c4b26);
        progress.setPadding(a.dp(14),a.dp(6),a.dp(14),a.dp(6));
        progress.setBackground(a.shape(QuietActivity.PALE,18,0xffffffff));
        progress.setText("Найдено " + completed + " из " + GOAL);
        row.addView(progress,-2,-2);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        grid = new Grid();
        grid.setTag("digit-grid");
        a.add(grid, -2);
        status = Guide.note(a,null,"Коснись цифры " + target + ". Можно не торопиться.");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint = a.soft("Показать область", this::suggest);
        more = a.soft("Ещё одна сетка", this::next);
        more.setVisibility(View.GONE);
        Guide.rail(a,hint,more,a.soft("Повтор",()->a.say(status.getText().toString())),a.button("Завершить упражнение", a::finishExercise));
        a.say("Задание " + (completed+1) + " из пяти. Найди цифру " + target + " и коснись её. Можно не торопиться.");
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
            completed++;
            if (completed == GOAL) {
                a.showFeedback("Все пять цифр найдены! " + a.praise.found(),
                        "Помогло ли упражнение? Стало хоть немного легче?");
                return;
            }
            progress.setText("Найдено " + completed + " из " + GOAL);
            for (int i = 0; i < SIZE; i++) {
                grid.getChildAt(i).setEnabled(false);
                grid.getChildAt(i).setAlpha(i == position ? 1f : .55f);
            }
            grid.paint(position, 0xffb3dba7, QuietActivity.MOSS);
            grid.getChildAt(position).setSelected(true);
            hint.setVisibility(View.GONE);
            more.setVisibility(View.VISIBLE);
            note = "Вот она, " + NUMBER[target] + "! " + a.praise.found();
            status.setTag("success");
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
                t.setOnClickListener(v -> { if (Grid.this == grid) tap(cell); });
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
