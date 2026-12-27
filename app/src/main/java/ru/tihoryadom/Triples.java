package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import java.util.Arrays;
import java.util.Random;

/** A short match-three practice. All state resolves before the optional visual transition. */
final class Triples {
    private static final int N = 6, SIZE = N*N, GOAL = 6;
    private static final String[] NAMES = {"Корона", "Цветок", "Капля", "Пузырёк", "Листик"};
    private static final String INTRO = "Коснись двух соседних фишек по горизонтали или вертикали, чтобы поменять их местами. Собери шесть групп. В каждой — не меньше трёх одинаковых фишек в ряд.";
    private final MainActivity a;
    private final Random random = new Random();
    private final int[] cells = new int[SIZE];
    private final int[] before = new int[SIZE];
    private final int[] source = new int[SIZE];
    private final boolean[] removed = new boolean[SIZE];
    private int selected = -1, collected;
    private int[] suggested;
    private Board board;
    private TextView message;
    private Button hint;
    private ValueAnimator motion;
    private float phase = 1;

    Triples(MainActivity activity) {
        a = activity;
    }

    void open() {
        a.page("Три в ряд", a::choose);
        collected = 0;
        selected = -1;
        suggested = null;
        fill();
        a.text(INTRO);
        board = new Board();
        a.add(board, -2);
        message = a.card("");
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint = a.soft("Показать ход", this::suggest);
        a.button("Завершить упражнение", a::finishExercise);
        a.onLeave(this::stop);
        display("Можно начать с любой фишки.");
        a.say(INTRO);
    }

    int groups() {
        return collected;
    }

    // Start with varied placements. A B A above another A guarantees a move on a dead board.
    private void fill() {
        place(false);
        if (firstMove() == null) place(true);
    }

    private void place(boolean guarantee) {
        int first = random.nextInt(NAMES.length);
        for (int i = 0; i < SIZE; i++) {
            int value = random.nextInt(NAMES.length);
            if (guarantee && (i == 0 || i == 2 || i == N + 1)) value = first;
            if (guarantee && i == 1 && value == first) value = (first + 1) % NAMES.length;
            while ((i%N >= 2 && cells[i-1] == value && cells[i-2] == value) ||
                    (i >= 2*N && cells[i-N] == value && cells[i-2*N] == value)) {
                value = (value + 1) % NAMES.length;
            }
            cells[i] = value;
        }
        // Rotate or reflect the starting pattern to vary its position.
        int turns = random.nextInt(4);
        for (int t = 0; t < turns; t++) {
            int[] copy = cells.clone();
            for (int i = 0; i < SIZE; i++) cells[i] = copy[(N-1-i%N)*N + i/N];
        }
    }

    private void swap(int x, int y) {
        int temp = cells[x];
        cells[x] = cells[y];
        cells[y] = temp;
    }

    private boolean runAt(int i) {
        for (int step : new int[]{1, N}) {
            int position = step == 1 ? i%N : i/N;
            int count = 1;
            for (int j = 1; j <= position && cells[i-j*step] == cells[i]; j++) count++;
            for (int j = 1; j < N-position && cells[i+j*step] == cells[i]; j++) count++;
            if (count >= 3) return true;
        }
        return false;
    }

    private boolean legal(int from, int to) {
        if (cells[from] == cells[to]) return false;
        swap(from, to);
        boolean valid = runAt(from) || runAt(to);
        swap(from, to);
        return valid;
    }

    int[] firstMove() {
        if (collected >= GOAL) return null;
        for (int i = 0; i < SIZE; i++) {
            if (i%N < N-1 && legal(i, i+1)) return new int[]{i, i+1};
            if (i < SIZE-N && legal(i, i+N)) return new int[]{i, i+N};
        }
        return null;
    }

    // Count each maximal line once. Crossing lines share one removed tile.
    private int mark(boolean[] gone) {
        int count = 0;
        Arrays.fill(gone, false);
        for (int step : new int[]{1, N}) {
            for (int line = 0; line < N; line++) {
                int start = step == 1 ? line*N : line;
                for (int i = 0; i < N;) {
                    int j = i + 1;
                    while (j < N && cells[start+j*step] == cells[start+i*step]) j++;
                    if (j-i >= 3) {
                        count++;
                        for (int k = i; k < j; k++) gone[start+k*step] = true;
                    }
                    i = j;
                }
            }
        }
        return count;
    }

    private void drop(boolean[] gone) {
        for (int col = 0; col < N; col++) {
            int dest = SIZE-N+col;
            for (int i = dest; i >= 0; i -= N) {
                if (gone[i]) continue;
                cells[dest] = cells[i];
                source[dest] = source[i];
                dest -= N;
            }
            while (dest >= 0) {
                cells[dest] = random.nextInt(NAMES.length);
                source[dest] = -1;
                dest -= N;
            }
        }
    }

