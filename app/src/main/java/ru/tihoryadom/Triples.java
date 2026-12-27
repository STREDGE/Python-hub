package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Arrays;
import java.util.Random;

/** A short match-three practice. All state resolves before the optional visual transition. */
final class Triples {
    private static final int N = 6, SIZE = N*N, GOAL = 9;
    private static final String[] NAMES = {"Корона", "Цветок", "Капля", "Пузырёк", "Листик",
            "Звезда", "Сердце", "Кристалл", "Ракушка", "Рыбка"};
    private static final String NEXT_THEME = "triples.theme.next";
    private static final class Theme {
        final String name;
        final int top, bottom;
        final int[] pieces;

        Theme(String name, int top, int bottom, int... pieces) {
            this.name = name;
            this.top = top;
            this.bottom = bottom;
            this.pieces = pieces;
        }
    }

    // One slot per color family; matching, speech and drawing share the same selection.
    private static final Theme[] THEMES = {
        new Theme("Утренний сад",     0xffa4b489, 0xff49673c, 0,1,2,3,4),
        new Theme("Морской берег",    0xff8bc4ca, 0xff326e80, 5,1,2,8,9),
        new Theme("Лавка чудес",       0xffcf9a87, 0xff894e59, 0,6,7,3,4),
        new Theme("Подводный дворец", 0xff6abcb2, 0xff266961, 0,6,2,8,9),
        new Theme("Звёздная поляна",   0xffaaa1cb, 0xff534a79, 5,1,7,3,4)
    };
    private Theme theme = THEMES[0];
    private static final String INTRO = "Меняй местами соседние фишки по горизонтали или вертикали. Собери девять групп. В каждой — не меньше трёх одинаковых фишек в ряд.";
    private static final String PRAISE = "Девять групп! Как здорово у тебя получилось!";
    private static final int SWAP_MS = 165, MATCH_MS = 450, EXTRA_MS = 330;
    private final MainActivity a;
    private final Random random = new Random();
    private final int[] cells = new int[SIZE];
    private static final class Wave {
        final int[] pieces = new int[SIZE], source = new int[SIZE];
        final boolean[] gone = new boolean[SIZE];
    }
    private final Wave[] waves = {new Wave(), new Wave(), new Wave(), new Wave()};
    private int waveCount, from, to;
    private Progress progress;
    private TextView score;
    private int selected = -1, collected;
    private int[] suggested;
    private Board board;
    private TextView message;
    private Button hint;
    private ValueAnimator motion;
    private float elapsed = -1;

    Triples(MainActivity activity) {
        a = activity;
    }

    void open() {
        a.page("Три в ряд", a::choose);
        int index;
        try {
            index = Math.floorMod(Integer.parseInt(a.read(NEXT_THEME)), THEMES.length);
        } catch (NumberFormatException firstPlay) {
            index = 0;
        }
        theme = THEMES[index];
        a.save(NEXT_THEME, Integer.toString((index + 1) % THEMES.length));
        TextView title = a.label(theme.name, 16);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(.035f);
        title.setTextColor(theme.bottom);
        collected = 0;
        selected = -1;
        suggested = null;
        fill();
        a.text(INTRO);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        score = new TextView(a);
        score.setTextColor(0xff365332);
        score.setTextSize(16);
        score.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        score.setPadding(0, 0, a.dp(14), 0);
        row.addView(score, -2, -2);
        progress = new Progress();
        row.addView(progress, new LinearLayout.LayoutParams(0, a.dp(18), 1f));
        a.add(row, -2);
        board = new Board();
        a.add(board, -2);
        message = a.card("");
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint = a.soft("Показать ход", this::suggest);
        a.button("Завершить упражнение", a::finishExercise);
        a.onLeave(this::stop);
        display("Считаются только ряды от твоего хода. Пересечение даёт две группы. Можно закончить в любой момент.");
        a.say(theme.name + ". " + INTRO);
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
        int first = random.nextInt(theme.pieces.length);
        for (int i = 0; i < SIZE; i++) {
            int value = random.nextInt(theme.pieces.length);
            if (guarantee && (i == 0 || i == 2 || i == N + 1)) value = first;
            if (guarantee && i == 1 && value == first) value = (first + 1) % theme.pieces.length;
            while ((i%N >= 2 && cells[i-1] == value && cells[i-2] == value) ||
                    (i >= 2*N && cells[i-N] == value && cells[i-2*N] == value)) {
                value = (value + 1) % theme.pieces.length;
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

    private void drop(Wave wave) {
        boolean[] gone = wave.gone;
        int[] source = wave.source;
        for (int col = 0; col < N; col++) {
            int dest = SIZE-N+col;
            for (int i = dest; i >= 0; i -= N) {
                if (gone[i]) continue;
                cells[dest] = cells[i];
                source[dest] = i;
                dest -= N;
            }
            while (dest >= 0) {
                cells[dest] = random.nextInt(theme.pieces.length);
                source[dest] = -1;
                dest -= N;
            }
        }
    }

    private String location(int i) {
        return NAMES[theme.pieces[cells[i]]] + ", ряд " + (i/N+1) + ", столбец " + (i%N+1);
    }

    private void display(String words) {
        for (int i = 0; i < SIZE; i++) {
            View tile = board.getChildAt(i);
            String mark = isHint(i) ? ", подсказка" : "";
            tile.setContentDescription(location(i) + mark);
            tile.setSelected(i == selected);
            tile.setEnabled(collected < GOAL);
        }
        score.setText(collected + " из " + GOAL + " групп");
        progress.invalidate();
        if (collected == GOAL) {
            message.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            message.setBackground(a.shape(0xffe6eed3, 21, 0xffc7d6a5));
        }
        message.setText(words);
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
            display(NAMES[theme.pieces[cells[i]]] + ". Теперь коснись фишки рядом.");
            a.say(NAMES[theme.pieces[cells[i]]] + ". Выбери соседнюю фишку.");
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
        from = other;
        to = i;
        swap(from, to);

        // Score only the first board produced by this move. Cascades are visual rewards.
        waveCount = 0;
        int manual = 0;
        for (Wave wave : waves) {
            int runs = mark(wave.gone);
            if (runs == 0) break;
            if (waveCount == 0) {
                manual = runs;
                collected = Math.min(GOAL, collected + runs);
            }
            System.arraycopy(cells, 0, wave.pieces, 0, SIZE);
            drop(wave);
            waveCount++;
        }
        // Keep even a very long cascade short, and never leave an unsolvable board.
        boolean shuffled = (waveCount == waves.length && mark(new boolean[SIZE]) > 0)
                || (collected < GOAL && firstMove() == null);
        if (shuffled) {
            fill();
            Wave last = waves[waveCount - 1];
            Arrays.fill(last.gone, true);
            Arrays.fill(last.source, -1);
        }
        String note;
        if (collected == GOAL) {
            hint.setVisibility(View.GONE);
            note = PRAISE;
        } else if (shuffled) {
            note = "Получилось! На поле появились новые фишки и новые ходы.";
        } else if (manual > 1) {
            note = "Сразу несколько групп за один ход! Как здорово.";
        } else {
            note = "Получилось! Можно спокойно поискать следующую группу.";
        }
        display(note);
        a.say(note);
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        int duration = SWAP_MS + MATCH_MS + (waveCount-1)*EXTRA_MS;
        motion = ValueAnimator.ofFloat(0, duration);
        motion.setDuration(duration);
        motion.setInterpolator(new LinearInterpolator());
        motion.addUpdateListener(v -> {
            elapsed = (float) v.getAnimatedValue();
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
        elapsed = -1;
        if (board != null) board.invalidate();
    }

    private final class Progress extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Progress() {
            super(a);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas c) {
            float step = getWidth()/(float) GOAL;
            float mid = getHeight()/2f, r = Math.min(mid*.73f, step*.34f);
            for (int i = 0; i < GOAL; i++) {
                float x = (i+.5f)*step;
                p.setColor(i < collected ? 0xff4b683b : 0xffc7cfad);
                c.drawCircle(x, mid, r, p);
                if (i < collected) {
                    p.setColor(0xffc9e39c);
                    c.drawCircle(x-r*.28f, mid-r*.29f, r*.28f, p);
                } else {
                    p.setColor(0xfff6f5e4);
                    c.drawCircle(x, mid, r*.70f, p);
                }
            }
        }
    }

    private final class Board extends ViewGroup {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final LinearGradient tray = new LinearGradient(0,0,180,360,
                theme.top,theme.bottom,Shader.TileMode.CLAMP);
        private final RectF rect = new RectF();
        private int size, left;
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
            p.setStyle(Paint.Style.FILL);
            p.setShader(tray);
            p.setColor(0xffffffff);
            c.drawRoundRect(0,0,360,360,17,17,p);
            p.setShader(null);
            for (int i = 0; i < SIZE; i++) {
                float x = 30 + 60*(i%N), y = 30 + 60*(i/N);
                stamp(c, Art.TILE, x,y,1);
                boolean chosen = i == selected, clue = isHint(i);
                if (chosen || clue || getChildAt(i).isFocused()) {
                    rect.set(x-26,y-27,x+26,y+25);
                    p.setColor(chosen ? 0xffcde7a4 : clue ? 0xffffe095 : 0xffddecfd);
                    c.drawRoundRect(rect, 12,12,p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(3.2f);
                    p.setColor(chosen ? MOSS : clue ? 0xffa55912 : 0xff355874);
                    c.drawRoundRect(rect,12,12,p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
            if (elapsed < 0 || elapsed >= SWAP_MS + MATCH_MS + (waveCount - 1)*EXTRA_MS) {
                pieces(c, cells);
            } else if (elapsed < SWAP_MS) {
                float t = ease(elapsed/SWAP_MS);
                for (int i = 0; i < SIZE; i++) {
                    int start = i == from ? to : i == to ? from : i;
                    float x = 30+60*(start%N + t*(i%N-start%N));
                    float y = 30+60*(start/N + t*(i/N-start/N));
                    stamp(c,waves[0].pieces[i],x,y,1);
                }
            } else {
                float ms = elapsed - SWAP_MS;
                int wave = ms < MATCH_MS ? 0 : 1 + (int)((ms-MATCH_MS)/EXTRA_MS);
                float t = wave == 0 ? ms/MATCH_MS : (ms-MATCH_MS-(wave-1)*EXTRA_MS)/EXTRA_MS;
                cascade(c,wave,t);
            }
            c.restore();
        }

        private float ease(float t) { return t*t*(3-2*t); }

        private void pieces(Canvas c, int[] values) {
            for (int i = 0; i < SIZE; i++) stamp(c,values[i],30+60*(i%N),30+60*(i/N),1);
        }

        private void cascade(Canvas c, int step, float phase) {
            Wave wave = waves[step];
            int[] next = step + 1 == waveCount ? cells : waves[step+1].pieces;
            float t = ease(Math.max(0, (phase-.38f)/.62f));
            for (int i = 0; i < SIZE; i++) {
                float x = 30+60*(i%N), y = 30+60*(i/N);
                if (phase < .38f) {
                    float scale = wave.gone[i] ? 1 - ease(phase/.38f) : 1;
                    stamp(c, wave.pieces[i], x, y, scale);
                } else if (wave.source[i] < 0) {
                    stamp(c, next[i], x, y-18*(1-t), t);
                } else {
                    stamp(c, next[i], x, y-60*(i/N-wave.source[i]/N)*(1-t), 1);
                }
            }
        }

        private void stamp(Canvas c, int kind, float x, float y, float scale) {
            float half = 30*scale;
            rect.set(x-half, y-half, x+half, y+half);
            int sprite = kind == Art.TILE ? kind : theme.pieces[kind];
            c.drawBitmap(Art.images[sprite], null, rect, p);
        }
    }

    /** Rasterize the reusable sprites once. Frames only position cached bitmaps. */
    private static final class Art {
        static final int TILE = 10;
        private static final int PX = 192;
        static final Bitmap[] images = new Art().make();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        private final Path path = new Path();
        private Canvas c;

        private Bitmap[] make() {
            Bitmap[] result = new Bitmap[TILE+1];
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            for (int kind = 0; kind <= TILE; kind++) {
                result[kind] = Bitmap.createBitmap(PX,PX,Bitmap.Config.ARGB_8888);
                c = new Canvas(result[kind]);
                c.translate(PX*.5f,PX*.5f);
                c.scale(PX/60f,PX/60f);
                if (kind != TILE) {
                    fill(0x13433216);
                    c.drawOval(-20,12,20,22,p);
                    fill(0x26433216);
                    c.drawOval(-16,14,16,21,p);
                }
                switch (kind) {
                    case 0 -> crown();
                    case 1 -> flower();
                    case 2 -> water();
                    case 3 -> bubbles();
                    case 4 -> leaf();
                    case 5 -> star();
                    case 6 -> heart();
                    case 7 -> jewel();
                    case 8 -> shell();
                    case 9 -> fish();
                    case TILE -> tile();
                }
            }
            return result;
        }

        private void fill(int color) {
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
        }

        private void line(int color, float width) {
            fill(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
        }

        private void gradient(float y1, float y2, int top, int middle, int base) {
            fill(0xffffffff);
            p.setShader(new LinearGradient(-6,y1,6,y2,
                    new int[]{top,middle,base},null,Shader.TileMode.CLAMP));
        }

        private void glow(float x, float y, float radius, int light, int mid, int dark) {
            fill(0xffffffff);
            p.setShader(new RadialGradient(x,y,radius,new int[]{light,mid,dark},
                    new float[]{0,.58f,1}, Shader.TileMode.CLAMP));
        }

        private void stud(float x, float y, float r, int edge, int light, int mid) {
            fill(edge);
            c.drawCircle(x,y,r,p);
            glow(x-r*.32f,y-r*.38f,r*1.6f,light,mid,edge);
            c.drawCircle(x,y,r*.84f,p);
            fill(0xdfffffef);
            c.drawCircle(x-r*.27f,y-r*.32f,r*.22f,p);
        }

        private void tile() {
            fill(0x483a4c26);
            c.drawRoundRect(-28,-26,28,30,14,14,p);
            fill(0xffc7ba90);
            c.drawRoundRect(-28,-28,28,28,14,14,p);
            gradient(-26,26,0xfffffef5,0xfffff9e6,0xffeee2c3);
            c.drawRoundRect(-28,-28,28,26,14,14,p);
            line(0xeafffff5,1.3f);
            c.drawRoundRect(-27,-27,27,25,13,13,p);
            line(0x5cad9253,1);
            c.drawArc(-25,-24,-4,-3,183,80,false,p);
        }

        private void crown() {
            path.rewind();
            path.moveTo(-19,-11);
            path.quadTo(-6,4,0,-18);
            path.quadTo(6,4,19,-11);
            path.lineTo(15,13);
            path.quadTo(0,17,-15,13);
            path.close();
            gradient(-16,14,0xffffed8c,0xffffbc30,0xffd77b0e);
            c.drawPath(path,p);
            line(0xff965310,1.8f); c.drawPath(path,p);
            line(0xffffef9c,2);
            c.drawLine(-16,-5,-14,5,p);
            c.drawLine(-4,-5,-.5f,-12,p);
            line(0xffa65e11,7); c.drawLine(-13,12,13,12,p);
            line(0xffffc442,4.5f); c.drawLine(-13,11.5f,13,11.5f,p);
            line(0xfffff2ad,1.4f); c.drawLine(-13,10.5f,10,10.5f,p);
            for (int i = -1; i <= 1; i++) {
                stud(i*19,i==0 ? -18 : -11,3.8f,0xff95510e,0xfffff2af,0xffffb72f);
            }
            stud(0,1.5f,5.2f,0xff9a391e,0xffffcac0,0xffe1463f);
            stud(-10,3.5f,2.1f,0xffad6917,0xffffffff,0xffffedb1);
            stud(10,3.5f,2.1f,0xffad6917,0xffffffff,0xffffedb1);
        }

        private void flower() {
            c.save();
            c.rotate(15);
            for (int j=0; j<6; j++) {
                glow(-3,-17,18,0xffffc0ad,0xffed6872,0xffb33555);
                c.drawOval(-8,-21.5f,8,1,p);
                line(0xff9e3851,1.4f); c.drawOval(-8,-21.5f,8,1,p);
                line(0xdffff2d8,1.7f); c.drawArc(-5.4f,-18.7f,5.4f,-5,197,54,false,p);
                line(0x80a93438,1.1f); c.drawLine(1,-11,0,-5,p);
                c.rotate(60);
            }
            c.restore();
            stud(0,0,8.6f,0xffa1442c,0xffffed96,0xffffbe46);
            fill(0xffcd6b1b);
            c.drawCircle(2,2,1.2f,p);
            c.drawCircle(3,-2,1,p);
            c.drawCircle(-2,3,1,p);
        }

        private void water() {
            path.rewind();
            path.moveTo(0,-22);
            path.cubicTo(-4,-15,-16,-7,-16,3);
            path.cubicTo(-16,24,16,24,16,3);
            path.cubicTo(16,-7,4,-15,0,-22);
            path.close();
            glow(-6,-8,29,0xffbef8ff,0xff45b7e5,0xff1555a0);
            c.drawPath(path,p);
            line(0xff1a5d89,1.8f); c.drawPath(path,p);
            line(0xcc7ff5ff,2);
            c.drawArc(-12,-7,12,15,20,96,false,p);
            path.rewind();
            path.moveTo(-10,2); path.quadTo(-10,-2,-4,-9);
            line(0xeaffffff,3.3f); c.drawPath(path,p);
            fill(0xffffffff); c.drawCircle(-9,7,1.7f,p);
        }

        private void bubbles() {
            glow(-10,-6,26,0xfffef2ff,0xffc9a7ec,0xff7754bc);
            c.drawCircle(-3,2,17,p);
            line(0xff7350a1,1.7f); c.drawCircle(-3,2,17,p);
            line(0xffbaefff,2.2f); c.drawArc(-17,-12,11,16,15,80,false,p);
            line(0xffffd6f1,2.1f); c.drawArc(-17,-12,11,16,100,58,false,p);
            line(0xfffffeff,3.2f); c.drawArc(-15,-10,9,14,190,57,false,p);
            fill(0xfffffeff); c.drawCircle(-3,-10,1.8f,p);
            stud(13,-14,7.2f,0xff75509d,0xfffffcff,0xffc9b0ee);
            stud(16,12,3.9f,0xff75509d,0xfffffcff,0xffc3a5ec);
        }

        private void star() {
            path.rewind();
            path.moveTo(0,-22);
            path.lineTo(7,-8); path.lineTo(22,-6);
            path.lineTo(11,5); path.lineTo(14,20);
            path.lineTo(0,13); path.lineTo(-14,20);
            path.lineTo(-11,5); path.lineTo(-22,-6);
            path.lineTo(-7,-8); path.close();
            gradient(-20,17,0xfffff79b,0xffffc442,0xffdf7c0b);
            c.drawPath(path,p);
            line(0xff9a5112,2.1f); c.drawPath(path,p);
            c.save();
            for (int i=0; i<5; i++) {
                line(0xfffce886,2.6f); c.drawLine(-1,-5,0,-13,p);
                fill(0xffbd6416); c.drawCircle(0,-7,1.3f,p);
                c.rotate(72);
            }
            c.restore();
            stud(0,0,4.2f,0xffbe731d,0xffffffcf,0xfff69913);
        }

        private void heart() {
            path.rewind();
            path.moveTo(0,20);
            path.cubicTo(-9,12,-21,5,-21,-7);
            path.cubicTo(-21,-19,-7,-22,0,-12);
            path.cubicTo(7,-22,21,-19,21,-7);
            path.cubicTo(21,5,9,12,0,20);
            path.close();
            glow(-8,-11,32,0xffffaea3,0xffed5263,0xffb01948);
            c.drawPath(path,p);
            line(0xff8c2345,1.9f); c.drawPath(path,p);
            line(0xffffe2cf,3f); c.drawArc(-17,-14,-3,1,192,77,false,p);
            fill(0xffffeddd); c.drawCircle(-16,-3,1.5f,p);
            line(0xfff18575,1.7f); c.drawLine(1,14,9,7,p);
        }

        private void jewel() {
            path.rewind();
            path.moveTo(-12,-16); path.lineTo(12,-16);
            path.lineTo(22,-5); path.lineTo(0,20);
            path.lineTo(-22,-5); path.close();
            gradient(-16,18,0xff9ddcfb,0xff4a95ed,0xff164297);
            c.drawPath(path,p);
            line(0xff234786,2.2f); c.drawPath(path,p);
            path.rewind();
            path.moveTo(-8,-5); path.lineTo(0,-15);
            path.lineTo(8,-5); path.lineTo(0,17);
            path.close();
            gradient(-12,16,0xffd5ffff,0xff76d5ff,0xff3170c5);
            c.drawPath(path,p);
            line(0xffc7f7ff,1.6f);
            c.drawLine(-19,-5,19,-5,p);
            c.drawLine(-11,-15,-8,-5,p); c.drawLine(11,-15,8,-5,p);
            line(0xfff7ffff,2.2f); c.drawLine(-16,-8,-12,-12,p);
        }

        private void shell() {
            path.rewind();
            path.moveTo(-7,15);
            path.lineTo(-20,-2);
            path.quadTo(-24,-11,-15,-11);
            path.quadTo(-15,-19,-6,-16);
            path.quadTo(0,-24,6,-16);
            path.quadTo(15,-19,15,-11);
            path.quadTo(24,-11,20,-2);
            path.lineTo(7,15);
            path.close();
            gradient(-19,15,0xffedceff,0xffb484d5,0xff764583);
            c.drawPath(path,p);
            line(0xff764883,2); c.drawPath(path,p);
            for (int i=-2; i<=2; i++) {
                float y = -16 + i*i*2.7f;
                line(0xff89529c,2.5f); c.drawLine(i*2,11,i*7.9f,y,p);
                line(0xfff5e1fc,1.8f); c.drawLine(i*2-1,9,i*7.9f-1,y,p);
            }
            fill(0xff995799); c.drawRoundRect(-9,12,9,18,3,3,p);
            stud(0,11,5.3f,0xff7c4584,0xffffffff,0xffffcecc);
        }

        private void fish() {
            path.rewind();
            path.moveTo(9,0);
            path.lineTo(21,-12); path.quadTo(18,0,21,12);
            path.close();
            gradient(-10,10,0xffa6e391,0xff60c181,0xff207957);
            c.drawPath(path,p);
            line(0xff1d684d,1.8f); c.drawPath(path,p);
            fill(0xff419c6b); c.drawOval(-8,-18,8,-6,p);
            glow(-8,-7,24,0xffc1f594,0xff55c685,0xff14785e);
            c.drawOval(-22,-13,14,14,p);
            line(0xff1d6043,2); c.drawOval(-22,-13,14,14,p);
            line(0xffc8f299,2.5f); c.drawArc(-11,-9,3,10,-70,140,false,p);
            line(0xff218363,1.7f); c.drawArc(-5,-6,9,7,-66,132,false,p);
            fill(0xffffffff); c.drawCircle(-12,-1,4.9f,p);
            fill(0xff173e36); c.drawCircle(-13,-1,3.4f,p);
            fill(0xffffffff); c.drawCircle(-14,-2,1.1f,p);
        }

        private void leaf() {
            path.rewind();
            path.moveTo(-13,13);
            path.cubicTo(-23,-12,-2,-14,18,-20);
            path.cubicTo(18,0,12,20,-13,13);
            path.close();
            gradient(-16,13,0xffbfdf71,0xff7cba4b,0xff337539);
            c.drawPath(path,p);
            line(0xff34632e,1.8f); c.drawPath(path,p);
            path.rewind();
            path.moveTo(-12,12);
            path.quadTo(4,-1,16,-17);
            path.cubicTo(16,1,11,17,-12,12);
            fill(0x4a175e2c); c.drawPath(path,p);
            path.rewind();
            path.moveTo(-19,18); path.quadTo(2,2,12,-12);
            line(0xff365e29,3.6f); c.drawPath(path,p);
            line(0xffe4f78a,1.6f); c.drawPath(path,p);
            c.drawLine(-6,6,-6,-4,p);
            c.drawLine(-6,6,5,6,p);
            c.drawLine(2,-2,2,-9,p);
            c.drawLine(2,-2,10,-3,p);
            line(0xffedffae,2.1f);
            path.rewind(); path.moveTo(-12,1); path.quadTo(-11,-5,-5,-8);
            c.drawPath(path,p);
        }
    }
}