    private String location(int i) {
        return NAMES[cells[i]] + ", ряд " + (i/N+1) + ", столбец " + (i%N+1);
    }

    private void display(String words) {
        for (int i = 0; i < SIZE; i++) {
            View tile = board.getChildAt(i);
            String mark = isHint(i) ? ", подсказка" : "";
            tile.setContentDescription(location(i) + mark);
            tile.setSelected(i == selected);
            tile.setEnabled(collected < GOAL);
        }
        message.setText("Собрано групп  " + collected + " из " + GOAL + ".\n" + words);
        board.invalidate();
    }

    private boolean isHint(int i) {
        return suggested != null && (suggested[0] == i || suggested[1] == i);
    }

    private void suggest() {
        stop();
        selected = -1;
        suggested = firstMove();
        if (suggested == null) return;
        String note = "Попробуй эти две фишки. " + location(suggested[0]) + ". "
                + location(suggested[1]) + ".";
        display(note);
        a.say(note);
    }

    void tap(int i) {
        if (i < 0 || i >= SIZE || collected >= GOAL) return;
        stop();
        int other = selected;
        if (i == other) {
            selected = -1;
            suggested = null;
            display("Можно выбрать другую пару.");
            return;
        }
        if (other < 0 || Math.abs(i%N-other%N) + Math.abs(i/N-other/N) != 1) {
            selected = i;
            if (!isHint(i)) suggested = null;
            display(NAMES[cells[i]] + ". Теперь коснись фишки рядом.");
            a.say(NAMES[cells[i]] + ". Выбери соседнюю фишку.");
            return;
        }
        selected = -1;
        suggested = null;
        if (!legal(other, i)) {
            String note = "Оставим эти фишки на месте. Можно попробовать другую пару.";
            display(note);
            a.say(note);
            return;
        }
        swap(other, i);
        System.arraycopy(cells, 0, before, 0, SIZE);
        for (int j = 0; j < SIZE; j++) source[j] = j;
        boolean[] gone = new boolean[SIZE];
        int runs = mark(gone);
        System.arraycopy(gone, 0, removed, 0, SIZE);
        while (runs > 0 && collected < GOAL) {
            collected = Math.min(GOAL, collected + runs);
            drop(gone);
            runs = mark(gone);
        }
        String note;
        if (collected == GOAL) {
            if (runs > 0) {
                place(false);
                Arrays.fill(source, -1);
            }
            hint.setVisibility(View.GONE);
            note = "Все шесть групп собраны. Можно перевести дыхание и заметить, как тебе сейчас.";
        } else if (firstMove() == null) {
            fill();
            Arrays.fill(source, -1);
            note = "Группа собралась. На поле появились новые фишки и новые ходы.";
        } else {
            note = "Получилось! Можно спокойно поискать следующую группу.";
        }
        display(note);
        a.say(note);
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        motion = ValueAnimator.ofFloat(0, 1);
        motion.setDuration(510);
        motion.addUpdateListener(v -> {
            phase = (float) v.getAnimatedValue();
            board.invalidate();
        });
        motion.start();
    }

    private void stop() {
        if (motion != null) {
            motion.cancel();
            motion.removeAllUpdateListeners();
            motion = null;
        }
        phase = 1;
        if (board != null) board.invalidate();
    }

    private final class Board extends ViewGroup {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path();
        private final RectF rect = new RectF();
        private int size, left;
        private static final int PAPER = 0xfffcfaed;
        private static final int MOSS = 0xff365e40;

        Board() {
            super(a);
            setWillNotDraw(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            for (int i = 0; i < SIZE; i++) {
                final int index = i;
                View tile = new View(a) {
                    @Override public CharSequence getAccessibilityClassName() {
                        return Button.class.getName();
                    }
                };
                tile.setFocusable(true);
                tile.setOnClickListener(v -> tap(index));
                tile.setOnFocusChangeListener((v, focused) -> invalidate());
                addView(tile, new LayoutParams(1,1));
            }
        }

        @Override protected void onMeasure(int ws, int hs) {
            int width = MeasureSpec.getSize(ws);
            size = resolveSize(Math.min(width, a.dp(410)), hs);
            left = (width-size)/2;
            setMeasuredDimension(width, size);
            int spec = MeasureSpec.makeMeasureSpec(size/N, MeasureSpec.EXACTLY);
            for (int i = 0; i < SIZE; i++) getChildAt(i).measure(spec, spec);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < SIZE; i++) {
                int col = i%N, row = i/N;
                getChildAt(i).layout(left + size*col/N, size*row/N,
                        left + size*(col+1)/N, size*(row+1)/N);
            }
        }

        @Override protected void onDraw(Canvas c) {
            float unit = size / (N * 60f);
            c.save();
            c.translate(left, 0);
            c.scale(unit, unit);
            c.clipRect(0, 0, N*60, N*60);
            solid(0xffdce4cb);
            c.drawRoundRect(0, 0, 360, 360, 17, 17, p);
            for (int i = 0; i < SIZE; i++) {
                float x = 30 + 60*(i%N), y = 30 + 60*(i/N);
                rect.set(x-27,y-27,x+27,y+27);
                solid(selected == i ? 0xffd4e9bb : isHint(i) ? 0xffffe2a5 : PAPER);
                c.drawRoundRect(rect, 13, 13, p);
                if (selected == i || isHint(i) || getChildAt(i).isFocused()) {
                    outline(selected == i ? MOSS : isHint(i) ? 0xff9a5c1f : 0xff355874, 3.5f);
                    c.drawRoundRect(rect, 13, 13, p);
                }
            }
            boolean fading = phase < .38f;
            float fall = Math.max(0, (phase-.38f)/.62f);
            for (int i = 0; i < SIZE; i++) {
                float x = 30 + 60*(i%N), y = 30 + 60*(i/N);
                float zoom = 1;
                if (fading) {
                    if (removed[i]) zoom = 1 - phase/.38f;
                } else if (source[i] < 0) {
                    zoom = fall;
                    y -= 18*(1-fall);
                } else {
                    y -= 60*(i/N-source[i]/N)*(1-fall);
                }
                c.save();
                c.translate(x,y);
                c.scale(zoom,zoom);
                drawPiece(c, fading ? before[i] : cells[i]);
                c.restore();
            }
            c.restore();
        }

        private void solid(int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
        }

        private void outline(int color, float width) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
            p.setColor(color);
        }

        private void painted(Canvas c, int color, int edge) {
            solid(color); c.drawPath(shape,p);
            outline(edge,1.9f); c.drawPath(shape,p);
        }

        private void drawPiece(Canvas c, int kind) {
            shape.rewind();
            switch (kind) {
                case 0 -> {
                    shape.moveTo(-15,13); shape.lineTo(-19,-11); shape.lineTo(-8,-3);
                    shape.lineTo(0,-17); shape.lineTo(8,-3); shape.lineTo(19,-11);
                    shape.lineTo(15,13); shape.close();
                    painted(c,0xfff0b547,0xff966420);
                    for (int i=-1; i<=1; i++) {
                        solid(0xffad6b19); c.drawCircle(i*19, i==0 ? -17 : -11, 3, p);
                    }
                    outline(0xffffeb99,3); c.drawLine(-11,8,11,8,p);
                    solid(0xffb05f24); c.drawCircle(0,0,3,p);
                }
                case 1 -> {
                    for (int i=0; i<6; i++) {
                        solid(0xffde7778); c.drawOval(-7,-20,7,0,p);
                        outline(0xffa64654,1.5f); c.drawOval(-7,-20,7,0,p);
                        c.rotate(60);
                    }
                    solid(0xffffd383); c.drawCircle(0,0,8,p);
                    outline(0xffa64654,1.8f); c.drawCircle(0,0,8,p);
                }
                case 2 -> {
                    shape.moveTo(0,-21); shape.cubicTo(-40,31,40,31,0,-21); shape.close();
                    painted(c,0xff5b9fc3,0xff336587);
                    outline(0xffc7ecfa,3);
                    c.drawArc(-10,-5,10,13,105,66,false,p);
                }
                case 3 -> {
                    solid(0xffe2daf4); c.drawCircle(-3,3,16,p);
                    outline(0xff785698,3); c.drawCircle(-3,3,16,p);
                    outline(0xffffffff,4); c.drawArc(-14,-8,8,14,195,66,false,p);
                    solid(0xffad90c7); c.drawCircle(13,-14,6,p);
                    outline(0xff785698,1.7f); c.drawCircle(13,-14,6,p);
                    solid(0xffffffff); c.drawCircle(11,-16,1.9f,p);
                }
                case 4 -> {
                    shape.moveTo(-13,13); shape.quadTo(-26,-13,17,-18);
                    shape.quadTo(13,24,-13,13); shape.close();
                    painted(c,0xff87b467,0xff3d733f);
                    outline(0xff365d3e,2.4f);
                    c.drawLine(-18,18,8,-9,p);
                    c.drawLine(-6,5,-7,-4,p);
                    c.drawLine(1,-2,7,-1,p);
                }
            }
        }
    }
}
